package it.polimi.ingsw.view.tui.input;

import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Checks that keys become answers: arrows and Enter, typed text, a cursor on a grid.
 * <p>
 * The keyboard here is a pipe into a jline terminal, so the keys go through the same decoding as
 * in a real one. Keys are typed only once the question is asked, because keys pressed before it
 * are forgotten on purpose. The pipe is never closed: running out of keyboard ends the program.
 *
 * @author Daniele Toniolo
 */
class ParserTest {
    private PipedOutputStream keyboard;
    private Parser parser;

    @BeforeEach
    void terminal() throws IOException {
        PipedInputStream in = new PipedInputStream(4096);
        keyboard = new PipedOutputStream(in);
        Terminal terminal = TerminalBuilder.builder()
                .system(false)
                .streams(in, new ByteArrayOutputStream())
                .type("xterm-256color")
                .build();
        // As the frame leaves it: in line mode the terminal would take Backspace for itself.
        terminal.enterRawMode();
        parser = new Parser(terminal);
    }

    private static final ExecutorService ASKING = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable);
        thread.setDaemon(true);
        return thread;
    });

    /** Asks, waits until the question is up, types the keys, and returns the answer. */
    private <T> T answer(Callable<T> question, String keys) throws Exception {
        Future<T> answer = ASKING.submit(question);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (Parser.asking() instanceof Parser.Nothing) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("the question was never asked");
            }
            Thread.sleep(5);
        }
        keyboard.write(keys.getBytes(StandardCharsets.UTF_8));
        keyboard.flush();
        return answer.get(5, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("Arrows move through the options and wrap around; Enter picks")
    void choice() throws Exception {
        assertEquals(2, answer(() -> parser.getCommand(List.of("a", "b", "c")), "\033[B\033[B\r"));
        assertEquals(2, answer(() -> parser.getCommand(List.of("a", "b", "c")), "\033[A\r"),
                "up from the first is the last");
    }

    @Test
    @DisplayName("Text is typed, corrected and refused until it is right")
    void text() throws Exception {
        assertEquals("Daniele", answer(() -> parser.readNickname("nome"), "Dan\177\177aniele\r"));

        String digits = answer(() -> parser.readText("un numero", "", typed -> typed.matches("\\d+"), "solo cifre"),
                "ciao\r\177\177\177\17735\r");
        assertEquals("35", digits, "the wrong answer is refused, the corrected one taken");
    }

    @Test
    @DisplayName("A line break inside a paste is part of it, not the end of the answer")
    void pasted() throws Exception {
        assertEquals("GTiabc def", answer(() -> parser.readText("codice", "", _ -> true, ""),
                "\033[200~GTiabc\rdef\033[201~\r"));
    }

    @Test
    @DisplayName("A cursor moves over a grid as wide as the frame drew it, and going back gives up")
    void cursor() throws Exception {
        Parser.cursorColumns(4);
        assertEquals(5, answer(() -> parser.pick(10), "\033[C\033[B\r"), "right one, down a row of four");
        assertEquals(6, answer(() -> parser.pick(10, 5), "\033[C\r"), "starting where it was told");
        // Backspace, not Esc: a lone Esc is told from an arrow by waiting a moment for more, and
        // a terminal fed by a pipe never stops waiting. On a real one it takes a tenth of a second.
        assertEquals(-1, answer(() -> parser.pick(10), "\177"));
    }

    @Test
    @DisplayName("A screen changed from outside ends the question being asked")
    void changed() {
        parser.changeScreen();
        assertThrows(ScreenChanged.class, () -> assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> parser.getCommand(List.of("a", "b"))));
    }
}
