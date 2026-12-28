package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.utils.Picture;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * An hourglass with the sand in it. It is drawn once for each amount of sand gone through, and in
 * between one picture fades into the next, so it never seems to stop.
 *
 * @author Daniele Toniolo
 */
public final class Hourglass extends StackPane {
    /** How many pictures there are of it, from full to run out: tiles.py draws as many. */
    static final int SANDS = 25;

    /** How many times a second the sand is looked at: it moves by less than a pixel each time. */
    private static final double RATE = 8;

    private final ImageView now = new ImageView();
    private final ImageView next = new ImageView();
    private final Picture nowPicture = new Picture(now, Picture.GLASS);
    private final Picture nextPicture = new Picture(next, Picture.GLASS);
    private final DoubleProperty gone = new SimpleDoubleProperty();
    private final RotateTransition over = new RotateTransition(Animations.TURN_OVER, this);
    private final Timeline running = new Timeline(RATE);

    /** @param height how tall it is */
    public Hourglass(double height) {
        for (ImageView view : new ImageView[]{now, next}) {
            view.setFitHeight(height);
            view.setPreserveRatio(true);
            view.setSmooth(true);
        }
        getChildren().addAll(now, next);
        setMouseTransparent(true);
        over.setInterpolator(Interpolator.EASE_BOTH);
        over.setFromAngle(0);
        over.setToAngle(180);
        gone.addListener((_, _, _) -> show());
        show();
    }

    /**
     * Lets the sand run from the beginning. If some of it has gone through already, it has been
     * turned over: so it turns over here too, and by then the sand is back on top.
     *
     * @param seconds how long the sand takes
     */
    public void run(double seconds) {
        boolean turned = gone.get() > 0;
        stop();
        running.getKeyFrames().setAll(
                new KeyFrame(Duration.ZERO, new KeyValue(gone, 0.0)),
                new KeyFrame(Duration.seconds(seconds), new KeyValue(gone, 1.0, Interpolator.LINEAR)));
        if (!turned) {
            running.playFromStart();
            return;
        }
        gone.set(1);
        over.setOnFinished(_ -> {
            setRotate(0);
            running.playFrom(Animations.TURN_OVER);
        });
        over.playFromStart();
    }

    /** All the sand is at the bottom. */
    public void runOut() {
        stop();
        gone.set(1);
    }

    private void stop() {
        running.stop();
        over.stop();
        setRotate(0);
    }

    private void show() {
        double at = gone.get() * (SANDS - 1);
        int picture = Math.min((int) at, SANDS - 1);
        nowPicture.show(path(picture));
        nextPicture.show(path(Math.min(picture + 1, SANDS - 1)));
        next.setOpacity(at - picture);
    }

    static String path(int picture) {
        return "/image/timer/" + picture + ".png";
    }
}
