package it.polimi.ingsw.network.p2p;

import dev.kastle.webrtc.RTCDataChannel;
import dev.kastle.webrtc.RTCDataChannelBuffer;
import dev.kastle.webrtc.RTCDataChannelObserver;
import dev.kastle.webrtc.RTCDataChannelState;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.EventFilter;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import it.polimi.ingsw.utils.Logger;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Events between two players' machines, over a WebRTC data channel.
 * <p>
 * The channel is reliable and in order, like a socket, but it carries messages of a limited size
 * instead of a stream. So an event is written on its own and cut in pieces, each with one byte in
 * front saying whether more is to come. Every event being whole in itself also means one that
 * cannot be read takes nothing after it down.
 * <p>
 * A machine that is switched off says nothing, here as over TCP: a beat every two and a half
 * seconds tells a quiet player from one who has gone.
 */
public final class P2PConnection implements Connection {
    /** What every implementation of WebRTC takes in one message. */
    private static final int PIECE = 16 * 1024;

    /** No event of the game comes anywhere near this; somebody filling the memory would. */
    static final int LARGEST = 4 * 1024 * 1024;

    /** The channel gives up at sixteen megabytes not yet sent. A player that far behind has gone. */
    private static final long BACKLOG = 8 * 1024 * 1024;

    private static final byte MORE = 0, LAST = 1, BEAT = 2;
    private static final long BEAT_MILLIS = 2500;

    /** Longer than over TCP: a change of wireless network or a slow phone takes a few seconds to mend. */
    static final Duration SILENCE = Duration.ofSeconds(10);

    private final PeerLink link;
    private final RTCDataChannel channel;
    private final Queue<byte[]> pending = new ArrayDeque<>();
    private final Object lock = new Object();
    private final Object sending = new Object();
    private final ScheduledExecutorService heart;

    private ByteArrayOutputStream arriving = new ByteArrayOutputStream();
    private boolean disconnected;
    private volatile long heard = System.nanoTime();

    P2PConnection(PeerLink link, RTCDataChannel channel) {
        this.link = link;
        this.channel = channel;
        this.heart = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "p2p-heart");
            thread.setDaemon(true);
            return thread;
        });
        channel.registerObserver(new RTCDataChannelObserver() {
            @Override
            public void onBufferedAmountChange(long previous) {
            }

            @Override
            public void onStateChange() {
                stateChanged();
            }

            @Override
            public void onMessage(RTCDataChannelBuffer message) {
                arrived(message.data);
            }
        });
        stateChanged();
    }

    private void stateChanged() {
        RTCDataChannelState state = channel.getState();
        if (state == RTCDataChannelState.OPEN) {
            link.opened(this);
        } else if (state != RTCDataChannelState.CONNECTING) {
            disconnect();
        }
    }

    /** Starts telling the other side this one is still here, and listening for the same. */
    void start() {
        heard = System.nanoTime();
        heart.scheduleAtFixedRate(() -> {
            if (System.nanoTime() - heard > SILENCE.toNanos()) {
                disconnect();
                return;
            }
            try {
                synchronized (sending) {
                    write(ByteBuffer.wrap(new byte[]{BEAT}));
                }
            } catch (DisconnectedConnection e) {
                disconnect();
            }
        }, 0, BEAT_MILLIS, TimeUnit.MILLISECONDS);
    }

    /** On a thread of the native library, which wants it back soon. */
    private void arrived(ByteBuffer message) {
        heard = System.nanoTime();
        if (!message.hasRemaining()) {
            return;
        }
        byte kind = message.get();
        if (kind == BEAT) {
            return;
        }
        if (kind != MORE && kind != LAST || arriving.size() + message.remaining() > LARGEST) {
            Logger.getInstance().logWarning("A peer sent something that is not an event, or far too much of it", true);
            disconnect();
            return;
        }
        byte[] piece = new byte[message.remaining()];
        message.get(piece);
        arriving.writeBytes(piece);
        if (kind == LAST) {
            synchronized (lock) {
                pending.add(arriving.toByteArray());
                lock.notifyAll();
            }
            arriving = new ByteArrayOutputStream();
        }
    }

    @Override
    public void send(Event message) {
        byte[] event = bytes(message);
        // One event at a time, or the pieces of two would arrive shuffled together.
        synchronized (sending) {
            for (int at = 0; at < event.length; at += PIECE - 1) {
                int length = Math.min(PIECE - 1, event.length - at);
                ByteBuffer piece = ByteBuffer.allocateDirect(length + 1);
                piece.put(at + length == event.length ? LAST : MORE).put(event, at, length).flip();
                write(piece);
            }
        }
    }

    private void write(ByteBuffer piece) {
        synchronized (lock) {
            if (disconnected) {
                throw new DisconnectedConnection("already disconnected");
            }
        }
        try {
            if (channel.getState() != RTCDataChannelState.OPEN || channel.getBufferedAmount() > BACKLOG) {
                throw new DisconnectedConnection("the other side is not taking anything");
            }
            channel.send(new RTCDataChannelBuffer(piece, true));
        } catch (DisconnectedConnection e) {
            throw e;
        } catch (Exception e) {
            throw new DisconnectedConnection("sending while disconnected", e);
        }
    }

    private static byte[] bytes(Event message) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(message);
        } catch (IOException e) {
            throw new DisconnectedConnection("an event that cannot be written: " + message.getClass().getName(), e);
        }
        return bytes.toByteArray();
    }

    @Override
    public Event receive() throws DisconnectedConnection, InterruptedException {
        byte[] event;
        synchronized (lock) {
            while (!disconnected && pending.isEmpty()) {
                lock.wait();
            }
            if (disconnected) {
                throw new DisconnectedConnection("Disconnected");
            }
            event = pending.poll();
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(event))) {
            in.setObjectInputFilter(EventFilter.INSTANCE);
            return (Event) in.readObject();
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            // Whoever sends what the filter turns away is not playing.
            Logger.getInstance().logWarning("A peer sent something that is not an event: " + e, true);
            disconnect();
            throw new DisconnectedConnection("something that is not an event", e);
        }
    }

    @Override
    public void disconnect() {
        synchronized (lock) {
            if (disconnected) {
                return;
            }
            disconnected = true;
            lock.notifyAll();
        }
        heart.shutdown();
        link.close();
    }

    /** Whether the other side is still there, as far as this one knows. */
    public boolean isConnected() {
        synchronized (lock) {
            return !disconnected;
        }
    }

    /** Which way the two machines found each other, if they still have. */
    public Optional<Path> path() {
        // The library takes a moment to let go of it, and whoever was waiting has been told already.
        return isConnected() ? link.path() : Optional.empty();
    }
}
