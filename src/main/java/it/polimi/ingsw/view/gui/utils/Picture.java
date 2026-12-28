package it.polimi.ingsw.view.gui.utils;

import javafx.beans.InvalidationListener;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.transform.Transform;
import javafx.stage.Screen;
import javafx.stage.Window;

/**
 * A picture on the screen, always drawn from a copy near the size it has there.
 * <p>
 * A card is anything from a thumbnail in a pile to a third of the window, a module is a square of
 * the ship or a detail beside it, and the window itself can be any size. So the copy is chosen
 * again whenever any of that changes.
 *
 * @author Daniele Toniolo
 */
public final class Picture {
    /** How tall the pictures of the cards are, as they are kept. */
    public static final int CARD = 1104;

    /** How tall those of the modules are. */
    public static final int MODULE = 360;

    /** How tall those of everything small are: crates, crew, signs. */
    public static final int TOKEN = 192;

    /** How tall the faces of the players are. */
    public static final int TRUCKER = 384;

    /** How tall their shuttles are. */
    public static final int SHUTTLE = 192;

    /** How tall the hourglass is. */
    public static final int GLASS = 288;

    private final ImageView view;
    private final int full;
    private String path;

    /**
     * @param view what to show it in, whose size on the screen is given by its fit height
     * @param full how tall the pictures shown here are, as they are kept
     */
    public Picture(ImageView view, int full) {
        this.view = view;
        this.full = full;
        InvalidationListener again = _ -> draw();
        view.sceneProperty().addListener(again);
        view.fitHeightProperty().addListener(again);
        view.layoutBoundsProperty().addListener(again);
        view.localToSceneTransformProperty().addListener(again);
    }

    /**
     * Shows a picture in place of the one there is.
     *
     * @param path an absolute classpath path, such as {@code /image/components/0.png}
     */
    public void show(String path) {
        this.path = path;
        draw();
    }

    /** @return the picture on show, or null if there is none yet */
    public String shown() {
        return path;
    }

    private void draw() {
        // Listening is what asks for these again, so they are read whether or not they are needed.
        Transform placed = view.getLocalToSceneTransform();
        double tall = view.getLayoutBounds().getHeight();
        // With nothing in it yet it has no size of its own, only the one it was given.
        double height = view.getImage() == null ? view.getFitHeight() : tall;
        if (path == null || height <= 0) {
            return;
        }
        // Measured downwards: a card that turns over gets narrower, not shorter.
        double scale = Math.hypot(placed.getMxy(), placed.getMyy());
        Image image = Assets.image(path, full, height * scale * pixels());
        if (image != view.getImage()) {
            view.setImage(image);
        }
    }

    /** How many pixels there are to a point where it is shown, or will most likely be. */
    private double pixels() {
        Window window = view.getScene() == null ? null : view.getScene().getWindow();
        return window == null ? Screen.getPrimary().getOutputScaleY() : window.getOutputScaleY();
    }
}
