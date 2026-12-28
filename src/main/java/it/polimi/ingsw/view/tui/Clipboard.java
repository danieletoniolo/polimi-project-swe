package it.polimi.ingsw.view.tui;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Puts text on the clipboard from a terminal, with whatever the system has for it. Java's own way
 * would open a window toolkit behind a program that has no window.
 *
 * @author Daniele Toniolo
 */
public final class Clipboard {
    private static final int PATIENCE = 2;

    private Clipboard() {
    }

    /**
     * @param text what to copy
     * @return whether it is there. If not, the player has to select it on screen
     */
    public static boolean copy(String text) {
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<List<String>> ways = system.contains("mac") ? List.of(List.of("pbcopy"))
                : system.contains("win") ? List.of(List.of("clip"))
                : List.of(List.of("wl-copy"), List.of("xclip", "-selection", "clipboard"), List.of("xsel", "-ib"));
        return ways.stream().anyMatch(way -> feed(way, text));
    }

    private static boolean feed(List<String> command, String text) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try (OutputStream in = process.getOutputStream()) {
                in.write(text.getBytes(StandardCharsets.US_ASCII));
            }
            return process.waitFor(PATIENCE, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException e) {
            // Not installed, or no desktop to have a clipboard on.
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
