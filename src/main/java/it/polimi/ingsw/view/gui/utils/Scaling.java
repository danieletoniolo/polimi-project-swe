package it.polimi.ingsw.view.gui.utils;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.transform.Scale;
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
     * What a screen is drawn on, at the size it is drawn for: whatever is put here follows the window with the rest.
     *
     * @param root the screen's root
     */
    public static Group canvas(StackPane root) {
        return (Group) root.getChildren().stream().filter(Group.class::isInstance).findFirst().orElseThrow();
    }

    /**
     * Makes a screen's contents follow the window, now and whenever it changes: as large as fits,
     * keeping its proportions, in the middle.
     * <p>
     * Five screens carried this same block: the two listeners, and then the dance of waiting for a
     * scene and then for a window, because a screen is built before it has either and the first
     * fit would otherwise be computed against a size of zero.
     * <p>
     * It is the design canvas that goes in the middle, not whatever the contents happen to cover:
     * a flame that reaches below the bottom edge used to push the whole screen up.
     *
     * @param parent the screen's root
     * @param scaled the group holding everything drawn against the design canvas
     */
    public static void attach(Region parent, Node scaled) {
        Scale scale = new Scale(1, 1);
        scaled.getTransforms().add(scale);
        scaled.setManaged(false);
        ChangeListener<Number> fit = (_, _, _) -> {
            if (parent.getWidth() <= 0 || parent.getHeight() <= 0) {
                return;
            }
            double by = Math.min(parent.getWidth() / DESIGN_WIDTH, parent.getHeight() / DESIGN_HEIGHT);
            scale.setX(by);
            scale.setY(by);
            scaled.setLayoutX((parent.getWidth() - DESIGN_WIDTH * by) / 2);
            scaled.setLayoutY((parent.getHeight() - DESIGN_HEIGHT * by) / 2);
        };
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
