package it.polimi.ingsw.view.tui;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.TuiScreens;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the frame always fills the terminal exactly, whatever the screen asks for.
 * <p>
 * The old screens never knew how big the terminal was: a long line wrapped and pushed everything
 * below it down, a short terminal scrolled the top away. Every frame here is exactly as many rows
 * and columns as the terminal has, or it says how many it would need.
 *
 * @author Daniele Toniolo
 */
class FrameTest {
    /** A screen with a body of a given size and nothing else. */
    private record Stub(int width, int height, String question) implements TuiScreenView {
        @Override
        public Block body(int w, int h) {
            return Block.drawn(height, _ -> "x".repeat(width));
        }

        @Override
        public String lineBeforeInput() {
            return question;
        }

        @Override
        public void readCommand(Parser parser) {
        }

        @Override
        public TuiScreenView setNewScreen() {
            return this;
        }

        @Override
        public void setMessage(String message) {
        }

        @Override
        public TuiScreens getType() {
            return TuiScreens.Menu;
        }

        @Override
        public void setNextScreen(TuiScreenView nextScreen) {
        }
    }

    private static final Parser.Ask OPTIONS = new Parser.Choice(
            List.of("Prendi una tessera", "Posa la tessera", "Ruota la tessera", "Guarda un mazzetto"), 1);

    @BeforeAll
    static void italian() {
        I18n.setLocale(Locale.ITALIAN);
    }

    private static void assertExactly(List<String> frame, int width, int height) {
        assertEquals(height, frame.size(), "one line per row");
        for (String line : frame) {
            assertEquals(width, Text.width(line), "every line as wide as the terminal: [" + Text.strip(line) + "]");
        }
    }

    @Test
    @DisplayName("Every frame is exactly the size of the terminal")
    void exactSize() {
        for (int[] size : new int[][]{{200, 55}, {120, 40}, {80, 24}, {60, 16}, {40, 10}, {12, 4}}) {
            assertExactly(Frame.compose(new Stub(30, 5, "Comandi:"), OPTIONS, size[0], size[1]), size[0], size[1]);
        }
    }

    @Test
    @DisplayName("A body too big for the terminal is not cut: the frame says what it needs")
    void tooSmall() {
        List<String> frame = Frame.compose(new Stub(150, 50, ""), OPTIONS, 100, 30);
        assertExactly(frame, 100, 30);
        String text = String.join("\n", frame.stream().map(Text::strip).toList());
        assertTrue(text.contains(I18n.get("tui.tooSmall")), text);
        assertTrue(text.contains("152"), "the width it needs is said: " + text);
    }

    @Test
    @DisplayName("Options go in as many columns as fit, and the chosen one is marked")
    void columns() {
        List<String> wide = Frame.compose(new Stub(10, 2, "Comandi:"), OPTIONS, 120, 20).stream().map(Text::strip).toList();
        assertTrue(wide.stream().anyMatch(line -> line.contains("Prendi una tessera") && line.contains("Guarda un mazzetto")),
                "four short options sit on one row at 120 columns");
        assertTrue(wide.stream().anyMatch(line -> line.contains("▸ Posa la tessera")));
        assertEquals(1, Frame.commandRows());

        List<String> narrow = Frame.compose(new Stub(10, 2, "Comandi:"), OPTIONS, 40, 20).stream().map(Text::strip).toList();
        assertTrue(narrow.stream().noneMatch(line -> line.contains("Prendi una tessera") && line.contains("Posa la tessera")),
                "at 40 columns they are one under the other");
        assertEquals(4, Frame.commandRows());
    }

    @Test
    @DisplayName("Short of room, the options go on one line and the spacing goes, before giving up")
    void tight() {
        // Twenty rows of body: too many for the roomy frame at 24, enough for the tight one.
        List<String> frame = Frame.compose(new Stub(30, 20, "Comandi:"), OPTIONS, 80, 24).stream().map(Text::strip).toList();
        assertExactly(Frame.compose(new Stub(30, 20, "Comandi:"), OPTIONS, 80, 24), 80, 24);
        assertTrue(frame.stream().anyMatch(line -> line.contains("▸ Posa la tessera") && line.contains("2/4")),
                "the chosen option, and where it is among them: " + frame);
        assertTrue(frame.stream().noneMatch(line -> line.contains("Prendi una tessera")), "only the chosen one is shown");
        assertTrue(frame.stream().noneMatch(line -> line.startsWith("──")), "no rule over the commands");
        assertEquals(4, Frame.commandRows(), "one row per option: left and right have no column to jump to");
    }

    @Test
    @DisplayName("A line being typed shows what was typed, and why it was refused")
    void field() {
        Parser.Ask field = new Parser.Field("Scrivi il tuo nome:", "Danie", "Solo lettere e numeri");
        List<String> frame = Frame.compose(new Stub(10, 2, "ignored while typing"), field, 80, 24).stream().map(Text::strip).toList();
        assertTrue(frame.stream().anyMatch(line -> line.contains("Scrivi il tuo nome: Danie")));
        assertTrue(frame.stream().anyMatch(line -> line.contains("Solo lettere e numeri")));
        assertTrue(frame.stream().noneMatch(line -> line.contains("ignored while typing")),
                "the question over the options is not shown over a line being typed");
    }

    @Test
    @DisplayName("A line too long for the terminal shows its end, where the cursor is")
    void longField() {
        Parser.Ask field = new Parser.Field("Codice:", "GTr" + "x".repeat(150) + "FINE", null);
        List<String> frame = Frame.compose(new Stub(10, 2, ""), field, 80, 24);
        assertExactly(frame, 80, 24);
        assertTrue(frame.stream().map(Text::strip).anyMatch(line -> line.contains("Codice: …x") && line.contains("xFINE")));
    }
}
