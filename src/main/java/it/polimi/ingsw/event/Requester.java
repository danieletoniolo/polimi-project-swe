package it.polimi.ingsw.event;

import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.game.serverToClient.status.Tac;
import it.polimi.ingsw.event.internal.ConnectionLost;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.event.receiver.CastEventReceiver;
import it.polimi.ingsw.event.receiver.EventReceiver;
import it.polimi.ingsw.event.trasmitter.EventTransmitter;
import it.polimi.ingsw.utils.GameError;

import java.time.Duration;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.TimeUnit;

/**
 * A generic requester class that handles event transmission and response processing.
 * This class manages the sending of events and waiting for appropriate responses.
 *
 * @param <S> the type of event that can be sent, must extend Event
 * @author Vittorio Sironi
 */
public class Requester<S extends Event> {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /**
     * Longer than a connection takes to be given up for lost, so that a slow answer is still an
     * answer. Past this nobody is going to reply.
     */
    private static final Duration PATIENCE = Duration.ofSeconds(15);

    /** Event receiver for handling Tac type responses */
    private final EventReceiver<Tac> receiverTac;

    /** Event receiver for handling Pota type responses */
    private final EventReceiver<Pota> receiverPota;

    /** Event receiver for the end of the connection, after which no response can come */
    private final EventReceiver<ConnectionLost> receiverLost;

    /** Event transmitter for broadcasting requests */
    private final EventTransmitter transmitter;

    /** Queue to store pending status event responses */
    private final Queue<StatusEvent> pendingResponses = new LinkedList<>();

    /** Lock object for synchronizing response handling operations */
    private final Object responseLock;

    /** How long to wait for a response */
    private final Duration patience;

    /**
     * Constructs a new Requester instance.
     *
     * @param transceiver the event transceiver used for both transmitting and receiving events
     * @param responseLock the lock object used for synchronizing response handling operations
     */
    public Requester(EventTransceiver transceiver, Object responseLock) {
        this(transceiver, responseLock, PATIENCE);
    }

    Requester(EventTransceiver transceiver, Object responseLock, Duration patience) {
        this.transmitter = transceiver;
        this.receiverTac = new CastEventReceiver<>(transceiver, Tac.class);
        this.receiverPota = new CastEventReceiver<>(transceiver, Pota.class);
        this.receiverLost = new CastEventReceiver<>(transceiver, ConnectionLost.class);
        this.responseLock = responseLock;
        this.patience = patience;
    }

    /**
     * Sends a request event and waits for a response.
     * This method registers event listeners, broadcasts the request, and blocks until
     * a response is received. The listeners are automatically unregistered after receiving a response.
     * <p>
     * It always comes back. Whoever calls has nothing else to do meanwhile, so waiting for a
     * response that is not coming would stop the whole client.
     *
     * @param request the event to be sent as a request
     * @return the first status event response received, or a refusal with
     *         {@link GameError#NO_ANSWER} if the connection ends or nothing comes in time
     */
    public StatusEvent request(S request) {
        // Kept, because they are taken away by identity: this::respond is a new object every time.
        EventListener<Tac> agreed = this::respond;
        EventListener<Pota> refused = this::respond;
        EventListener<ConnectionLost> lost = _ -> respond(noAnswer(request));

        receiverTac.registerListener(agreed);
        receiverPota.registerListener(refused);
        receiverLost.registerListener(lost);
        try {
            transmitter.broadcast(request);
            return await(request);
        } finally {
            receiverTac.unregisterListener(agreed);
            receiverPota.unregisterListener(refused);
            receiverLost.unregisterListener(lost);
        }
    }

    private StatusEvent await(S request) {
        long deadline = System.nanoTime() + patience.toNanos();
        synchronized (responseLock) {
            while (pendingResponses.isEmpty()) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    return noAnswer(request);
                }
                try {
                    TimeUnit.NANOSECONDS.timedWait(responseLock, left);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return noAnswer(request);
                }
            }
            return pendingResponses.poll();
        }
    }

    private Pota noAnswer(S request) {
        return new Pota("", request.getClass(), GameError.NO_ANSWER);
    }

    /**
     * Adds a response to the pending ones and notifies whoever is waiting for it.
     *
     * @param response the response to be processed
     */
    private void respond(StatusEvent response) {
        synchronized (responseLock) {
            pendingResponses.add(response);
            responseLock.notifyAll();
        }
    }
}
