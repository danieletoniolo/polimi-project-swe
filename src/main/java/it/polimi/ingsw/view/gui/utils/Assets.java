package it.polimi.ingsw.view.gui.utils;

import javafx.scene.image.Image;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads an image once and hands out the same one afterwards.
 * <p>
 * The small overlays — cargo, energy, crew — were already held in static fields, but the two
 * families that matter were not: a tile and a card were decoded afresh inside every
 * {@code react()}. A level 2 ship carries around thirty tiles and the model notifies on every
 * event, so a single turn decoded the same JPEGs over and over.
 * <p>
 * A JavaFX {@link Image} is immutable once loaded and can be shown by several nodes at once, so
 * there is nothing to copy.
 *
 * @author Daniele Toniolo
 */
public final class Assets {
    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();

    private Assets() {
    }

    /**
     * The image at a classpath location, loaded the first time it is asked for.
     *
     * @param resourcePath an absolute classpath path, such as {@code /image/card/en/0.jpg}
     * @return the image
     * @throws NullPointerException if there is no such resource
     */
    public static Image image(String resourcePath) {
        return CACHE.computeIfAbsent(resourcePath, path -> new Image(address(path)));
    }

    /**
     * The same image, brought down to about the size it is shown at.
     * <p>
     * JavaFX shrinks a picture on screen by mixing four of its pixels for each one it draws, however
     * many there are. Past half the size it skips some, and a drawing turns to grain. Reduced while it
     * loads, every pixel counts.
     *
     * @param resourcePath an absolute classpath path, such as {@code /image/card/en/0.jpg}
     * @param full         how tall the image is
     * @param shown        how tall it is on the screen, in pixels, or 0 if that is not known yet
     * @return the image, never shorter than what is shown unless it is so to begin with
     */
    public static Image image(String resourcePath, int full, double shown) {
        int height = halved(full, shown);
        return height == full ? image(resourcePath) : CACHE.computeIfAbsent(resourcePath + "@" + height,
                _ -> new Image(address(resourcePath), 0, height, true, true));
    }

    /**
     * Halves a height for as long as it still covers what is shown. By halves, and not to the exact
     * size, so that dragging the edge of the window does not decode a new image at every step.
     */
    static int halved(int full, double shown) {
        int height = full;
        while (shown > 0 && height % 2 == 0 && height / 2.0 >= shown) {
            height /= 2;
        }
        return height;
    }

    private static String address(String resourcePath) {
        return Objects.requireNonNull(Assets.class.getResource(resourcePath), "No such image: " + resourcePath).toExternalForm();
    }
}
