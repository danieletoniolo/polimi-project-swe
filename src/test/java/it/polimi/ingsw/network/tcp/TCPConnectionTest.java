package it.polimi.ingsw.network.tcp;

import it.polimi.ingsw.event.game.serverToClient.status.Tac;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.type.Event;
import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * The read side runs an ObjectInputFilter, since readObject builds the whole graph before
 * anything checks its type. The risk of a filter is that it turns away something legitimate, so
 * this sends the game's own events across a real socket.
 */
class TCPConnectionTest {

    // The two constructors open their streams in opposite orders on purpose: the client writes
    // its header first and the server reads it. Using the server one on both sides deadlocks.
    private static Event roundTrip(Event event) throws Exception {
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try (ServerSocket server = new ServerSocket(0)) {
            Future<Event> received = pool.submit(() -> {
                Socket accepted = server.accept();
                return new TCPConnection(accepted).receive();
            });
            TCPConnection clientSide = new TCPConnection("127.0.0.1", server.getLocalPort());
            clientSide.send(event);
            Event result = received.get(15, TimeUnit.SECONDS);
            clientSide.disconnect();
            return result;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void aGameEventSurvivesTheFilter() throws Exception {
        String user = UUID.randomUUID().toString();
        Event received = roundTrip(new EndTurn(user));

        assertInstanceOf(EndTurn.class, received);
        assertEquals(user, ((EndTurn) received).userID());
    }

    @Test
    void aStatusEventSurvivesTheFilter() throws Exception {
        String user = UUID.randomUUID().toString();
        Event received = roundTrip(new Tac(user, EndTurn.class));

        assertInstanceOf(Tac.class, received);
        assertEquals(user, ((Tac) received).userID());
    }
}
