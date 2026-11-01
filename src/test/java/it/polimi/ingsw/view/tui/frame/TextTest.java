package it.polimi.ingsw.view.tui.frame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that text is measured in columns, not in characters.
 * <p>
 * The difference is the whole reason the old screens drifted: a coloured name is longer than it
 * looks, a wide character is wider than it counts, and padding by {@code length()} gets both wrong.
 *
 * @author Daniele Toniolo
 */
class TextTest {
    private static final String RED_NAME = "\033[31mDaniele\033[0m";

    @Test
    @DisplayName("Colour escapes take no room, wide characters take two columns")
    void width() {
        assertEquals(7, Text.width(RED_NAME));
        assertEquals(7, Text.width("╭─────╮"));
        assertEquals(2, Text.width("🚀"));
        assertEquals(0, Text.width(""));
        assertEquals(0, Text.width(null));
    }

    @Test
    @DisplayName("Padding fills to the width, and cutting stops at it")
    void pad() {
        assertEquals("abc  ", Text.pad("abc", 5));
        assertEquals("ab", Text.pad("abcdef", 2));
        assertEquals(10, Text.width(Text.pad(RED_NAME, 10)));
        assertEquals(3, Text.width(Text.pad(RED_NAME, 3)));
        assertTrue(Text.pad(RED_NAME, 10).endsWith(Text.RESET + "   "),
                "the colour is closed before the filling, or the spaces would be red");
        assertEquals("", Text.pad("abc", 0));
    }

    @Test
    @DisplayName("A cut line says it was cut")
    void fit() {
        assertEquals("Prend…", Text.strip(Text.fit("Prendi una tessera", 6)));
        assertEquals("Prendi", Text.strip(Text.fit("Prendi", 6)));
    }

    @Test
    @DisplayName("A sentence is broken between words, and no line is wider than asked")
    void wrap() {
        assertEquals(List.of("La partita gira su", "questa macchina."),
                Text.wrap("La partita gira su questa macchina.", 20));
        assertEquals(List.of("abcde", "fgh"), Text.wrap("abcdefgh", 5), "a word too long for a line is cut");
        assertEquals(List.of(""), Text.wrap("", 10));
        for (String line : Text.wrap("Gli altri giocatori scrivono questo indirizzo nella loro schermata", 12)) {
            assertTrue(Text.width(line) <= 12, line);
        }
    }

    @Test
    @DisplayName("Stripping leaves only what is printed")
    void strip() {
        assertEquals("Daniele", Text.strip(RED_NAME));
        assertEquals("  ab  ", Text.strip(Text.center("ab", 6)));
    }
}
