package it.polimi.ingsw.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Where the game keeps what it writes, on each operating system.
 *
 * @author Daniele Toniolo
 */
public class Launcher {
    /**
     * Static string to define the name of the application.
     * It is used to create the folder where the game files are stored.
     */
    private static final String name = "GalaxyTrucker";

    /**
     * Static method to get the data folder path based on the operating system.
     * It creates the folder if it doesn't exist and returns the path.
     *
     * @return {@link Path} to the data folder
     * @throws IOException if an I/O error occurs
     */
    public static Path getDataFolder() throws IOException {
        String os = System.getProperty("os.name").toLowerCase();
        Path path;
        if (os.contains("win")) {
            path = Paths.get(System.getenv("APPDATA"), name);
        } else if (os.contains("mac")) {
            path = Paths.get(System.getProperty("user.home"), "Library", "Application Support", name);
        } else {
            path = Paths.get(System.getProperty("user.home"), "." + name);
        }

        // Create the directory if it doesn't exist
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }

        return path;
    }
}
