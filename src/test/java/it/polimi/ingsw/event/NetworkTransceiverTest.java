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
}
