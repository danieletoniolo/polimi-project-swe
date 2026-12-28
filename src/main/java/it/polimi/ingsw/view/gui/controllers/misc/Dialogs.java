package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * A panel over the screen, opened and closed the same way every time.
 * <p>
 * The settings, the offer of a command line launcher and the host question all want the same
 * thing: a dark veil, a bordered panel in the middle, a fade in, a fade out. Each had written it
 * out for itself, so they drifted — which is exactly how the game ended up with four copies of a
 * panel showing another player's ship, one of which had lost its fade.
 *
 * @author Daniele Toniolo
 */
public final class Dialogs {
    private Dialogs() {
    }

    /**
     * Builds the panel a dialog's contents sit on.
     *
     * @param width    how wide it may grow
     * @param children what goes in it, top to bottom
     * @return the panel
     */
    public static VBox panel(double width, Node... children) {
        VBox panel = new VBox(18, children);
        panel.getStyleClass().add("gt-dialog");
        panel.setAlignment(Pos.CENTER);
        panel.setMaxWidth(width);
        panel.setMaxHeight(VBox.USE_PREF_SIZE);
        return panel;
    }

    /**
     * Puts a panel over a screen and fades it in.
     *
     * @param parent      the screen's root
     * @param panel       what to show
     * @param closeOnVeil whether clicking outside the panel puts it away. A question that has to
     *                    be answered says false.
     * @return the overlay, to hand back to {@link #dismiss}
     */
    public static StackPane show(StackPane parent, VBox panel, boolean closeOnVeil) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("gt-scrim");
        overlay.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);

        if (closeOnVeil) {
            overlay.setOnMouseClicked(event -> {
                if (event.getTarget() == overlay) {
                    dismiss(parent, overlay);
                }
            });
        } else {
            // Still swallow the click, or it reaches whatever is underneath.
            overlay.setOnMouseClicked(javafx.event.Event::consume);
        }

        parent.getChildren().add(overlay);
        overlay.toFront();
        overlay.setOpacity(0);

        FadeTransition in = new FadeTransition(Animations.OVERLAY, overlay);
        in.setFromValue(0);
        in.setToValue(1);
        in.play();
        return overlay;
    }

    /**
     * Fades a panel out and takes it away.
     *
     * @param parent  the screen it was over
     * @param overlay what {@link #show} gave back
     */
    public static void dismiss(StackPane parent, StackPane overlay) {
        // Closed as soon as it is told to: while it faded a second click still chose something, and
        // the screen underneath did not answer.
        overlay.setMouseTransparent(true);
        FadeTransition out = new FadeTransition(Animations.OVERLAY, overlay);
        out.setFromValue(overlay.getOpacity());
        out.setToValue(0);
        out.setOnFinished(_ -> parent.getChildren().remove(overlay));
        out.play();
    }
}
