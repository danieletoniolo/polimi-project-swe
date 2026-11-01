package it.polimi.ingsw.view.gui.utils;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.effects.Starfield;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.net.URL;

/**
 * The space behind a screen, and the veil that separates it from the screen itself.
 * <p>
 * Eight screens each built the same CSS string by hand and set it with setStyle, which also wiped
 * whatever else that node's inline style said. And the interface sat straight on the illustration
 * with nothing between them, so controls read as things dropped on a picture rather than as an
 * interface: a vignette darkest at the edges gives the art somewhere to be without competing.
 *
 * @author Daniele Toniolo
 */
public final class Backdrop {
    /** Outside a game: the blue one. */
    public static final String MENU = "/image/background/background1.png";

    /** In a game: the violet one. */
    public static final String GAME = "/image/background/background2.png";

    /** Clear enough in the middle to see the art, dark enough at the edges to read a label on. */
    private static final String VEIL =
            "-fx-background-color: radial-gradient(center 50% 45%, radius 80%, "
                    + "rgba(11, 14, 36, 0.30) 0%, rgba(11, 14, 36, 0.80) 100%);";

    private Backdrop() {
    }

    /**
     * Puts a background image behind a screen, with a veil over it.
     *
     * @param root  the screen's root
     * @param image one of {@link #MENU} or {@link #GAME}
     */
    public static void apply(StackPane root, String image) {
        URL url = Backdrop.class.getResource(image);
        if (url == null) {
            Logger.getInstance().logError("Missing background: " + image, true);
            return;
        }
        root.setStyle("-fx-background-image: url('" + url.toExternalForm() + "'); "
                + "-fx-background-size: cover; "
                + "-fx-background-position: center center; "
                + "-fx-background-repeat: no-repeat;");

        // Index 0: above the root's own background, below everything the screen puts on it.
        Region veil = new Region();
        veil.setStyle(VEIL);
        veil.setMouseTransparent(true);
        veil.prefWidthProperty().bind(root.widthProperty());
        veil.prefHeightProperty().bind(root.heightProperty());
        root.getChildren().add(0, veil);

        // The menus are where people wait. Stars drifting past make it a place, not a picture.
        if (MENU.equals(image)) {
            Starfield.behind(root, 1);
        }
    }
}
