package it.polimi.ingsw.view.gui.effects;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Arrays;

/**
 * Fire, smoke and light as they are on the cards: flat colours one inside the other, with ink round
 * the outside, and nothing that fades into anything else.
 * <p>
 * The colours and the shapes are the ones in {@code tools/art/cards/pen.metal}, so that what moves on
 * the screen could have been printed on the card next to it.
 *
 * @author Daniele Toniolo
 */
final class Ink {
    static final Color LINE = Color.web("#120C1C");

    /** From the rim to the heart. */
    static final Color[] FIRE = colours("#8E140A", "#E23A0C", "#FF8412", "#FFC62E", "#FFF6B8");
    static final Color[] SHOT = colours("#5A0F86", "#B321B8", "#FF4FB2", "#FFA9D8", "#FFF4FF");
    static final Color[] SHELL = colours("#7A0F4A", "#E01F4E", "#FF7A1E", "#FFD04A", "#FFFBE0");
    static final Color[] FLASH = colours("#FF9A1E", "#FFE262", "#FFFDF0");
    static final Color[] SPARK = colours("#FF7A14", "#FFE27A");
    static final Color[] HULL = colours("#7484AA", "#D2DCF2");
    static final Color[] RUST = colours("#9A5A36", "#E8A060");
    static final Color[] ROCK = colours("#7A4A38", "#F0BE8C");
    static final Color[] TARGET = colours("#E23A0C", "#FFC62E");

    private static final Color[] BLAST = colours("#A8220A", "#F2580E", "#FFA41E", "#FFE062", "#FFFBE0");
    private static final Color[] SMOKE = colours("#36202E", "#5A3444", "#8A5A5E");

    /** How much of a flame each of its colours takes up, across and along. */
    private static final double[] ACROSS = {1, 0.80, 0.60, 0.41, 0.23};
    private static final double[] ALONG = {1, 0.87, 0.71, 0.53, 0.34};

    /** A flame is one tongue with two shorter ones beside it: where each is, how wide and how long. */
    private static final double[][] TONGUES = {{-0.22, 0.56, 0.66}, {0.24, 0.52, 0.55}, {0, 1, 1}};
    private static final int JOINTS = 10;

    /** An explosion is a heart of large billows with a ring of smaller ones around it. */
    private static final int HEART = 4;
    private static final int RIM = 10;
    private static final int RAYS = 64;

    private Ink() {
    }

    private static Color[] colours(String... web) {
        return Arrays.stream(web).map(Color::web).toArray(Color[]::new);
    }

    /**
     * What a flame comes out of.
     *
     * @param width how wide it is
     * @param tall  how tall it looks next to that: one for something round, less for a mouth seen from the side
     * @param swell how much wider than that the fire gets once it is out
     */
    record Mouth(double width, double tall, double swell) {
    }

    /**
     * A flame, licking. It fills the mouth it comes out of, and is as wide as that where it leaves it.
     *
     * @param x       the middle of where it starts
     * @param y       the middle of where it starts
     * @param degrees which way it burns: down, and clockwise from there
     * @param mouth   what it comes out of
     * @param length  how far its longest tongue reaches
     * @param time    in seconds: the fire runs along the flame as it passes
     * @param seed    makes it different from the next one
     * @param line    how thick the ink is
     */
    static void flame(GraphicsContext g, double x, double y, double degrees, Mouth mouth, double length,
                      double time, double seed, Color[] colours, double line) {
        double width = mouth.width();
        if (width <= 0 || length <= 0) {
            return;
        }
        g.save();
        g.translate(x, y);
        g.rotate(degrees);
        pen(g, line * 2);
        g.strokeOval(-width / 2, -width * mouth.tall() / 2, width, width * mouth.tall());
        for (double[] tongue : TONGUES) {
            tongue(g, tongue, 0, mouth, length, time, seed);
            g.stroke();
        }
        // One colour at a time over all the tongues, so that they are one fire and not three.
        for (int band = 0; band < colours.length; band++) {
            double wide = width * ACROSS[band];
            g.setFill(colours[band]);
            g.fillOval(-wide / 2, -wide * mouth.tall() / 2, wide, wide * mouth.tall());
            for (double[] tongue : TONGUES) {
                tongue(g, tongue, band, mouth, length, time, seed);
                g.fill();
            }
        }
        g.restore();
    }

    private static void tongue(GraphicsContext g, double[] tongue, int band, Mouth mouth, double length, double time, double seed) {
        double own = seed + tongue[0] * 20, width = mouth.width();
        double lick = 1 + 0.16 * wave(time * 9 + own);
        double reach = length * tongue[2] * lick * ALONG[band];
        double half = width / 2 * tongue[1] * ACROSS[band];
        double[] middle = new double[JOINTS + 1], left = new double[JOINTS + 1], right = new double[JOINTS + 1], down = new double[JOINTS + 1];
        for (int i = 0; i <= JOINTS; i++) {
            double t = (double) i / JOINTS;
            double along = t * reach / width, loose = Math.min(1, t * reach / length * 2.2);
            // Out of the mouth it opens, and only then does it thin out to nothing.
            double open = Math.min(1, along / 0.8);
            double thick = half * Math.pow(1 - t, 0.62) * (1 + mouth.swell() * open * open * (3 - 2 * open));
            down[i] = t * reach;
            // Measured from the mouth and not from the tip, so that every colour bends at the same height.
            // In the mouth the tongues are one inside the other like the colours are, and part as they leave it.
            middle[i] = width * (tongue[0] * (ACROSS[band] + (1 - ACROSS[band]) * loose) + 0.15 * loose * wave(along * 1.9 - time * 11 + own));
            left[i] = middle[i] - thick * (1 + 0.30 * loose * wave(along * 4.2 - time * 17 + own + 3));
            right[i] = middle[i] + thick * (1 + 0.30 * loose * wave(along * 4.2 - time * 17 + own + 8));
        }
        g.beginPath();
        g.moveTo(left[0], 0);
        for (int i = 1; i < JOINTS; i++) {
            g.quadraticCurveTo(left[i], down[i], (left[i] + left[i + 1]) / 2, (down[i] + down[i + 1]) / 2);
        }
        g.lineTo(middle[JOINTS], down[JOINTS]);
        g.lineTo((right[JOINTS] + right[JOINTS - 1]) / 2, (down[JOINTS] + down[JOINTS - 1]) / 2);
        for (int i = JOINTS - 1; i > 0; i--) {
            g.quadraticCurveTo(right[i], down[i], (right[i] + right[i - 1]) / 2, (down[i] + down[i - 1]) / 2);
        }
        // Left open, so that there is no ink across the mouth it comes out of.
        g.lineTo(right[0], 0);
    }

    /** Between one below and one above nothing, and never twice the same way. */
    private static double wave(double at) {
        return 0.6 * Math.sin(at) + 0.4 * Math.sin(at * 2.3 + 1.7);
    }

    /**
     * Something blowing up. The fire goes out from the outside in, and the smoke is left.
     *
     * @param radius how far it gets
     * @param age    from nothing, when it starts, to one, when it is over
     */
    static void burst(GraphicsContext g, double x, double y, double radius, double age, double seed, double line) {
        double grown = 1 - Math.pow(1 - age, 4);
        double smoke = 1 - Math.pow(Math.max(0, (age - 0.35) / 0.65), 2);
        double fire = 1.05 - 1.9 * Math.pow(age, 1.6);
        billows(g, x, y, radius, grown, smoke, line, 0, seed, LINE);
        for (int i = 0; i < SMOKE.length; i++) {
            // The light comes from the upper left here too.
            double lit = radius * 0.05 * i;
            billows(g, x - lit, y - lit, radius, grown, smoke * (1 - 0.22 * i), 0, 0, seed, SMOKE[i]);
        }
        for (int i = 0; i < BLAST.length; i++) {
            billows(g, x, y, radius, grown, fire - 0.15 * i, 0, i, seed, BLAST[i]);
        }
    }

    private static void billows(GraphicsContext g, double x, double y, double radius, double grown, double share, double more, int band, double seed, Color colour) {
        if (share <= 0) {
            return;
        }
        g.setFill(colour);
        for (int i = 0; i < HEART + RIM; i++) {
            boolean rim = i >= HEART;
            double angle = 2 * Math.PI * (rim ? (double) (i - HEART) / RIM : (double) i / HEART) + seed + 0.22 * wave(i * 3.7 + seed);
            double away = radius * grown * ((rim ? 0.62 : 0.26) + 0.07 * wave(i * 7.3 + seed)) * (1 - 0.09 * band);
            double size = radius * grown * share * ((rim ? 0.27 : 0.42) + 0.07 * wave(i * 5.1 + seed)) + more;
            if (size > 0) {
                g.fillOval(x + Math.cos(angle) * away - size, y + Math.sin(angle) * away - size, size * 2, size * 2);
            }
        }
    }

    /** Light with rays: a shot leaving, or landing. */
    static void star(GraphicsContext g, double x, double y, double radius, double degrees, Color[] colours, double line) {
        g.setFill(LINE);
        rays(g, x, y, radius, degrees, line);
        for (int band = 0; band < colours.length; band++) {
            g.setFill(colours[band]);
            rays(g, x, y, radius * (1 - 0.25 * band), degrees, 0);
        }
    }

    private static void rays(GraphicsContext g, double x, double y, double radius, double degrees, double more) {
        double[] across = new double[RAYS], down = new double[RAYS];
        for (int i = 0; i < RAYS; i++) {
            double angle = 2 * Math.PI * i / RAYS;
            double reach = radius * (0.52 + 0.48 * Math.pow(Math.abs(Math.cos(angle * 2)), 7) + 0.26 * Math.pow(Math.abs(Math.sin(angle * 2)), 9)) + more;
            across[i] = x + reach * Math.cos(angle + Math.toRadians(degrees));
            down[i] = y + reach * Math.sin(angle + Math.toRadians(degrees));
        }
        g.fillPolygon(across, down, RAYS);
    }

    /** Something round, given from the rim to the heart. */
    static void ball(GraphicsContext g, double x, double y, double wide, double tall, Color[] colours, double line) {
        // Something about to vanish must not leave its outline behind.
        double ink = Math.min(line, tall / 3);
        g.setFill(LINE);
        g.fillOval(x - wide / 2 - ink, y - tall / 2 - ink, wide + 2 * ink, tall + 2 * ink);
        for (int band = 0; band < colours.length; band++) {
            double share = 1 - (double) band / colours.length;
            g.setFill(colours[band]);
            g.fillOval(x - wide / 2 * share, y - tall / 2 * share, wide * share, tall * share);
        }
    }

    /** A bright speck, drawn out the way it is going. */
    static void spark(GraphicsContext g, double x, double y, double degrees, double size, Color[] colours, double line) {
        g.save();
        g.translate(x, y);
        g.rotate(degrees);
        ball(g, 0, 0, size * 2.2, size, colours, line);
        g.restore();
    }

    /** A piece of plating, with its light side and its dark one. */
    static void shard(GraphicsContext g, double x, double y, double degrees, double size, double seed, Color[] colours, double line) {
        double[] across = new double[5], down = new double[5];
        for (int i = 0; i < 5; i++) {
            double angle = 2 * Math.PI * i / 5, reach = size * (0.62 + 0.26 * wave(i * 4.3 + seed));
            across[i] = reach * Math.cos(angle);
            down[i] = reach * 0.8 * Math.sin(angle);
        }
        g.save();
        g.translate(x, y);
        g.rotate(degrees);
        pen(g, line * 2);
        g.strokePolygon(across, down, 5);
        g.setFill(colours[0]);
        g.fillPolygon(across, down, 5);
        g.setFill(colours[1]);
        g.fillPolygon(new double[]{across[2], across[3], across[4], 0}, new double[]{down[2], down[3], down[4], 0}, 4);
        g.restore();
    }

    private static void pen(GraphicsContext g, double width) {
        g.setStroke(LINE);
        g.setLineWidth(width);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
    }
}
