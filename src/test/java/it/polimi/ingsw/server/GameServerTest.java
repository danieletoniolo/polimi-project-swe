package it.polimi.ingsw.server;

import it.polimi.ingsw.network.exceptions.ConnectionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that a server which cannot start leaves the program able to try again.
 * <p>
 * This is the whole reason the steps inside {@code start} are ordered the way they are.
 * {@code MatchController.setUp} can only ever be called once and has no way back, so it goes last:
 * before, a port clash — which is the ordinary way hosting fails, because a dedicated server is
 * already running — used to happen after it, leaving the program unable to host for the rest of
 * its life.
 * <p>
 * The ports here are ones the test takes itself, never 2550 and 2551, so running this cannot
 * collide with a server somebody has open.
 *
 * @author Daniele Toniolo
 */
class GameServerTest {
    @Test
    @DisplayName("A taken port is refused by name, and nothing is left running")
    void aTakenPortIsRefused() throws IOException {
        try (ServerSocket taken = new ServerSocket(0)) {
            int occupied = taken.getLocalPort();
            int free = freePort();

            ConnectionException refused = assertThrows(ConnectionException.class,
                    () -> GameServer.start("127.0.0.1", occupied, free));

            assertTrue(refused.getMessage().contains(String.valueOf(occupied)),
                    "the message has to say which port: " + refused.getMessage());
            assertEquals(java.util.Optional.empty(), GameServer.running(),
                    "a refused start must leave the program free to try again");
        }
    }

    @Test
    @DisplayName("The second port is checked too")
    void theRmiPortIsCheckedAsWell() throws IOException {
        try (ServerSocket taken = new ServerSocket(0)) {
            int occupied = taken.getLocalPort();

            ConnectionException refused = assertThrows(ConnectionException.class,
                    () -> GameServer.start("127.0.0.1", freePort(), occupied));

            assertTrue(refused.getMessage().contains(String.valueOf(occupied)));
            assertEquals(java.util.Optional.empty(), GameServer.running());
        }
    }

    /** A port nobody is on, as far as the operating system knows a moment ago. */
    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
