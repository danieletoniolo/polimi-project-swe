package it.polimi.ingsw.view.gui.utils;

import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.layout.Region;

/**
 * Keeps a screen's contents fitting inside the window.
 * <p>
 * Every screen is laid out against a fixed canvas and then scaled as a whole, so five of them
 * carried the same listener and their own pair of constants for the same 1600 by 900 — under two
 * different names, which is how the same number came to be written ten times.
 *
 * @author Daniele Toniolo
 */
public final class Scaling {
    /** The canvas the FXML of every screen is drawn against. */
    public static final double DESIGN_WIDTH = 1600;

    /** The canvas the FXML of every screen is drawn against. */
    public static final double DESIGN_HEIGHT = 900;

    private Scaling() {
    }

    /**
     * A listener that scales {@code scaled} so the design canvas fits inside {@code parent},
     * keeping its proportions.
     *
     * @param parent the container whose size to follow
     * @param scaled the node to scale, usually the screen's whole content
     * @return the listener, to attach to the parent's width and height
     */
    public static ChangeListener<Number> fitToParent(Region parent, Node scaled) {
        return (_, _, _) -> {
            if (parent.getWidth() <= 0 || parent.getHeight() <= 0) {
                return;
            }
            double scale = Math.min(parent.getWidth() / DESIGN_WIDTH, parent.getHeight() / DESIGN_HEIGHT);
            scaled.setScaleX(scale);
            scaled.setScaleY(scale);
        };
    }
}
