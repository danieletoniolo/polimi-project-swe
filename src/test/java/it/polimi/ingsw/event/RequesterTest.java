package it.polimi.ingsw.event;

import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.game.serverToClient.status.Tac;
import it.polimi.ingsw.event.internal.ConnectionLost;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.GameError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * The window makes its requests one after the other, and the text client waits for each: one that
 * is never answered stops every button, or the whole screen.
 */
@Timeout(20)
class RequesterTest {
    private static final EndTurn MOVE = new EndTurn("me");

    /** A server that answers what it is told to, or nothing at all. */
    private static final class Line implements EventTransceiver {
        private final List<EventListener<Event>> listeners = new CopyOnWriteArrayList<>();
        private final Function<Event, Event> server;

        Line(Function<Event, Event> server) {
            this.server = server;
        }

        @Override
        public void broadcast(Event data) {
            Event answer = server.apply(data);
            if (answer != null) {
                Thread.ofVirtual().start(() -> listeners.forEach(listener -> listener.handle(answer)));
            }
        }

        @Override
        public void send(UUID uuid, Event data) {
            broadcast(data);
        }

        @Override
        public void registerListener(EventListener<Event> listener) {
            listeners.add(listener);
        }

        @Override
        public void unregisterListener(EventListener<Event> listener) {
            listeners.remove(listener);
        }
    }

    @Test
    void nobodyIsLeftListeningAfterAnAnswer() {
        Line line = new Line(_ -> new Tac("me", EndTurn.class));
        for (int i = 0; i < 20; i++) {
            assertInstanceOf(Tac.class, new Requester<EndTurn>(line, new Object()).request(MOVE));
        }
        assertEquals(0, line.listeners.size());
    }

    @Test
    void aRequestEndsWithTheConnection() {
        Line line = new Line(_ -> new ConnectionLost(UUID.randomUUID()));
        assertNoAnswer(new Requester<EndTurn>(line, new Object()).request(MOVE));
        assertEquals(0, line.listeners.size());
    }

    @Test
    void aServerThatSaysNothingIsNotWaitedForForever() {
        Line line = new Line(_ -> null);
        assertNoAnswer(new Requester<EndTurn>(line, new Object(), Duration.ofMillis(50)).request(MOVE));
        assertEquals(0, line.listeners.size());
    }

    private static void assertNoAnswer(StatusEvent answer) {
        assertEquals(GameError.NO_ANSWER, assertInstanceOf(Pota.class, answer).error());
    }
}
