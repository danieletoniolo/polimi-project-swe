package it.polimi.ingsw.event;

import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The dispatch thread is the only consumer of the received queue: if it dies, that lobby — or the
 * whole server, on the shared transceiver — stops processing events with nothing logged.
 */
class NetworkTransceiverTest {

    private record Ping(int n) implements Event {}

    @Test
    void dispatchSurvivesAListenerThatThrows() throws InterruptedException {
        NetworkTransceiver transceiver = new NetworkTransceiver();
        CountDownLatch seen = new CountDownLatch(2);
        List<Integer> delivered = new CopyOnWriteArrayList<>();

        transceiver.registerListener(event -> {
            throw new RuntimeException("this listener is broken");
        });
        transceiver.registerListener(event -> {
            delivered.add(((Ping) event).n());
            seen.countDown();
        });

        transceiver.sendInternalEvent(new Ping(1));
        transceiver.sendInternalEvent(new Ping(2));

        assertTrue(seen.await(5, TimeUnit.SECONDS),
                "the dispatch thread stopped after a listener threw");
        assertEquals(2, delivered.size());
    }

    @Test
    void aThrowingListenerDoesNotStopTheOnesAfterIt() throws InterruptedException {
        NetworkTransceiver transceiver = new NetworkTransceiver();
        CountDownLatch seen = new CountDownLatch(1);

        transceiver.registerListener(event -> {
            throw new IllegalStateException("first listener is broken");
        });
        transceiver.registerListener(event -> seen.countDown());

        transceiver.sendInternalEvent(new Ping(1));

        assertTrue(seen.await(5, TimeUnit.SECONDS),
                "a listener registered after a failing one never ran");
    }

    /** Blocks in receive() so the transceiver's per-connection thread parks instead of spinning. */
    private static final class DeadOnSend implements Connection {
        private final List<String> attempts;
        private final String name;

        DeadOnSend(List<String> attempts, String name) {
            this.attempts = attempts;
            this.name = name;
        }

        @Override
        public void send(Event message) {
            attempts.add(name);
            throw new DisconnectedConnection();
        }

        @Override
        public Event receive() throws InterruptedException {
            Thread.sleep(Long.MAX_VALUE);
            return null;
        }

        @Override
        public void disconnect() {
        }
    }

    @Test
    void oneDeadClientDoesNotCutTheBroadcastShort() throws InterruptedException {
        NetworkTransceiver transceiver = new NetworkTransceiver();
        List<String> attempts = new CopyOnWriteArrayList<>();

        for (int i = 0; i < 5; i++) {
            transceiver.connect(UUID.randomUUID(), new DeadOnSend(attempts, "c" + i));
        }

        transceiver.broadcast(new Ping(1));

        // Every connection must have been tried. The catch used to sit outside the loop, so the
        // first dead one ended the broadcast and the rest never heard the event.
        for (int i = 0; i < 50 && attempts.size() < 5; i++) {
            Thread.sleep(100);
        }
        assertEquals(5, attempts.size(), "the broadcast stopped at the first dead connection");
    }

    @Test
    void shutdownEndsTheThreadsTheTransceiverStarted() throws InterruptedException {
        // In a group of their own, and so are the threads they start: what other tests have left behind
        // comes to an end when it likes, and was counted here with the rest.
        ThreadGroup theirs = new ThreadGroup("transceivers");
        List<NetworkTransceiver> transceivers = new CopyOnWriteArrayList<>();
        Thread lobby = new Thread(theirs, () -> {
            for (int i = 0; i < 5; i++) {
                transceivers.add(new NetworkTransceiver());
            }
        });
        lobby.start();
        lobby.join();
        assertEquals(10, theirs.activeCount(), "two loops each, or this test is about something else");

        transceivers.forEach(NetworkTransceiver::shutdown);

        // Every finished game used to leave its two behind for the life of the server.
        for (int i = 0; i < 50 && theirs.activeCount() > 0; i++) {
            Thread.sleep(100);
        }
        assertEquals(0, theirs.activeCount(), "threads outlived the transceivers");
    }

    /** Hands over one event, then blocks so the reader thread parks instead of spinning. */
    private static final class DeliversOnce implements Connection {
        private final Event event;
        private boolean delivered;

        DeliversOnce(Event event) {
            this.event = event;
        }

        @Override
        public void send(Event message) {
        }

        @Override
        public synchronized Event receive() throws InterruptedException {
            if (!delivered) {
                delivered = true;
                return event;
            }
            Thread.sleep(Long.MAX_VALUE);
            return null;
        }

        @Override
        public void disconnect() {
        }
    }

    @Test
    void aHandlerSeesTheConnectionAnEventCameFrom() throws InterruptedException {
        NetworkTransceiver transceiver = new NetworkTransceiver();
        UUID sender = UUID.randomUUID();
        List<UUID> seen = new CopyOnWriteArrayList<>();
        CountDownLatch handled = new CountDownLatch(1);

        transceiver.registerListener(event -> {
            // The identity used to be read out of the message body, so a client could name
            // someone else and act for them.
            seen.add(NetworkTransceiver.currentSource());
            handled.countDown();
        });
        transceiver.connect(sender, new DeliversOnce(new Ping(1)));

        assertTrue(handled.await(5, TimeUnit.SECONDS));
        assertEquals(List.of(sender), seen);
        transceiver.shutdown();
    }

    @Test
    void anEventTheServerRaisesItselfHasNoSender() throws InterruptedException {
        NetworkTransceiver transceiver = new NetworkTransceiver();
        List<Object> seen = new CopyOnWriteArrayList<>();
        CountDownLatch handled = new CountDownLatch(1);

        transceiver.registerListener(event -> {
            seen.add(String.valueOf(NetworkTransceiver.currentSource()));
            handled.countDown();
        });
        transceiver.sendInternalEvent(new Ping(1));

        // That null is what tells a handler nobody on the wire asked for this, which is how a
        // forged ConnectionLost or EndGame is turned away.
        assertTrue(handled.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("null"), seen);
        transceiver.shutdown();
    }
}
