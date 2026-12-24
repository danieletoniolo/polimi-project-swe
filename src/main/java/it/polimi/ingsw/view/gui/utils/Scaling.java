package it.polimi.ingsw.view.gui.utils;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.stage.Window;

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

    /**
     * Makes a screen's contents follow the window, now and whenever it changes.
     * <p>
     * Five screens carried this same block: the two listeners, and then the dance of waiting for a
     * scene and then for a window, because a screen is built before it has either and the first
     * fit would otherwise be computed against a size of zero.
     *
     * @param parent the screen's root
     * @param scaled the group holding everything drawn against the design canvas
     */
    public static void attach(Region parent, Node scaled) {
        ChangeListener<Number> fit = fitToParent(parent, scaled);
        parent.widthProperty().addListener(fit);
        parent.heightProperty().addListener(fit);

        scaled.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                return;
            }
            Platform.runLater(() -> {
                fit.changed(null, null, null);
                if (scene.getWindow() == null) {
                    // Once only. The scene outlives every screen shown in it, so a listener left
                    // on it kept the screen in memory for as long as the game was open.
                    scene.windowProperty().addListener(new ChangeListener<>() {
                        @Override
                        public void changed(ObservableValue<? extends Window> window, Window before, Window now) {
                            window.removeListener(this);
                            Platform.runLater(() -> fit.changed(null, null, null));
                        }
                    });
                }
            });
        });

        // And once straight away, for a screen that is swapped into a window that already exists.
        fit.changed(null, null, null);
    }
}
