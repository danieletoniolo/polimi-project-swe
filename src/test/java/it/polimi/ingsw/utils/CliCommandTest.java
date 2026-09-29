package it.polimi.ingsw.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Checks the script the game writes into the player's own bin directory.
 * <p>
 * It is written once and then run by a shell that knows nothing about us, so the thing that has to
 * hold is the quoting: an application path is very likely to contain a space, and may contain an
 * apostrophe, and either one unquoted turns the script into a different command.
 *
 * @author Daniele Toniolo
 */
class CliCommandTest {
    private static final Path PLAIN = Path.of("/Applications/GalaxyTrucker.app/Contents/MacOS/galaxytrucker-tui");
    private static final Path SPACED = Path.of("/Applications/Galaxy Trucker Client.app/Contents/MacOS/galaxytrucker-tui");
    private static final Path APOSTROPHE = Path.of("/Users/o'brien/Applications/Galaxy Trucker.app/Contents/MacOS/galaxytrucker-tui");

    @Test
    @DisplayName("The shell script quotes the path and checks it is still there")
    void shellScript() {
        String script = CliCommand.script(SPACED, false);

        assertTrue(script.startsWith("#!/bin/sh\n"), "a shell has to be told what this is");
        assertTrue(script.contains(CliCommand.MARKER), "without the marker it can never be replaced");
        assertTrue(script.contains("APP='" + SPACED + "'"), "the path goes in single quotes:\n" + script);
        assertTrue(script.contains("exec \"$APP\" \"$@\""), "arguments have to reach the game");
        assertTrue(script.contains("[ -x \"$APP\" ]"), "it should say so when the app has moved");
    }

    @Test
    @DisplayName("An apostrophe in the path does not end the quoting")
    void apostropheInThePath() {
        String script = CliCommand.script(APOSTROPHE, false);

        // '\'' is the only way out of single quotes and back in that a shell accepts.
        assertTrue(script.contains("o'\\''brien"), "the apostrophe must be escaped:\n" + script);
        assertFalse(script.contains("APP='/Users/o'brien"), "otherwise the quoting ends early");
    }

    @Test
    @DisplayName("A real shell reads back exactly the path that went in")
    void aShellAgrees() throws Exception {
        // The only opinion that counts about quoting is the shell's, so ask one. Nothing here is
        // run: the script is cut down to echoing the variable it would otherwise exec.
        assumeFalse(AppImage.isWindows(), "there is no /bin/sh to ask");

        for (Path launcher : new Path[]{PLAIN, SPACED, APOSTROPHE}) {
            String probe = CliCommand.script(launcher, false)
                    .lines()
                    .filter(line -> line.startsWith("#!") || line.startsWith("APP="))
                    .collect(Collectors.joining("\n")) + "\nprintf '%s' \"$APP\"\n";

            Path file = Files.createTempFile("galaxytrucker-quoting", ".sh");
            try {
                Files.writeString(file, probe);
                Process shell = new ProcessBuilder("/bin/sh", file.toString())
                        .redirectErrorStream(true).start();
                String seen = new String(shell.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                assertEquals(0, shell.waitFor(), "the shell refused the script:\n" + probe);
                assertEquals(launcher.toString(), seen, "the shell read a different path");
            } finally {
                Files.deleteIfExists(file);
            }
        }
    }

    @Test
    @DisplayName("The batch file passes the arguments on")
    void batchFile() {
        String script = CliCommand.script(SPACED, true);

        assertTrue(script.startsWith("@echo off"), "the batch file should not echo itself");
        assertTrue(script.contains("rem " + CliCommand.MARKER));
        assertTrue(script.contains("\"" + SPACED + "\" %*"), "quoted, and %* passes the arguments");
        assertTrue(script.contains("\r\n"), "Windows reads a batch file with CRLF endings");
    }

    @Test
    @DisplayName("A plain path is left plain")
    void plainPath() {
        assertTrue(CliCommand.script(PLAIN, false).contains("APP='" + PLAIN + "'"));
        assertTrue(CliCommand.script(PLAIN, true).contains("\"" + PLAIN + "\" %*"));
    }

    @Test
    @DisplayName("Without an installed game there is nothing to install")
    void inertWhenNotPackaged() {
        assertFalse(CliCommand.isSupported(), "the test suite is not an app image");
        assertTrue(CliCommand.install() instanceof CliCommand.Result.Failed,
                "installing must refuse rather than write into the home of whoever ran the tests");
    }
}
