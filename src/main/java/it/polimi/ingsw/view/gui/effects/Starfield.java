package it.polimi.ingsw.view.gui.effects;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.Random;

/**
 * Stars drifting past, so no screen is a still picture: idly in the yard, streaming down the
 * window in flight, since the ship is drawn with its engines at the bottom and is going up.
 * <p>
 * Three depths: the far ones small, dim and slow, the near ones bigger and quicker, each with its
 * own slow twinkle. Every star's place is a function of time, not of the frame before it, so the
 * field can be drawn at any moment on its own — which is how the preview photographs it — and a
 * stalled frame never makes it jump.
 * <p>
 * It only runs while its screen is in the window.
 *
 * @author Daniele Toniolo
 */
public final class Starfield extends Canvas {
    private static final int STARS = 170;

    /** Pixels per second for the nearest stars, at the size the screens are drawn for. */
    private static final double DRIFT = 18;

    /** How far the nearest stars go when the pointer crosses the whole window. */
    private static final double LEAN = 90;

    /** How long a rush lasts, in seconds. */
    private static final double RUSH = 1.7;

    /** Which way the ship under the player is going. */
    public enum Heading {
        ADRIFT,
        UP
    }

    private static Starfield shared;

    /** Seconds left of going faster than usual. */
    private double rushing;

    private Heading heading = Heading.ADRIFT;
    private double leanX;
    private double leanY;

    private final double[] x = new double[STARS];
    private final double[] y = new double[STARS];
    private final double[] depth = new double[STARS];
    private final double[] phase = new double[STARS];
    private final double[] rate = new double[STARS];

    private Starfield() {
        setMouseTransparent(true);
        setManaged(false);
        // The same sky every time: a field that rearranged itself on each screen would flicker.
        Random random = new Random(2550);
        for (int i = 0; i < STARS; i++) {
            x[i] = random.nextDouble();
            y[i] = random.nextDouble();
            depth[i] = new double[]{0.25, 0.5, 1.0}[random.nextInt(10) < 6 ? 0 : random.nextInt(10) < 7 ? 1 : 2];
            phase[i] = random.nextDouble() * 2 * Math.PI;
            rate[i] = 0.6 + random.nextDouble() * 1.6;
        }

        AnimationTimer timer = new AnimationTimer() {
            private long last = System.nanoTime();
            private double seconds;

            @Override
            public void handle(long now) {
                double passed = (now - last) / 1e9;
                last = now;
                rushing = Math.max(0, rushing - passed);
                // Time itself goes faster, and the stars with it.
                seconds += passed * (1 + 9 * hurry());
                drawAt(seconds);
            }
        };
        sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                timer.stop();
            } else {
                timer.start();
            }
        });
    }

    /**
     * Puts the stars behind a screen, taking them from the one that had them.
     * <p>
     * There is one field for the whole game. A canvas as large as the window costs some twenty
     * megabytes of the graphics card, which are given back only when the garbage collector gets to
     * it: with one for each screen, two games in a row were enough to run out. It also means that
     * the sky does not start again whenever the screen changes.
     *
     * @param root    the screen
     * @param above   how many layers go below the stars
     * @param heading which way the screen is going
     * @return the stars
     */
    public static Starfield behind(StackPane root, int above, Heading heading) {
        if (shared == null) {
            shared = new Starfield();
        }
        if (shared.getParent() instanceof StackPane before) {
            before.getChildren().remove(shared);
        }
        shared.heading = heading;
        shared.widthProperty().bind(root.widthProperty());
        shared.heightProperty().bind(root.heightProperty());
        root.getChildren().add(Math.min(above, root.getChildren().size()), shared);
        return shared;
    }

    /**
     * Shifts the whole field sideways, the near stars further than the far ones.
     *
     * @param x how far right, from -0.5 to 0.5
     * @param y how far down, from -0.5 to 0.5
     */
    public void lean(double x, double y) {
        leanX = x;
        leanY = y;
    }

    /** Sends the stars past faster for a moment, as when a ship opens up its engines. */
    public static void rush() {
        if (shared != null) {
            shared.rushing = RUSH;
        }
    }

    /** How much faster than usual, from nothing to one: it builds up and dies down. */
    private double hurry() {
        return Math.sin(Math.PI * rushing / RUSH);
    }

    /** The sky as it is that many seconds after it was made. */
    public void drawAt(double seconds) {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth(), h = getHeight();
        g.clearRect(0, 0, w, h);
        if (w <= 0 || h <= 0) {
            return;
        }
        // The screens are drawn for 1600 wide: the same drift looks the same at any size.
        double scale = w / 1600;
        for (int i = 0; i < STARS; i++) {
            double gone = seconds * DRIFT * depth[i] * scale;
            double px = wrap(x[i] * w + leanX * LEAN * depth[i] * scale - (heading == Heading.ADRIFT ? gone : 0), w);
            double py = wrap(y[i] * h + leanY * LEAN * depth[i] * scale + (heading == Heading.UP ? gone * 7 : 0), h);
            double twinkle = 0.65 + 0.35 * Math.sin(seconds * rate[i] + phase[i]);
            double size = (1.3 + 2.0 * depth[i]) * Math.max(0.6, scale);
            Color colour = depth[i] < 0.5 ? Color.web("#A9BDFF") : Color.web("#FFF6E0");
            if (depth[i] == 1.0) {
                // The near ones get a halo, which is what tells the eye they are nearer.
                g.setGlobalAlpha(0.18 * twinkle);
                g.setFill(colour);
                g.fillOval(px - size * 1.6, py - size * 1.6, size * 3.2, size * 3.2);
            }
            g.setGlobalAlpha((0.45 + 0.5 * depth[i]) * twinkle);
            g.setFill(colour);
            // At speed a star is a streak, and the longer the nearer.
            double streak = heading == Heading.UP ? (26 * depth[i] * depth[i] + 150 * depth[i] * hurry()) * scale : 0;
            g.fillRoundRect(px - size / 2, py - size / 2 - streak, size, size + streak, size, size);
        }
        g.setGlobalAlpha(1);
    }

    private static double wrap(double at, double size) {
        return (at % size + size) % size;
    }
}
