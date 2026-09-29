package it.polimi.ingsw.utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Where the game is installed, when it was installed rather than run from a jar.
 * <p>
 * Only an app image built by {@code jpackage} can answer this. Run from Maven, from an IDE or
 * with {@code java -jar}, every method here says "not packaged" — which is deliberate: everything
 * that depends on knowing the install location is then simply absent instead of half working.
 *
 * @author Daniele Toniolo
 */
public final class AppImage {
    /**
     * The launcher jpackage adds beside the main one, the one that starts the terminal interface.
     * We choose this name ourselves, so nothing has to guess the application's display name or
     * pick between two {@code .cfg} files.
     */
    private static final String TUI_LAUNCHER = "galaxytrucker-tui";

    /** What the JVM was started with, when a jpackage launcher started it. Undocumented. */
    private static final String APP_PATH = "jpackage.app-path";

    private AppImage() {
    }

    /**
     * @return true when the game is running from an app image
     */
    public static boolean isPackaged() {
        return launcher().isPresent();
    }

    /**
     * Finds the executable that started this game.
     * <p>
     * {@code jpackage.app-path} is set by the native launcher on every platform and holds the
     * executable itself, not the directory around it — verified by reading the launcher's own
     * {@code JPACKAGE_DEBUG} trace. It is not in the documentation, so the process command is
     * kept as a second opinion: the launcher calls into the JVM in-process rather than forking
     * one, which is what makes that command the launcher and not {@code java}.
     *
     * @return the launcher, or empty when the game is not running from an app image
     */
    public static Optional<Path> launcher() {
        String declared = System.getProperty(APP_PATH);
        if (declared != null && !declared.isBlank()) {
            Path path = Path.of(declared);
            if (Files.isExecutable(path)) {
                return Optional.of(path);
            }
        }
        return ProcessHandle.current().info().command()
                .map(Path::of)
                .filter(AppImage::isNotTheJvm)
                .filter(Files::isExecutable);
    }

    /**
     * Finds the launcher that opens the terminal interface.
     * <p>
     * It sits beside the main one, under whatever name we gave it at packaging time.
     *
     * @return the terminal launcher, or empty when it is missing or the game is not packaged
     */
    public static Optional<Path> tuiLauncher() {
        return launcher()
                .map(Path::getParent)
                .map(directory -> directory.resolve(isWindows() ? TUI_LAUNCHER + ".exe" : TUI_LAUNCHER))
                .filter(Files::isExecutable);
    }

    /**
     * @return true when this is Windows, where executables and scripts are named differently
     */
    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * @return true when this is macOS
     */
    public static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    /** A plain {@code java -jar} run: the command is the JVM, and it tells us nothing. */
    private static boolean isNotTheJvm(Path command) {
        String name = command.getFileName().toString().toLowerCase(Locale.ROOT);
        return !name.equals("java") && !name.equals("java.exe") && !name.equals("javaw.exe");
    }
}
