package it.polimi.ingsw.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the command line is read forgivingly.
 * <p>
 * The case that matters is the last one: a launcher is handed arguments by whoever starts it, and
 * the Finder passes its own. A parser that refused them would turn a double click into a crash.
 *
 * @author Daniele Toniolo
 */
class ArgsTest {
    @Test
    @DisplayName("A flag is found wherever it sits, and in whatever case")
    void flags() {
        assertTrue(Args.has(new String[]{"--tui"}, "--tui"));
        assertTrue(Args.has(new String[]{"--lang=it", "--tui"}, "--tui"));
        assertTrue(Args.has(new String[]{"--tui", "--lang=it"}, "--tui"));
        assertTrue(Args.has(new String[]{"--TUI"}, "--tui"));

        assertFalse(Args.has(new String[]{"--lang=it"}, "--tui"));
        assertFalse(Args.has(new String[]{}, "--tui"));
        assertFalse(Args.has(null, "--tui"));
    }

    @Test
    @DisplayName("A value is read from --name=value")
    void values() {
        assertEquals(Optional.of("it"), Args.value(new String[]{"--lang=it"}, "lang"));
        assertEquals(Optional.of("it"), Args.value(new String[]{"--tui", "--lang=it"}, "lang"));
        assertEquals(Optional.of("IT"), Args.value(new String[]{"--LANG=IT"}, "lang"),
                "the name is matched loosely, the value is kept as written");

        assertEquals(Optional.empty(), Args.value(new String[]{"--lang="}, "lang"));
        assertEquals(Optional.empty(), Args.value(new String[]{"--lang"}, "lang"));
        assertEquals(Optional.empty(), Args.value(new String[]{}, "lang"));
        assertEquals(Optional.empty(), Args.value(null, "lang"));
    }

    @Test
    @DisplayName("An argument nobody planned for is ignored, not fatal")
    void unknownArgumentsAreHarmless() {
        // What LaunchServices hands a double-clicked application on macOS.
        String[] fromTheFinder = {"-psn_0_1234567", "-NSDocumentRevisionsDebugMode", "YES"};

        assertFalse(Args.has(fromTheFinder, "--tui"));
        assertEquals(Optional.empty(), Args.value(fromTheFinder, "lang"));

        String[] mixed = {"-psn_0_1234567", "--tui", "nonsense", "--lang=en", null};
        assertTrue(Args.has(mixed, "--tui"));
        assertEquals(Optional.of("en"), Args.value(mixed, "lang"));
    }
}
