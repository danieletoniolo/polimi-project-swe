package it.polimi.ingsw.view.gui.utils;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.util.Duration;

/**
 * How long things take, in one place.
 * <p>
 * The interface had exactly one effect: a 300 ms fade for modal overlays, with the number
 * written out at each of its fifteen call sites. Screens appeared and vanished instantly, and
 * the countdown arc jumped a whole step once a second.
 *
 * @author Daniele Toniolo
 */
public final class Animations {
    /** Between one screen and the next. Short: it is a cut, not a scene change. */
    public static final Duration SCREEN = Duration.millis(170);

    /** For a panel opening over the screen. */
    public static final Duration OVERLAY = Duration.millis(300);

    /** One beat of the countdown's pulse, once time is running out. */
    public static final Duration PULSE = Duration.millis(500);

    private static boolean swapping;

    private Animations() {
    }

    /**
     * Fades one screen out and the next one in.
     * <p>
     * A swap asked for while one is already running happens at once instead, so two events
     * arriving together cannot leave the window half faded.
     *
     * @param scene the scene to swap the root of
     * @param next  the screen to show
     */
    public static void crossFade(Scene scene, Parent next) {
        if (swapping || scene.getRoot() == null) {
            scene.setRoot(next);
            next.setOpacity(1);
            return;
        }
        swapping = true;
        FadeTransition out = new FadeTransition(SCREEN, scene.getRoot());
        out.setFromValue(1);
        out.setToValue(0);
        out.setInterpolator(Interpolator.EASE_IN);
        out.setOnFinished(_ -> {
            scene.setRoot(next);
            next.setOpacity(0);
            FadeTransition in = new FadeTransition(SCREEN, next);
            in.setFromValue(0);
            in.setToValue(1);
            in.setInterpolator(Interpolator.EASE_OUT);
            in.setOnFinished(_ -> swapping = false);
            in.play();
        });
        out.play();
    }

    /**
     * Makes a node breathe, to say that time is nearly up.
     *
     * @param node the node to pulse
     * @return the transition, so the caller can stop it
     */
    public static ScaleTransition pulse(javafx.scene.Node node) {
        ScaleTransition pulse = new ScaleTransition(PULSE, node);
        pulse.setFromX(1);
        pulse.setFromY(1);
        pulse.setToX(1.08);
        pulse.setToY(1.08);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(ScaleTransition.INDEFINITE);
        pulse.setInterpolator(Interpolator.EASE_BOTH);
        return pulse;
    }
}
