package it.polimi.ingsw.view.gui.effects;

import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/**
 * Something small that comes up close when it is pointed at.
 * <p>
 * The route is worth a corner of the screen most of the time, and worth reading some of it.
 */
public final class Magnifier {
    private Magnifier() {
    }

    /**
     * Makes something grow under the pointer, away from its top right corner, which stays put.
     *
     * @param node   what to make grow
     * @param factor how many times larger it gets
     */
    public static void on(Region node, double factor) {
        Scale scale = new Scale(1, 1);
        scale.pivotXProperty().bind(node.widthProperty());
        node.getTransforms().add(scale);
        // A hand going past on its way to something else is not a question.
        Timeline closer = to(scale, factor);
        closer.setDelay(Animations.OVERLAY);
        Timeline back = to(scale, 1);
        node.setOnMouseEntered(_ -> {
            node.setViewOrder(-1);
            back.stop();
            closer.playFromStart();
        });
        node.setOnMouseExited(_ -> {
            closer.stop();
            back.playFromStart();
        });
        back.setOnFinished(_ -> node.setViewOrder(0));
    }

    private static Timeline to(Scale scale, double factor) {
        return new Timeline(new KeyFrame(Animations.OVERLAY,
                new KeyValue(scale.xProperty(), factor, Interpolator.EASE_BOTH),
                new KeyValue(scale.yProperty(), factor, Interpolator.EASE_BOTH)));
    }
}
