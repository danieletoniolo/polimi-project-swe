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
        return CACHE.computeIfAbsent(resourcePath, path -> new Image(
                Objects.requireNonNull(Assets.class.getResource(path), "No such image: " + path).toExternalForm()));
    }
}
