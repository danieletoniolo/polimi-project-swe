package it.polimi.ingsw.view.gui.effects;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.Random;

/**
 * Stars drifting slowly past behind the menus, so the screen you wait on is not a still picture.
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

    private final double[] x = new double[STARS];
    private final double[] y = new double[STARS];
    private final double[] depth = new double[STARS];
    private final double[] phase = new double[STARS];
    private final double[] rate = new double[STARS];

    private Starfield(StackPane root) {
        setMouseTransparent(true);
        setManaged(false);
        widthProperty().bind(root.widthProperty());
        heightProperty().bind(root.heightProperty());

        // The same sky every time: a field that rearranged itself on each screen would flicker.
        Random random = new Random(2550);
        for (int i = 0; i < STARS; i++) {
            x[i] = random.nextDouble();
            y[i] = random.nextDouble();
            depth[i] = new double[]{0.25, 0.5, 1.0}[random.nextInt(10) < 6 ? 0 : random.nextInt(10) < 7 ? 1 : 2];
            phase[i] = random.nextDouble() * 2 * Math.PI;
            rate[i] = 0.6 + random.nextDouble() * 1.6;
        }

        long born = System.nanoTime();
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                drawAt((now - born) / 1e9);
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
     * Puts a field behind everything on that screen but its backdrop.
     *
     * @param root the screen's root, with its backdrop already at the bottom
     * @param above how many of the root's children are backdrop, to go on top of
     */
    public static Starfield behind(StackPane root, int above) {
        Starfield field = new Starfield(root);
        root.getChildren().add(Math.min(above, root.getChildren().size()), field);
        return field;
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
            double px = ((x[i] * w - seconds * DRIFT * depth[i] * scale) % w + w) % w;
            double py = y[i] * h;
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
            g.fillOval(px - size / 2, py - size / 2, size, size);
        }
        g.setGlobalAlpha(1);
    }
}
