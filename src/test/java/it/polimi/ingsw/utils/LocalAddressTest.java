package it.polimi.ingsw.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the address a host is offered to read out.
 * <p>
 * It runs wherever the tests run — a laptop on a network, a build machine with none — so what is
 * asserted is what must hold everywhere: an answer always comes back, it is always something that
 * can be typed into the other players' clients, and loopback is always available as the answer for
 * everybody playing at one keyboard.
 *
 * @author Daniele Toniolo
 */
class LocalAddressTest {
    @Test
    @DisplayName("There is always an address to offer")
    void thereIsAlwaysAnAnswer() {
        String best = LocalAddress.best();

        assertFalse(best.isBlank());
        assertTrue(best.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}"),
                "it has to be something a player can type: " + best);
    }

    @Test
    @DisplayName("Loopback is always there, and always last")
    void loopbackIsTheFallback() {
        List<String> candidates = LocalAddress.candidates();

        assertFalse(candidates.isEmpty());
        assertTrue(candidates.contains("127.0.0.1"), "everybody at one keyboard needs this");
        assertTrue(candidates.getLast().equals("127.0.0.1"),
                "it is the last resort, so it sorts last: " + candidates);
        assertTrue(candidates.stream().distinct().count() == candidates.size(),
                "an address offered twice is just noise: " + candidates);
    }
}
