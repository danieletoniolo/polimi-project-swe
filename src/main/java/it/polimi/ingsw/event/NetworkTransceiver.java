package it.polimi.ingsw.event;

import it.polimi.ingsw.event.internal.ConnectionLost;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import it.polimi.ingsw.utils.Logger;
import org.javatuples.Pair;

import java.util.*;


/**
 * NetworkTransceiver is a concrete implementation of the EventTransceiver interface that handles
 * event communication over network connections. It manages multiple client connections and provides
 * bidirectional event transmission capabilities.
 *
 * <p>This class implements a producer-consumer pattern using internal queues for both incoming
 * and outgoing events, with dedicated threads for handling network communication asynchronously.
 * It supports both broadcasting events to all connected clients and sending events to specific
 * connections identified by UUID.</p>
 *
 * <p>The class is thread-safe and handles connection lifecycle management, including automatic
 * cleanup when connections are lost.</p>
 * @author Daniele Toniolo
 */
public class NetworkTransceiver implements EventTransceiver {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /**
     * Lock object used to synchronize listeners registration, removal and event handling.
     */
    private final Object lockListeners;

    /**
     * Lock object used to synchronize the sending of events over the connection.
     */
    private final Object lockConnectionSend = new Object();

    /**
     * Map of ID and connections to the clients with the corresponding threads that receive events from them.
     */
    private final Map<UUID, Pair<Connection, Thread>> connections;

    /**
     * It is the list of listeners registered on the transceiver.
     */
    private final List<EventListener<Event>> listeners = new ArrayList<>();

    /**
     * It is a queue used to implement a producer/consumer pattern for incoming events.
     * {@link NetworkTransceiver#connect(UUID, Connection)} has the producer thread; the consumer thread
     * receives the events from the connection.
     */
    private final Queue<Pair<UUID, Event>> receivedQueue = new ArrayDeque<>();

    /**
     * Who sent the event currently being handled, or null when the server raised it itself.
     * <p>
     * The identity used to come from the message body, so a client could name someone else and
     * act for them. The dispatch loop is single-threaded, so the reader that took the event off
     * a connection can leave the connection's id here for the handler to read.
     */
    private static final ThreadLocal<UUID> CURRENT_SOURCE = new ThreadLocal<>();

    /**
     * The connection the event being handled arrived on.
     *
     * @return the sender's id, or null for an event the server raised itself
     */
    public static UUID currentSource() {
        return CURRENT_SOURCE.get();
    }

    /**
     * It is a queue used to implement a producer/consumer pattern for outgoing events.
     * {@link NetworkTransceiver#broadcast(Event)} is the producer; the consumer thread sens
     * the events over the connection.
     */
    private final Queue<Pair<UUID, Event>> sendQueue = new ArrayDeque<>();

    /**
     * It is true if the consumer thread which sends events over the connection has to remain alive.
     */
    // private boolean hasToSend = true;

    /**
     * False once {@link #shutdown()} has been called: the two loops below watch it so they can
     * end. Without it a transceiver's threads outlived the lobby that owned them — two per
     * finished game, forever.
     */
    private volatile boolean running = true;

    public NetworkTransceiver() {
        this.lockListeners = new Object();
        this.connections = new HashMap<>();

        new Thread(() -> {
            Event event;
            while (running) {
                synchronized (receivedQueue) {
                    while (running && receivedQueue.isEmpty()) {
                        try {
                            receivedQueue.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    if (!running) {
                        return;
                    }
                    Pair<UUID, Event> incoming = receivedQueue.poll();
                    event = incoming.getValue1();
                    CURRENT_SOURCE.set(incoming.getValue0());

                    Logger.getInstance().logDebug("Received event: " + event.getClass().getSimpleName(), true);
                    synchronized (lockListeners) {
                        List<EventListener<Event>> listenersCopy = new ArrayList<>(listeners);
                        for (EventListener<Event> listener : listenersCopy) {
                            // This loop is the only consumer of receivedQueue. An exception
                            // escaping a handler used to kill the thread, and the lobby — or the
                            // whole server, on the shared transceiver — went quiet with nothing
                            // logged. One bad handler must not silence the rest either.
                            try {
                                listener.handle(event);
                            } catch (Throwable t) {
                                Logger.getInstance().logError("Listener " + listener.getClass().getName()
                                        + " failed on " + event.getClass().getSimpleName() + ": " + t, true);
                            }
                        }
                    }
                    CURRENT_SOURCE.remove();
                }
            }
        }).start();

        new Thread(() -> {
            Pair<UUID, Event> event;
            while (running) {
                synchronized (sendQueue) {
                    while (running && sendQueue.isEmpty()) {
                        try {
                            sendQueue.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    if (!running) {
                        return;
                    }
                    event = sendQueue.poll();
                }

                Logger.getInstance().logDebug("Sending event: " + event.getValue1().getClass().getSimpleName() + " to " + (event.getValue0() != null ? event.getValue0() : "all connections"), true);
                if (event.getValue0() != null) {
                    synchronized (lockConnectionSend) {
                        try {
                            connections.get(event.getValue0()).getValue0().send(event.getValue1());
                        } catch (DisconnectedConnection e) {
                            // TODO: Handle the error
                        } catch (NullPointerException e) {
                            Logger.getInstance().logError("Trying to send event: " + event.getValue1().getClass().getSimpleName() + " to connection with ID: " + event.getValue0() + " but the connection is not present in the transceiver.", true);
                            // This can happen if the connection has been removed before the event is sent
                            // We can ignore this error since it is not critical
                        }
                    }
                } else {
                    synchronized (lockConnectionSend) {
                        for (Pair<Connection, Thread> connection : connections.values()) {
                            // The catch used to sit outside this loop, so the first dead client
                            // aborted the broadcast and everyone after it in iteration order
                            // never saw the event — desynced clients, and no error anywhere.
                            try {
                                connection.getValue0().send(event.getValue1());
                            } catch (DisconnectedConnection e) {
                                // Ignored on purpose: the receiver thread handles the disconnection.
                            }
                        }
                    }
                }

            }
        }).start();
    }

    /**
     * Get the connection associated with the given nickname.
     * @param userID The {@link UUID} of the user.
     * @return The {@link Connection} associated with the nickname.
     */
    public Connection getConnection(UUID userID) {
        synchronized (lockConnectionSend) {
            return connections.get(userID).getValue0();
        }
    }

    /**
     * Register a listener to the transceiver. The listener will be notified when an event is received.
     * @param listener The {@link EventListener} to register.
     */
    public void registerListener(EventListener<Event> listener) {
        synchronized (lockListeners) {
            listeners.add(listener);
        }
    }

    /**
     * Unregister a listener from the transceiver. The listener will no longer be notified when an event is received.
     * @param listener The {@link EventListener} to unregister.
     */
    public void unregisterListener(EventListener<Event> listener) {
        synchronized (lockListeners) {
            listeners.remove(listener);
        }
    }

    /**
     * Add a new connection to the transceiver and start the threads to receive and send events.
     * @param connection The {@link Connection} to add.
     */
    public void connect(UUID userID, Connection connection) {
        Thread receiveThread = new Thread(() -> {
            boolean disconnected = false;
            Event event;
            while (true) {
                try {
                    event = connection.receive();
                } catch (InterruptedException e) {
                    // We reach this point if the connection is being disconnected from the transceiver.
                    return;
                } catch (DisconnectedConnection e) {
                    // We reach this point if the connection is lost.
                    Logger.getInstance().logWarning("Connection with ID: " + userID + " disconnected.", true);
                    event = new ConnectionLost(userID);
                    disconnected = true;
                }

                synchronized (receivedQueue) {
                    // A loss is noticed here, not said by the client: with the client as its
                    // sender the handler took it for a forged one, and the game never ended.
                    receivedQueue.add(new Pair<>(disconnected ? null : userID, event));
                    receivedQueue.notifyAll();
                }

                if (disconnected) {
                    return;
                }
            }
        });

        // The send thread iterates this map inside lockConnectionSend, so putting outside it
        // means a structural change concurrent with an iteration — which is every lobby join.
        synchronized (lockConnectionSend) {
            connections.put(userID, new Pair<>(connection, receiveThread));
        }
        receiveThread.start();
    }

    /**
     * Disconnects the given connection from the transceiver. This cause the reception thread to stop,
     * but it doesn't disconnect the connection itself. This is done because we call this method to
     * change the transceiver of a connection, not to disconnect it.
     * @param userID The {@link UUID} to disconnect from the transceiver.
     */
    public void disconnect(UUID userID) {
        synchronized (lockConnectionSend) {
            if (!connections.containsKey(userID)) {
                Logger.getInstance().logError("Trying to disconnect user with ID: " + userID + " but the connection is not present in the transceiver.", true);
                return;
            }
            Thread receiveThread = connections.remove(userID).getValue1();
            if (receiveThread != null) {
                receiveThread.interrupt();
            }
        }
    }

    /**
     * Broadcasts the given {@link Event} to all the {@link Connection} present in the transceiver.
     * @param data is the {@link Event} which will be broadcast.
     */
    @Override
    public void broadcast(Event data) {
        synchronized (sendQueue) {
            sendQueue.add(Pair.with(null, data));
            sendQueue.notifyAll();
        }
    }

    /**
     * Sends the given {@link Event} to the specified {@link Connection}.
     * It is used only for the errors message which do not need to be broadcasted.
     * @param uuid is the {@link UUID} of the {@link Connection} to send the event to.
     * @param data is the {@link Event} to send.
     */
    @Override
    public void send(UUID uuid, Event data) {
        synchronized (sendQueue) {
            sendQueue.add(Pair.with(uuid, data));
            sendQueue.notifyAll();
        }
    }

    /**
     * Sends an internal event to the transceiver.
     * @param data is the {@link Event} to send.
     */
    public void sendInternalEvent(Event data) {
        new Thread(() -> {
            synchronized (receivedQueue) {
                // No sender: this one came from the server itself, and a handler can tell.
                receivedQueue.add(new Pair<>(null, data));
                receivedQueue.notifyAll();
            }
        }).start();
    }

    /**
     * Stops this transceiver: its two loops end and every per-connection reader is interrupted.
     * <p>
     * A lobby used to be dropped from the map and nothing else, so its threads stayed parked on
     * queues nobody would ever fill again — two per finished game, plus one reader per player.
     */
    public void shutdown() {
        running = false;
        synchronized (receivedQueue) {
            receivedQueue.notifyAll();
        }
        synchronized (sendQueue) {
            sendQueue.notifyAll();
        }
        synchronized (lockConnectionSend) {
            for (Pair<Connection, Thread> connection : connections.values()) {
                Thread receiveThread = connection.getValue1();
                if (receiveThread != null) {
                    receiveThread.interrupt();
                }
            }
            connections.clear();
        }
    }

    /**
     * Stops this transceiver and closes what it was connected to, so that the other side knows at
     * once. When it returns, nobody is handling an event of its any more, and nobody will.
     */
    public void hangUp() {
        List<Connection> open;
        synchronized (lockConnectionSend) {
            open = connections.values().stream().map(Pair::getValue0).toList();
        }
        shutdown();
        open.forEach(Connection::disconnect);
    }
}
