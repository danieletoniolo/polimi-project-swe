package it.polimi.ingsw.view.gui.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks which copy of a picture is loaded for the size it is shown at.
 *
 * @author Daniele Toniolo
 */
class AssetsTest {
    @Test
    @DisplayName("A picture is halved for as long as it covers what is shown")
    void halved() {
        assertEquals(1104, Assets.halved(1104, 900));
        assertEquals(1104, Assets.halved(1104, 553));
        assertEquals(552, Assets.halved(1104, 552));
        assertEquals(552, Assets.halved(1104, 413));
        assertEquals(138, Assets.halved(1104, 110));
    }

    @Test
    @DisplayName("A picture shown larger than it is, or not placed yet, is left whole")
    void whole() {
        assertEquals(1104, Assets.halved(1104, 2000));
        assertEquals(1104, Assets.halved(1104, 0));
    }

    @Test
    @DisplayName("Halving stops where the sides would no longer be whole")
    void stops() {
        assertEquals(69, Assets.halved(1104, 1));
    }
}
