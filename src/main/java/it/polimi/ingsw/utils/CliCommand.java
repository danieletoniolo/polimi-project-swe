package it.polimi.ingsw.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;
import java.util.prefs.Preferences;

/**
 * The command that opens the game in a terminal.
 * <p>
 * The app image opens a window. Someone who wants the terminal interface needs a way to ask for
 * it, and a path into an application bundle is not something anybody should have to type. So the
 * game can write a small script somewhere the shell already looks.
 * <p>
 * Everything here is inert unless the game is running from an app image: there is nothing to point
 * a command at otherwise.
 *
 * @author Daniele Toniolo
 */
public final class CliCommand {
    /** The line that says we wrote this file. Nothing without it is ever overwritten or deleted. */
    static final String MARKER = "Galaxy Trucker command line launcher";

    private static final String NAME = "galaxytrucker";

    private static final Preferences PREFS = Preferences.userNodeForPackage(CliCommand.class);
    private static final String INSTALLED_KEY = "cli.installedPath";
    private static final String PROMPTED_KEY = "cli.prompted";

    private CliCommand() {
    }

    /** What happened, in a form the interface can turn into a sentence. */
    public sealed interface Result {
        /** Written for the first time. {@code profileHint} names the file that puts it on PATH. */
        record Installed(Path file, String profileHint) implements Result {
        }

        /** It was already there and now points at where the game actually is. */
        record Repointed(Path file) implements Result {
        }

        /** Taken away again. */
        record Removed(Path file) implements Result {
        }

        /** Nothing was written. {@code messageKey} says why, {@code detail} says where. */
        record Failed(String messageKey, String detail) implements Result {
        }
    }

    /**
     * @return true when there is an installed game for a command to point at
     */
    public static boolean isSupported() {
        return AppImage.tuiLauncher().isPresent();
    }

    /**
     * @return where the command is, when we put it there and it is still ours
     */
    public static Optional<Path> installedAt() {
        String remembered = PREFS.get(INSTALLED_KEY, null);
        if (remembered == null) {
            return Optional.empty();
        }
        Path file = Path.of(remembered);
        return isOurs(file) ? Optional.of(file) : Optional.empty();
    }

    /**
     * @return true when the player has already been asked once whether they want the command
     */
    public static boolean alreadyAsked() {
        return PREFS.getBoolean(PROMPTED_KEY, false);
    }

    /**
     * Remembers that the question has been put, however it was answered — including by closing the
     * dialog. Otherwise "on first launch" quietly becomes "on every launch".
     */
    public static void rememberAsked() {
        PREFS.putBoolean(PROMPTED_KEY, true);
    }

    /**
     * Writes the command where the shell will find it.
     *
     * @return what happened
     */
    public static Result install() {
        Optional<Path> launcher = AppImage.tuiLauncher();
        if (launcher.isEmpty()) {
            return new Result.Failed("cli.failed.unsupported", "");
        }
        Path directory = targetDirectory();
        Path file = directory.resolve(fileName());

        boolean replacing = Files.exists(file);
        if (replacing && !isOurs(file)) {
            // Somebody's own script by the same name. Not ours to overwrite.
            return new Result.Failed("cli.failed.occupied", file.toString());
        }
        try {
            Files.createDirectories(directory);
            Files.writeString(file, script(launcher.get()));
            makeExecutable(file);
        } catch (IOException e) {
            return new Result.Failed("cli.failed.permission", directory.toString());
        }
        PREFS.put(INSTALLED_KEY, file.toString());
        return replacing ? new Result.Repointed(file) : new Result.Installed(file, profileFile());
    }

    /**
     * Takes the command away again.
     *
     * @return what happened
     */
    public static Result uninstall() {
        Optional<Path> file = installedAt();
        if (file.isEmpty()) {
            return new Result.Failed("cli.failed.notInstalled", "");
        }
        try {
            Files.deleteIfExists(file.get());
        } catch (IOException e) {
            return new Result.Failed("cli.failed.permission", file.get().toString());
        }
        PREFS.remove(INSTALLED_KEY);
        return new Result.Removed(file.get());
    }

    /**
     * Builds the script that starts the game.
     * <p>
     * A script rather than a symbolic link, for two reasons: it can carry the marker that makes
     * replacing and removing it safe, and it can say something useful when the application has
     * been moved since.
     *
     * @param launcher the terminal launcher inside the app image
     * @return the whole file, ready to be written
     */
    static String script(Path launcher) {
        return script(launcher, AppImage.isWindows());
    }

    /**
     * The same, with the platform named rather than asked for, so it can be checked without
     * pretending to be a different operating system.
     *
     * @param launcher the terminal launcher inside the app image
     * @param windows  true for the batch file, false for the shell script
     * @return the whole file, ready to be written
     */
    static String script(Path launcher, boolean windows) {
        if (windows) {
            return "@echo off\r\n"
                    + "rem " + MARKER + " - safe to delete.\r\n"
                    + "\"" + launcher + "\" %*\r\n";
        }
        // Single quotes, with ' escaped the only way a shell allows, so a path holding a space or
        // an apostrophe survives being written into a script.
        String quoted = "'" + launcher.toString().replace("'", "'\\''") + "'";
        return "#!/bin/sh\n"
                + "# " + MARKER + " - safe to delete.\n"
                + "APP=" + quoted + "\n"
                + "[ -x \"$APP\" ] || { echo \"Galaxy Trucker is not where it was installed:"
                + " $APP\" >&2; exit 1; }\n"
                + "exec \"$APP\" \"$@\"\n";
    }

    /**
     * Where the command goes, per platform. Always inside the player's own home, so nothing here
     * ever needs a password.
     *
     * @return the directory to write into
     */
    static Path targetDirectory() {
        String home = System.getProperty("user.home");
        if (AppImage.isWindows()) {
            String local = System.getenv("LOCALAPPDATA");
            Path base = local != null ? Path.of(local) : Path.of(home, "AppData", "Local");
            // WindowsApps is already on PATH on Windows 10 and 11, which is the difference between
            // a command that works and one that needs the PATH edited — an edit that goes wrong
            // badly and cannot be undone safely.
            Path windowsApps = base.resolve("Microsoft").resolve("WindowsApps");
            return Files.isDirectory(windowsApps) ? windowsApps
                    : base.resolve("Programs").resolve("GalaxyTrucker");
        }
        String xdg = System.getenv("XDG_BIN_HOME");
        if (xdg != null && !xdg.isBlank()) {
            return Path.of(xdg);
        }
        return Path.of(home, ".local", "bin");
    }

    /**
     * @return the file name of the command on this platform
     */
    static String fileName() {
        return AppImage.isWindows() ? NAME + ".cmd" : NAME;
    }

    /**
     * The file that puts the directory on PATH, for the sentence shown after installing.
     * <p>
     * Checking {@code PATH} itself is no use: for an application opened from the Finder that is
     * the short list the launcher service hands out, not the one the player's shell builds. So the
     * line is always offered rather than offered conditionally.
     *
     * @return the profile file to mention, empty on Windows where the directory is already on PATH
     */
    static String profileFile() {
        if (AppImage.isWindows()) {
            return "";
        }
        return AppImage.isMac() ? "~/.zprofile" : "~/.profile";
    }

    /** True when the file exists and carries our marker, so replacing or deleting it is ours to do. */
    private static boolean isOurs(Path file) {
        try {
            return Files.isRegularFile(file) && Files.readString(file).contains(MARKER);
        } catch (IOException e) {
            return false;
        }
    }

    private static void makeExecutable(Path file) throws IOException {
        if (Files.getFileStore(file).supportsFileAttributeView(PosixFileAttributeView.class)) {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }
}
