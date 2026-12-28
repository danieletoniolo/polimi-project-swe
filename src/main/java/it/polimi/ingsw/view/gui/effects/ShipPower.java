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
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

import java.util.ArrayList;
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

    /** Room around the hull, in tiles, for flames and field. */
    private static final double MARGIN = 1.6;

    /** Where the nozzles of an engine end, as shares of its tile, and how wide and tall their mouths look. */
    private static final double[] SINGLE_NOZZLE = {0.50};
    private static final double[] DOUBLE_NOZZLE = {0.33, 0.67};
    private static final double MOUTH = 0.873;
    private static final double SINGLE_MOUTH = 0.25;
    private static final double DOUBLE_MOUTH = 0.225;
    private static final double LEAN = 0.5;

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

    private static final Color CHARGE = Color.web("#FF6BF0");
    private static final Color FIELD = Color.web("#86FF6E");

    /** One module that is on, or on its way out. */
    private static final class Running {
        final ComponentView part;
        final double seed;
        double x, y;
        double level;
        double wanted;
        /** Seconds left at full strength. */
        double left;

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
        }
        fit();
        if (hull.getScene() != null && !running.isEmpty()) {
            timer.start();
        }
    }

    /** Lets go of everything that is ready, at once. */
    public void release() {
        for (Running module : running.values()) {
            if (module.wanted > PILOT) {
                module.left = RELEASE;
            }
            module.wanted = 0;
        }
    }

    /**
     * The end of a barrel, in the scene.
     *
     * @param at     where it is
     * @param beyond a point a long way off in the direction it points
     */
    public record Muzzle(Point2D at, Point2D beyond) {
    }

    /** The barrels of the cannons that are ready. */
    public List<Muzzle> muzzles() {
        List<Muzzle> muzzles = new ArrayList<>();
        for (Running module : running.values()) {
            if (module.part instanceof CannonView && module.wanted > PILOT) {
                for (double at : barrels(module.part)) {
                    muzzles.add(new Muzzle(canvas.localToScene(barrel(module, at, TIP)), canvas.localToScene(barrel(module, at, TIP - 9))));
                }
            }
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
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (Running module : running.values()) {
            // Fire hides what is behind it; the rest is light, and adds to it.
            g.setGlobalBlendMode(module.part instanceof EngineView ? BlendMode.SRC_OVER : BlendMode.ADD);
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
        for (double at : twin ? DOUBLE_NOZZLE : SINGLE_NOZZLE) {
            double seed = module.seed + at * 9;
            Point2D mouth = onTile(module, at, MOUTH);
            double x = mouth.getX(), y = mouth.getY();
            double beat = flicker(seed);
            double sway = Math.sin(clock * 5.1 + seed) * 0.02 * cell;
            double width = (twin ? DOUBLE_MOUTH : SINGLE_MOUTH) * cell * (0.70 + 0.30 * push);
            double length = cell * (0.20 + 1.15 * push) * beat;
            double glow = cell * (0.34 + 0.42 * push);

            g.setGlobalAlpha(Math.min(1, push * 5));
            g.setFill(new RadialGradient(0, 0, x, y + length * 0.25, glow, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 150, 50, 0.46 * beat)), new Stop(1, Color.TRANSPARENT)));
            g.fillOval(x - glow, y + length * 0.25 - glow, glow * 2, glow * 2);

            // The mouth, lit from inside, is where the fire starts.
            double mouthWide = (twin ? DOUBLE_MOUTH : SINGLE_MOUTH) * cell, mouthTall = mouthWide * LEAN;
            g.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 250, 215)), new Stop(0.55, Color.rgb(255, 190, 70)), new Stop(1, Color.rgb(235, 90, 25, 0.9))));
            g.fillOval(x - mouthWide / 2, y - mouthTall / 2, mouthWide, mouthTall);

            tongue(g, x, y, width, length, sway, Color.rgb(255, 176, 40, 0.85), Color.rgb(255, 60, 20, 0));
            tongue(g, x, y, width * 0.66, length * 0.70, sway * 0.7, Color.rgb(255, 238, 150, 0.95), Color.rgb(255, 150, 30, 0));
            tongue(g, x, y, width * 0.36, length * 0.46, sway * 0.4, Color.rgb(255, 255, 255, 1), Color.rgb(170, 220, 255, 0));

            // Flat out, the jet breaks into the bright knots of a real one.
            double hard = Math.max(0, (push - 0.65) / 0.35);
            for (int knot = 1; knot <= 4 && hard > 0; knot++) {
                double size = width * (0.46 - knot * 0.07);
                g.setGlobalAlpha(hard * (1 - knot * 0.18) * beat);
                g.setFill(Color.rgb(210, 240, 255));
                g.fillOval(x - size / 2 + sway * knot / 4, y + length * 0.15 * knot - size * 0.35, size, size * 0.7);
            }
        }
        g.setGlobalAlpha(1);
    }

    private static void tongue(GraphicsContext g, double x, double y, double width, double length, double sway, Color hot, Color cold) {
        g.setFill(new LinearGradient(0, y, 0, y + length, false, CycleMethod.NO_CYCLE, new Stop(0, hot), new Stop(0.35, hot.deriveColor(0, 1, 1, 0.8)), new Stop(1, cold)));
        g.beginPath();
        g.moveTo(x - width / 2, y);
        g.bezierCurveTo(x - width * 0.72, y + length * 0.38, x - width * 0.18 + sway, y + length * 0.72, x + sway, y + length);
        g.bezierCurveTo(x + width * 0.18 + sway, y + length * 0.72, x + width * 0.72, y + length * 0.38, x + width / 2, y);
        g.closePath();
        g.fill();
    }

    // Cannons -----------------------------------------------------------------------------------

    private void charge(GraphicsContext g, Running module) {
        double power = module.level;
        for (double at : barrels(module.part)) {
            double seed = module.seed + at * 9;
            double beat = flicker(seed);
            Point2D tip = barrel(module, at, TIP);

            // A pulse climbs the coil and feeds the ball at the end of it.
            for (int i = 0; i < 3; i++) {
                double climb = (clock * 1.5 + i / 3.0) % 1;
                spot(g, barrel(module, at, TIP + 0.34 * (1 - climb)), cell * 0.075, CHARGE, power * climb);
            }
            // Specks drawn in from around, faster as it nears.
            for (int i = 0; i < 6; i++) {
                double near = (clock * 1.1 + i / 6.0) % 1;
                double angle = i * 2.4 + seed, away = (1 - near * near) * cell * 0.36;
                spot(g, tip.add(Math.cos(angle) * away, Math.sin(angle) * away), cell * 0.022, Color.WHITE, power * near);
            }
            spot(g, tip, cell * (0.13 + 0.17 * power) * beat, CHARGE, Math.min(1, 0.35 + power));
            spot(g, tip, cell * (0.06 + 0.08 * power) * beat, Color.WHITE, Math.min(1, 0.4 + power));

            // The moment it fires.
            double flash = module.left > 0 ? Math.max(0, 1 - (RELEASE - module.left) / 0.45) : 0;
            if (flash > 0) {
                spot(g, tip, cell * 0.62 * Math.sqrt(1 - flash + 0.2), CHARGE, flash);
                spot(g, tip, cell * 0.34 * Math.sqrt(1 - flash + 0.2), Color.WHITE, flash);
            }
        }
        g.setGlobalAlpha(1);
    }

    private static void spot(GraphicsContext g, Point2D at, double radius, Color colour, double alpha) {
        g.setGlobalAlpha(Math.clamp(alpha, 0, 1));
        g.setFill(new RadialGradient(0, 0, at.getX(), at.getY(), radius, false, CycleMethod.NO_CYCLE,
                new Stop(0, colour), new Stop(0.4, colour.deriveColor(0, 1, 1, 0.55)), new Stop(1, Color.TRANSPARENT)));
        g.fillOval(at.getX() - radius, at.getY() - radius, radius * 2, radius * 2);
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
        spot(g, core, cell * (0.42 + 0.30 * power) * beat, FIELD, 0.25 + 0.5 * power);

        double full = Math.max(0, (power - 0.3) / 0.7);
        double from = -135 + 90 * Math.floorMod(module.part.getClockWise(), 4) - 12;
        double span = 180 + 24;
        int steps = 72;
        for (int i = 0; i < steps; i++) {
            double along = (i + 0.5) / steps;
            // Weakest where it lets go of the ship at either end.
            double here = Math.min(1, Math.min(along, 1 - along) * 5);
            double ripple = 0.76 + 0.24 * Math.sin(along * 26 - clock * 9) * Math.sin(along * 9 + clock * 4);
            double start = from + span * i / steps, end = from + span * (i + 1) / steps;
            // Thin air near the hull, thicker and thicker out to a bright skin.
            band(g, FIELD, start, end, -0.46, -0.28, 0.10 * here * full);
            band(g, FIELD, start, end, -0.28, -0.14, 0.24 * here * full * ripple);
            band(g, FIELD, start, end, -0.14, -0.04, 0.46 * here * full * ripple);
            band(g, FIELD, start, end, -0.04, 0.05, here * (0.30 * power + 0.60 * full * ripple));
            band(g, Color.WHITE, start, end, -0.02, 0.03, 0.85 * here * full * ripple);
            band(g, FIELD, start, end, 0.05, 0.16, 0.26 * here * full * ripple);
            // Cells of the field, lighting up as the ripple runs over them.
            if (i % 4 == 0 && full > 0) {
                Point2D in = wall(start, -0.46), out = wall(start, 0);
                g.setStroke(FIELD);
                g.setLineWidth(cell * 0.02);
                g.setGlobalAlpha(0.4 * here * full * ripple);
                g.strokeLine(in.getX(), in.getY(), out.getX(), out.getY());
            }
            if (i % 3 == 0 && full > 0) {
                // Sparks that never quite follow the wall.
                double jump = Math.sin(clock * 31 + i * 5.3) * 0.07 - 0.1, next = Math.sin(clock * 31 + (i + 3) * 5.3) * 0.07 - 0.1;
                g.setStroke(Color.WHITE);
                g.setGlobalAlpha(0.7 * here * full * Math.abs(Math.sin(clock * 17 + i)));
                g.setLineWidth(cell * 0.018);
                Point2D c = wall(start, jump), d = wall(from + span * (i + 3) / steps, next);
                g.strokeLine(c.getX(), c.getY(), d.getX(), d.getY());
            }
        }
        g.setGlobalAlpha(1);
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

    /** The wall in that direction, in degrees clockwise from the right: a box around the hull with its corners well rounded. */
    private Point2D wall(double degrees, double further) {
        double angle = Math.toRadians(degrees), cos = Math.cos(angle), sin = Math.sin(angle);
        double halfWide = shape.getWidth() / 2 + 0.42 + further, halfHigh = shape.getHeight() / 2 + 0.42 + further;
        double round = 3.4;
        double reach = Math.pow(Math.pow(Math.abs(cos), round) + Math.pow(Math.abs(sin), round), -1 / round);
        return new Point2D((MARGIN + shape.getMinX() + shape.getWidth() / 2 + cos * reach * halfWide) * cell,
                (MARGIN + shape.getMinY() + shape.getHeight() / 2 + sin * reach * halfHigh) * cell);
    }
}
