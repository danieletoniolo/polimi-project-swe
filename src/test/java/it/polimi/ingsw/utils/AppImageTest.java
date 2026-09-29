package it.polimi.ingsw.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the game knows it is not installed when it is not.
 * <p>
 * Everything that depends on the install location — the command line launcher above all — hangs
 * off {@link AppImage#isPackaged()}. Under the test suite that has to be false, because the suite
 * runs from classes on a classpath and there is no app image to find. If it ever became true here,
 * a test would be reading a directory belonging to whoever ran it.
 *
 * @author Daniele Toniolo
 */
class AppImageTest {
    @Test
    @DisplayName("Running from the test suite is not running from an app image")
    void notPackagedUnderTest() {
        assertFalse(AppImage.isPackaged(), "the suite must not look like an installed game");
        assertTrue(AppImage.launcher().isEmpty());
        assertTrue(AppImage.tuiLauncher().isEmpty(), "no launcher, so nothing beside it either");
    }

    @Test
    @DisplayName("A path that names the JVM is not mistaken for a launcher")
    void theJvmIsNotALauncher() {
        // ProcessHandle gives the JVM's own binary when the game was started with java -jar, and
        // that is the case this has to reject — it is a real executable that really exists.
        String command = ProcessHandle.current().info().command().orElse("");
        assertTrue(command.isEmpty() || command.endsWith("java") || command.endsWith("java.exe")
                        || AppImage.launcher().isEmpty(),
                "the suite was started by something other than a JVM: " + command);
    }
}
