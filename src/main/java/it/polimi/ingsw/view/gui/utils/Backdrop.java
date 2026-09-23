package it.polimi.ingsw.view.gui.utils;

import it.polimi.ingsw.utils.Logger;
import javafx.scene.layout.Region;

import java.net.URL;

/**
 * The space behind a screen.
 * <p>
 * Eight screens each built the same CSS string by hand and set it with setStyle, which also
 * wiped whatever else that node's inline style said.
 *
 * @author Daniele Toniolo
 */
public final class Backdrop {
    /** Outside a game: the blue one. */
    public static final String MENU = "/image/background/background1.png";

    /** In a game: the violet one. */
    public static final String GAME = "/image/background/background2.png";

    private Backdrop() {
    }

    /**
     * Puts a background image behind a screen.
     *
     * @param region the screen's root
     * @param image  one of {@link #MENU} or {@link #GAME}
     */
    public static void apply(Region region, String image) {
        URL url = Backdrop.class.getResource(image);
        if (url == null) {
            Logger.getInstance().logError("Missing background: " + image, true);
            return;
        }
        region.setStyle("-fx-background-image: url('" + url.toExternalForm() + "'); "
                + "-fx-background-size: cover; "
                + "-fx-background-position: center center; "
                + "-fx-background-repeat: no-repeat;");
    }
}
