package it.polimi.ingsw.view.gui.utils;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.transform.Translate;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.util.Duration;
import javafx.scene.Group;
import javafx.scene.layout.Pane;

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

    /** A marker travelling from one step of the route to another. */
    public static final Duration TRAVEL = Duration.millis(320);

    /** Half a card's turn: the face is swapped at the moment it is edge on. */
    public static final Duration FLIP = Duration.millis(130);

    /** A tile coming to rest on the hull. */
    public static final Duration SETTLE = Duration.millis(140);

    /** How long the ship rocks when it is struck. */
    public static final Duration SHAKE = Duration.millis(60);

    /** How long the eye takes to move away from something, or back. */
    private static final Duration LOOK = Duration.millis(420);

    /** How long the hourglass takes to be turned upside down. */
    public static final Duration TURN_OVER = Duration.millis(520);

    /** The whole of a leap ahead, from the push to being back in the middle of the screen. */
    public static final Duration SURGE = Duration.millis(1700);

    /** How long a glow lingers when it is someone's turn. */
    public static final Duration HIGHLIGHT = Duration.millis(450);

    /** On a node while it is lit up. */
    private static final Object HIGHLIGHTED = new Object();

    /** Half of a slow breath: how long a ship takes from the top of its drift to the bottom. */
    public static final Duration DRIFT = Duration.millis(2600);

    /** How long something takes to come into its place. */
    public static final Duration RISE = Duration.millis(520);

    /** How long the next one waits behind it. */
    public static final Duration STAGGER = Duration.millis(70);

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
            enter(next);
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

    /**
     * Turns a card over, swapping its face halfway through.
     * <p>
     * Squeezing the width to nothing and back reads as a turn without needing a camera in the
     * scene, which a real rotation about the vertical axis would.
     *
     * @param node the card
     * @param swap what to show, run at the moment the card is edge on
     */
    public static void flip(Node node, Runnable swap) {
        Timeline away = new Timeline(new KeyFrame(FLIP,
                new KeyValue(node.scaleXProperty(), 0, Interpolator.EASE_IN)));
        away.setOnFinished(_ -> swap.run());
        Timeline back = new Timeline(new KeyFrame(FLIP,
                new KeyValue(node.scaleXProperty(), 1, Interpolator.EASE_OUT)));
        new SequentialTransition(away, back).play();
    }

    /**
     * Drops a tile the last little way onto the hull, so it arrives rather than appears.
     *
     * @param node the tile
     */
    public static void settle(Node node) {
        node.setScaleX(1.18);
        node.setScaleY(1.18);
        node.setOpacity(0.4);
        new Timeline(new KeyFrame(SETTLE,
                new KeyValue(node.scaleXProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(node.scaleYProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(node.opacityProperty(), 1, Interpolator.EASE_OUT))).play();
    }

    /**
     * A ship whose engines have just been opened up: it settles back, leaps ahead, and is caught up with.
     *
     * @param node the ship
     */
    public static void surge(Node node) {
        double rest = node.getTranslateY();
        new Timeline(
                new KeyFrame(SURGE.multiply(0.15), new KeyValue(node.translateYProperty(), rest + 7, Interpolator.EASE_BOTH)),
                new KeyFrame(SURGE.multiply(0.45), new KeyValue(node.translateYProperty(), rest - 34, Interpolator.EASE_OUT)),
                new KeyFrame(SURGE, new KeyValue(node.translateYProperty(), rest, Interpolator.EASE_BOTH))).play();
    }

    /**
     * Moves the eye away from a node, or back to it.
     *
     * @param node  what is looked at
     * @param share how large it is to look, one being as large as it was laid out
     * @return the move, already going: two of them at once would pull the node both ways
     */
    public static Animation look(Node node, double share) {
        Timeline move = new Timeline(new KeyFrame(LOOK,
                new KeyValue(node.scaleXProperty(), share, Interpolator.EASE_BOTH),
                new KeyValue(node.scaleYProperty(), share, Interpolator.EASE_BOTH)));
        move.play();
        return move;
    }

    /**
     * Rocks a node, to say that something hit it.
     *
     * @param node the thing that was struck
     */
    public static void shake(Node node) {
        double rest = node.getTranslateX();
        Timeline knock = new Timeline(
                new KeyFrame(SHAKE, new KeyValue(node.translateXProperty(), rest - 9, Interpolator.EASE_OUT)),
                new KeyFrame(SHAKE.multiply(2), new KeyValue(node.translateXProperty(), rest + 7)),
                new KeyFrame(SHAKE.multiply(3), new KeyValue(node.translateXProperty(), rest - 4)),
                new KeyFrame(SHAKE.multiply(4), new KeyValue(node.translateXProperty(), rest, Interpolator.EASE_IN)));
        knock.play();
    }

    /**
     * Glows a node once, to say it is this player's turn.
     * <p>
     * A message said so and nothing on the board did, so whoever was looking at their ship
     * rather than at the corner of the window missed it.
     *
     * @param node what to light up
     */
    public static void highlight(Node node) {
        // One at a time: a second one took the first for what the node looked like at rest, and put
        // it back when it was done. A ship was left yellow for the rest of the flight.
        if (node.getProperties().putIfAbsent(HIGHLIGHTED, true) != null) {
            return;
        }
        DropShadow glow = new DropShadow(0, Color.web("#FECD0A"));
        glow.setSpread(0.4);
        javafx.scene.effect.Effect had = node.getEffect();
        node.setEffect(glow);
        Timeline flare = new Timeline(
                new KeyFrame(HIGHLIGHT, new KeyValue(glow.radiusProperty(), 38, Interpolator.EASE_OUT)),
                new KeyFrame(HIGHLIGHT.multiply(3), new KeyValue(glow.radiusProperty(), 0, Interpolator.EASE_IN)));
        flare.setOnFinished(_ -> {
            node.getProperties().remove(HIGHLIGHTED);
            node.setEffect(had);
        });
        flare.play();
    }

    /**
     * Brings something up from below into its place, after the ones that go before it.
     *
     * @param node  what comes in
     * @param order how many come in first
     */
    public static void rise(Node node, int order) {
        node.setTranslateY(46);
        node.setOpacity(0);
        Interpolator landing = Interpolator.SPLINE(0.16, 1, 0.3, 1);
        Timeline rise = new Timeline(new KeyFrame(RISE,
                new KeyValue(node.translateYProperty(), 0, landing),
                new KeyValue(node.opacityProperty(), 1, landing)));
        rise.setDelay(STAGGER.multiply(order));
        rise.play();
    }

    /**
     * Brings a whole screen in, a piece at a time.
     *
     * @param screen the screen, whose pieces are laid out on one pane
     */
    public static void enter(Parent screen) {
        if (screen.lookup("#resizeGroup") instanceof Group group && !group.getChildren().isEmpty()
                && group.getChildren().getFirst() instanceof Pane pieces) {
            int order = 0;
            for (Node piece : pieces.getChildren()) {
                rise(piece, order++);
            }
        }
    }

    /**
     * Something with nothing under it: it never stops moving, and never goes anywhere.
     *
     * @param node what floats
     */
    public static void drift(Node node) {
        Translate sway = new Translate();
        node.getTransforms().add(sway);
        Timeline drift = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(sway.yProperty(), -3, Interpolator.EASE_BOTH)),
                new KeyFrame(DRIFT, new KeyValue(sway.yProperty(), 3, Interpolator.EASE_BOTH)));
        drift.setAutoReverse(true);
        drift.setCycleCount(Timeline.INDEFINITE);
        // A timeline with no end keeps the screen it moves alive, unless it is stopped with it.
        node.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                drift.stop();
            } else {
                drift.play();
            }
        });
    }
}
