package it.polimi.ingsw.view.gui.effects;

import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.EngineView;
import it.polimi.ingsw.view.miniModel.components.ShieldView;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.BlendMode;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a ship has switched on: fire from its engines, charge on its cannons, the field of its shields.
 * <p>
 * A ship at rest shows none of it. A module comes on when the card at hand asks for it, idles for as
 * long as the player is making up their mind, and when they do it is let go at full strength once
 * and dies down. Between one state and the next it swells or fades rather than jumping.
 * <p>
 * It is all drawn in front of the tiles, which are seen from their lower edge: the mouth of a nozzle
 * shows, and the fire comes out of it towards the player. The canvas has a size only while there is
 * something on it, because one as large as the ship costs as much memory empty as full.
 */
public final class ShipPower {
    /** How long a module runs at full strength once it is let go, in seconds. */
    public static final double RELEASE = 1.5;

    /** Under this a module is on but has nothing to run on: it only shows that it was picked. */
    public static final double PILOT = 0.18;

    /** A module that will do its part. */
    public static final double READY = 0.5;

    /** Between one barrel firing and the next, and how long the light at the end of each lasts, in seconds. */
    private static final double GAP = 0.07;
    private static final double FLASH = 0.45;

    /** Room around the hull, in tiles, for flames and field. */
    private static final double MARGIN = 1.6;

    /**
     * Where the hole at the end of a nozzle is, as shares of its tile, and how wide and tall it looks.
     * The fire stays within it: any wider, and it is something hanging in front of the engine.
     */
    private static final double[] SINGLE_NOZZLE = {0.50};
    private static final double[] DOUBLE_NOZZLE = {0.33, 0.67};
    private static final double MOUTH = 0.864;
    private static final double SINGLE_MOUTH = 0.246;
    private static final double DOUBLE_MOUTH = 0.218;
    private static final double LEAN = 0.46;

    /** Where the barrels of a cannon end. */
    private static final double[] SINGLE_BARREL = {0.50};
    private static final double[] DOUBLE_BARREL = {0.395, 0.605};
    private static final double TIP = 0.1175;

    /**
     * How much higher than on the plan of the tile the tip of a barrel and the heart of a shield look,
     * because they stand above it. The tile turns under the eye, so this is up whichever way it faces.
     */
    private static final double BARREL_HEIGHT = 0.0375;
    private static final double HEART_HEIGHT = 0.055;

    private static final Color FIELD = Color.web("#86FF6E");

    /**
     * How far from the hull the wall of a shield stands, in tiles: past the numbers of the rows and the
     * columns, which say where a hit lands, and short of the panels on either side of the ship.
     */
    private static final double WALL = 0.23;

    /** How square the wall is. Any rounder this close to the hull, and it would cut across the corners. */
    private static final double SQUARE = 11;
    private static final Color[] SPECK = {Ink.SHOT[2], Ink.SHOT[4]};

    /** One module that is on, or on its way out. */
    private static final class Running {
        final ComponentView part;
        final double seed;
        double x, y;
        double level;
        double wanted;
        /** Seconds left at full strength. */
        double left;
        /** Let go, and not switched on again since. */
        boolean released;
        /** How long after being let go the first of its barrels fires. */
        double first;

        Running(ComponentView part) {
            this.part = part;
            this.seed = part.getID() * 1.7;
        }
    }

    private final Map<ComponentView, Running> running = new IdentityHashMap<>();
    private final Canvas canvas = new Canvas(0, 0);
    private final Group hull;
    private final AnimationTimer timer;

    private double left;
    private double top;
    private double cell;
    private double wide;
    private double high;
    private Rectangle2D shape = Rectangle2D.EMPTY;
    private double clock;

    /**
     * @param hull what the ship is drawn in
     * @param grid its tiles, which are in the hull already
     */
    public ShipPower(Group hull, Node grid) {
        this.hull = hull;
        canvas.setMouseTransparent(true);
        canvas.setManaged(false);
        hull.getChildren().add(hull.getChildren().indexOf(grid) + 1, canvas);
        timer = new AnimationTimer() {
            private long last;

            @Override
            public void start() {
                last = 0;
                super.start();
            }

            @Override
            public void handle(long now) {
                double seconds = last == 0 ? 0 : Math.min((now - last) / 1e9, 0.05);
                last = now;
                advance(seconds);
            }
        };
        hull.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                timer.stop();
            } else if (!running.isEmpty()) {
                timer.start();
            }
        });
    }

    /**
     * Follows the ship as the window resizes.
     *
     * @param left where the tiles start across
     * @param top  where they start down
     * @param cell how wide a tile is
     * @param cols how many there are across
     * @param rows how many there are down
     */
    public void place(double left, double top, double cell, int cols, int rows) {
        this.left = left;
        this.top = top;
        this.cell = cell;
        this.wide = (cols + 2 * MARGIN) * cell;
        this.high = (rows + 2 * MARGIN) * cell;
        fit();
    }

    private void fit() {
        canvas.setWidth(running.isEmpty() ? 0 : wide);
        canvas.setHeight(running.isEmpty() ? 0 : high);
        canvas.relocate(left - MARGIN * cell, top - MARGIN * cell);
    }

    /**
     * Says what should be on. Whatever was and is not named fades out, except what has just been let
     * go: that finishes first.
     *
     * @param wanted how strongly, from nothing to one, for each module
     * @param places the column and row each is drawn at
     * @param shape  the columns and rows the ship takes up, for the field to go around
     */
    public void want(Map<ComponentView, Double> wanted, Map<ComponentView, Point2D> places, Rectangle2D shape) {
        this.shape = shape;
        for (Map.Entry<ComponentView, Double> entry : wanted.entrySet()) {
            Point2D at = places.get(entry.getKey());
            if (at != null) {
                Running module = running.computeIfAbsent(entry.getKey(), Running::new);
                module.x = at.getX();
                module.y = at.getY();
            }
        }
        // A module that has been blown off the ship does not fade: it is not there any more.
        running.keySet().retainAll(places.keySet());
        for (Running module : running.values()) {
            module.wanted = wanted.getOrDefault(module.part, 0.0);
            module.released &= module.wanted == 0;
        }
        fit();
        if (hull.getScene() != null && !running.isEmpty()) {
            timer.start();
        }
    }

    /**
     * The end of a barrel, in the scene.
     *
     * @param at     where it is
     * @param beyond a point a long way off in the direction it points
     * @param after  how long after being let go it fires, in seconds
     */
    public record Muzzle(Point2D at, Point2D beyond, double after) {
    }

    /**
     * Lets go of everything that is ready.
     *
     * @return the barrels that fire, one after the other from left to right
     */
    public List<Muzzle> release() {
        List<Muzzle> muzzles = new ArrayList<>();
        for (Running module : running.values().stream().sorted(Comparator.comparingDouble(module -> module.x)).toList()) {
            if (module.wanted > PILOT) {
                module.left = RELEASE;
                module.released = true;
                module.first = muzzles.size() * GAP;
                if (module.part instanceof CannonView) {
                    for (double at : barrels(module.part)) {
                        muzzles.add(new Muzzle(canvas.localToScene(barrel(module, at, TIP)),
                                canvas.localToScene(barrel(module, at, TIP - 9)), muzzles.size() * GAP));
                    }
                }
            }
            module.wanted = 0;
        }
        return muzzles;
    }

    /**
     * Moves everything on by that much time and draws it. The timer calls this every frame; the
     * preview calls it by hand, to photograph a moment.
     */
    public void advance(double seconds) {
        clock += seconds;
        running.values().removeIf(module -> {
            module.left = Math.max(0, module.left - seconds);
            double goal = module.left > 0 ? 1 : module.wanted;
            double haste = module.left > 0 ? 16 : 5;
            module.level += (goal - module.level) * (1 - Math.exp(-haste * seconds));
            return goal == 0 && module.level < 0.02;
        });
        draw();
        if (running.isEmpty()) {
            timer.stop();
            fit();
        }
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        // Wiping is drawing too: added to what is there, as the field is, it would wipe nothing.
        g.setGlobalBlendMode(BlendMode.SRC_OVER);
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (Running module : running.values()) {
            // Fire and shots hide what is behind them; a field is light, and adds to it.
            g.setGlobalBlendMode(module.part instanceof ShieldView ? BlendMode.ADD : BlendMode.SRC_OVER);
            switch (module.part) {
                case EngineView _ -> flames(g, module);
                case CannonView _ -> charge(g, module);
                case ShieldView _ -> field(g, module);
                default -> {
                }
            }
        }
    }

    /** A point of a tile, given on the tile as printed, on the canvas after the tile was turned. */
    private Point2D onTile(Running module, double across, double down) {
        for (int turn = 0; turn < Math.floorMod(module.part.getClockWise(), 4); turn++) {
            double was = across;
            across = 1 - down;
            down = was;
        }
        return new Point2D((MARGIN + module.x + across) * cell, (MARGIN + module.y + down) * cell);
    }

    /** A point along a barrel, which stands above the tile. */
    private Point2D barrel(Running module, double across, double down) {
        return onTile(module, across, down).subtract(0, BARREL_HEIGHT * cell);
    }

    private static double[] barrels(ComponentView cannon) {
        return cannon.getType() == ComponentTypeView.DOUBLE_CANNON ? DOUBLE_BARREL : SINGLE_BARREL;
    }

    /** Three slow waves that never line up again: a flicker without a rhythm. */
    private double flicker(double seed) {
        return 0.82 + 0.10 * Math.sin(clock * 23 + seed) + 0.06 * Math.sin(clock * 41 + seed * 1.7) + 0.05 * Math.sin(clock * 7.3 + seed * 0.6);
    }

    // Engines -----------------------------------------------------------------------------------

    private void flames(GraphicsContext g, Running module) {
        boolean twin = module.part.getType() == ComponentTypeView.DOUBLE_ENGINE;
        double push = module.level;
        double mouthWide = (twin ? DOUBLE_MOUTH : SINGLE_MOUTH) * cell;
        for (double at : twin ? DOUBLE_NOZZLE : SINGLE_NOZZLE) {
            double seed = module.seed + at * 9;
            Point2D mouth = onTile(module, at, MOUTH);
            double x = mouth.getX(), y = mouth.getY();
            double length = cell * (0.16 + 1.20 * push) * (0.92 + 0.10 * flicker(seed));

            // It swells and shrinks, but it is never half there: ink does not fade.
            double lit = Math.min(1, push * 8), width = mouthWide * 0.88 * lit;
            Ink.flame(g, x, y, 0, new Ink.Mouth(width, LEAN, 0.12 + 0.40 * push), length * lit, clock, seed, Ink.FIRE, line());

            // Flat out, it throws sparks.
            double hard = Math.max(0, (push - 0.65) / 0.35);
            for (int i = 0; i < 5 && hard > 0; i++) {
                double gone = (clock * 1.7 + i / 5.0 + seed) % 1;
                double aside = Math.sin(i * 2.4 + seed) * width * (0.35 + 0.55 * gone);
                Ink.spark(g, x + aside, y + length * (0.45 + 0.85 * gone), 90, cell * 0.05 * hard * (1 - gone), Ink.SPARK, line() * 0.7);
            }
        }
    }

    /** How thick the ink is, on a ship of this size. */
    private double line() {
        return Math.max(0.8, cell * 0.014);
    }

    // Cannons -----------------------------------------------------------------------------------

    private void charge(GraphicsContext g, Running module) {
        double power = module.level;
        double next = module.first;
        for (double at : barrels(module.part)) {
            double seed = module.seed + at * 9;
            double beat = flicker(seed);
            Point2D tip = barrel(module, at, TIP);

            // What it was charged with leaves with the shot, and only the light of it is left.
            double fired = module.released ? RELEASE - module.left - next : -1;
            next += GAP;
            if (fired >= 0) {
                if (fired < FLASH) {
                    Ink.star(g, tip.getX(), tip.getY(), cell * 0.38 * Math.sqrt(1 - fired / FLASH), 45 + seed * 20, Ink.FLASH, line());
                }
                continue;
            }

            // A pulse climbs the coil and feeds the ball at the end of it.
            for (int i = 0; i < 3; i++) {
                double climb = (clock * 1.5 + i / 3.0) % 1;
                Point2D on = barrel(module, at, TIP + 0.34 * (1 - climb));
                double size = cell * 0.10 * Math.min(1, power * 2) * climb;
                Ink.ball(g, on.getX(), on.getY(), size, size, Ink.SHOT, line() * 0.7);
            }
            // Specks drawn in from around, faster as it nears.
            for (int i = 0; i < 6; i++) {
                double near = (clock * 1.1 + i / 6.0) % 1;
                double angle = i * 2.4 + seed, away = (1 - near * near) * cell * 0.36;
                Ink.spark(g, tip.getX() + Math.cos(angle) * away, tip.getY() + Math.sin(angle) * away, Math.toDegrees(angle),
                        cell * 0.045 * Math.min(1, power * 2) * near, SPECK, line() * 0.6);
            }
            double ball = cell * (0.13 + 0.17 * power) * Math.min(1, power * 8) * beat;
            Ink.ball(g, tip.getX(), tip.getY(), ball, ball, Ink.SHOT, line());
        }
    }

    // Shields -----------------------------------------------------------------------------------

    /**
     * The field a shield throws over two sides of the ship: the module itself, and a wall that hugs
     * the hull. Printed, a shield covers what is above it and to its right.
     */
    private void field(GraphicsContext g, Running module) {
        double power = module.level;
        double beat = flicker(module.seed);
        Point2D core = onTile(module, 0.5, 0.5).subtract(0, HEART_HEIGHT * cell);
        glow(g, core, cell * (0.30 + 0.16 * power) * beat, 0.10 + 0.16 * power);

        double full = Math.max(0, (power - 0.3) / 0.7);
        double from = -135 + 90 * Math.floorMod(module.part.getClockWise(), 4) - 12;
        double span = 180 + 24;
        int steps = 120;
        for (int i = 0; i < steps; i++) {
            double along = (i + 0.5) / steps;
            // Weakest where it lets go of the ship at either end.
            double here = Math.min(1, Math.min(along, 1 - along) * 5);
            double ripple = 0.76 + 0.24 * Math.sin(along * 26 - clock * 9) * Math.sin(along * 9 + clock * 4);
            double start = from + span * i / steps, end = from + span * (i + 1) / steps;
            // Thin air near the hull, thicker and thicker out to a bright skin.
            band(g, FIELD, start, end, -0.30, -0.19, 0.10 * here * full);
            band(g, FIELD, start, end, -0.19, -0.10, 0.24 * here * full * ripple);
            band(g, FIELD, start, end, -0.10, -0.03, 0.46 * here * full * ripple);
            band(g, FIELD, start, end, -0.03, 0.03, here * (0.30 * power + 0.60 * full * ripple));
            band(g, Color.WHITE, start, end, -0.013, 0.018, 0.85 * here * full * ripple);
            band(g, FIELD, start, end, 0.03, 0.09, 0.26 * here * full * ripple);
            // Cells of the field, lighting up as the ripple runs over them.
            if (i % 6 == 0 && full > 0) {
                Point2D in = wall(start, -0.30), out = wall(start, 0);
                g.setStroke(FIELD);
                g.setLineWidth(cell * 0.02);
                g.setGlobalAlpha(0.4 * here * full * ripple);
                g.strokeLine(in.getX(), in.getY(), out.getX(), out.getY());
            }
            if (i % 5 == 0 && i + 5 <= steps && full > 0) {
                // Sparks that never quite follow the wall.
                double jump = Math.sin(clock * 31 + i * 5.3) * 0.05 - 0.07, next = Math.sin(clock * 31 + (i + 5) * 5.3) * 0.05 - 0.07;
                g.setStroke(Color.WHITE);
                g.setGlobalAlpha(0.7 * here * full * Math.abs(Math.sin(clock * 17 + i)));
                g.setLineWidth(cell * 0.018);
                Point2D c = wall(start, jump), d = wall(from + span * (i + 5) / steps, next);
                g.strokeLine(c.getX(), c.getY(), d.getX(), d.getY());
            }
        }
        g.setGlobalAlpha(1);
    }

    /** The heart of a shield, lit: rings of light one inside the other, each as strong as the last. */
    private static void glow(GraphicsContext g, Point2D at, double radius, double alpha) {
        g.setGlobalAlpha(alpha);
        g.setFill(FIELD);
        for (double share : new double[]{1, 0.72, 0.42}) {
            g.fillOval(at.getX() - radius * share, at.getY() - radius * share, radius * share * 2, radius * share * 2);
        }
    }

    /** A stretch of the wall, from one distance to another. The stretches meet without overlapping. */
    private void band(GraphicsContext g, Color colour, double start, double end, double near, double far, double alpha) {
        if (alpha <= 0.004) {
            return;
        }
        Point2D a = wall(start, near), b = wall(start, far), c = wall(end, far), d = wall(end, near);
        g.setGlobalAlpha(Math.min(alpha, 1));
        g.setFill(colour);
        g.fillPolygon(new double[]{a.getX(), b.getX(), c.getX(), d.getX()}, new double[]{a.getY(), b.getY(), c.getY(), d.getY()}, 4);
    }

    /** The wall in that direction, in degrees clockwise from the right: a box around the hull with its corners rounded off. */
    private Point2D wall(double degrees, double further) {
        double angle = Math.toRadians(degrees), cos = Math.cos(angle), sin = Math.sin(angle);
        double halfWide = shape.getWidth() / 2 + WALL + further, halfHigh = shape.getHeight() / 2 + WALL + further;
        double reach = Math.pow(Math.pow(Math.abs(cos), SQUARE) + Math.pow(Math.abs(sin), SQUARE), -1 / SQUARE);
        return new Point2D((MARGIN + shape.getMinX() + shape.getWidth() / 2 + cos * reach * halfWide) * cell,
                (MARGIN + shape.getMinY() + shape.getHeight() / 2 + sin * reach * halfHigh) * cell);
    }
}
