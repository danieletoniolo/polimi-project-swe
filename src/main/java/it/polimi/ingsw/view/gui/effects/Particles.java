package it.polimi.ingsw.view.gui.effects;

import java.util.Optional;
import javafx.animation.AnimationTimer;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Sparks, debris and trails, drawn over a screen and gone in a second.
 * <p>
 * One transparent canvas on top of the screen, which the mouse goes straight through. It draws
 * only while something is alive on it: with nothing to draw, its timer stops and it costs nothing.
 * Everything is placed in the screen's own coordinates, so a burst lands on the tile it belongs
 * to whatever the window's size.
 *
 * @author Daniele Toniolo
 */
public final class Particles extends Canvas {
    private static final double GRAVITY = 520;

    /** How long a shot takes to get there, and how long the light of it stays, in seconds. */
    public static final double FLIGHT = 0.42;
    private static final double LANDING = 0.22;

    private final List<Particle> alive = new ArrayList<>();
    private final Random random = new Random();
    private final StackPane root;
    private final AnimationTimer timer;
    private boolean running;

    private enum Kind { BLAST, SHARD, SPARK, SHOT, FLASH, GLINT }

    private static final class Particle {
        Kind kind;
        double x, y, vx, vy, spin, angle, size, life, age, drag;
        /** How large what it came off is drawn, and so how thick the ink is. */
        double scale = 1;
        double seed;
        boolean falls;
        Color[] colours;
    }

    private Particles(StackPane root) {
        this.root = root;
        setMouseTransparent(true);
        setManaged(false);
        widthProperty().bind(root.widthProperty());
        heightProperty().bind(root.heightProperty());
        timer = new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                double seconds = last < 0 ? 0 : (now - last) / 1e9;
                last = now;
                advance(Math.min(seconds, 0.05));
                if (alive.isEmpty()) {
                    stop();
                    last = -1;
                    running = false;
                }
            }
        };
    }

    /**
     * The layer over that screen, made the first time it is asked for.
     *
     * @param root the screen's root
     */
    public static Particles on(StackPane root) {
        for (Node child : root.getChildren()) {
            if (child instanceof Particles layer) {
                layer.toFront();
                return layer;
            }
        }
        Particles layer = new Particles(root);
        root.getChildren().add(layer);
        return layer;
    }

    /**
     * The layer over the screen that node is on, if it is on one.
     *
     * @param node anything on a screen
     */
    public static Optional<Particles> over(Node node) {
        return node.getScene() != null && node.getScene().getRoot() instanceof StackPane root
                ? Optional.of(on(root)) : Optional.empty();
    }

    /** The middle of a node, in this layer's coordinates. */
    public Point2D centreOf(Node node) {
        Bounds scene = node.localToScene(node.getBoundsInLocal());
        return root.sceneToLocal(scene.getCenterX(), scene.getCenterY());
    }

    /** A point of the scene, in this layer's coordinates. */
    public Point2D local(Point2D scene) {
        return root.sceneToLocal(scene);
    }

    /** A box in the scene, in this layer's coordinates. */
    public Bounds local(Bounds scene) {
        return root.sceneToLocal(scene);
    }

    /**
     * Something knocked to pieces: chunks of hull that tumble and fall, and sparks that fly faster
     * and go out sooner.
     *
     * @param at where, in this layer's coordinates
     * @param scale how big the thing that broke is drawn, so a tile on a small ship breaks small
     */
    public void debris(Point2D at, double scale) {
        // The blow itself, behind the pieces it throws.
        Particle blast = spawn(Kind.BLAST, at, 0, 0.75);
        blast.size = 74 * scale;
        blast.scale = scale;
        for (int i = 0; i < 10; i++) {
            Particle p = spawn(Kind.SHARD, at, 90 + random.nextDouble() * 170, 0.7 + random.nextDouble() * 0.5);
            p.vy -= 120;
            p.falls = true;
            p.size = (6 + random.nextDouble() * 9) * scale;
            p.scale = scale;
            p.spin = (random.nextDouble() - 0.5) * 14;
            p.colours = random.nextInt(3) == 0 ? Ink.RUST : Ink.HULL;
        }
        for (int i = 0; i < 12; i++) {
            Particle p = spawn(Kind.SPARK, at, 200 + random.nextDouble() * 260, 0.25 + random.nextDouble() * 0.3);
            p.drag = 3;
            p.size = (2.5 + random.nextDouble() * 2.5) * scale;
            p.scale = scale;
            p.colours = Ink.SPARK;
        }
        start();
    }

    /**
     * A rock knocked to pieces, on its own or on something harder.
     *
     * @param at    where, in this layer's coordinates
     * @param scale how big what it hits is drawn, as for {@link #debris}
     * @param many  how many pieces it leaves
     */
    public void rubble(Point2D at, double scale, int many) {
        for (int i = 0; i < many; i++) {
            Particle p = spawn(Kind.SHARD, at, 120 + random.nextDouble() * 240, 0.6 + random.nextDouble() * 0.5);
            p.drag = 1;
            p.size = (5 + random.nextDouble() * 11) * scale;
            p.scale = scale;
            p.spin = (random.nextDouble() - 0.5) * 16;
            p.colours = Ink.ROCK;
        }
        start();
    }

    /** Light where one thing stops another. */
    public void flash(Point2D at, double size) {
        Particle p = spawn(Kind.FLASH, at, 0, LANDING);
        p.size = size;
        p.colours = Ink.FLASH;
        start();
    }

    /** A shot leaving a gun: a drop of fire that crosses from one point to the other, and bursts there. */
    public void trail(Point2D from, Point2D to) {
        Particle p = spawn(Kind.SHOT, from, 0, FLIGHT + LANDING);
        p.vx = (to.getX() - from.getX()) / FLIGHT;
        p.vy = (to.getY() - from.getY()) / FLIGHT;
        p.size = 17;
        p.colours = Ink.SHOT;
        start();
    }

    /** A few sparks thrown off the edge of something that has just appeared. */
    public void sparkle(Bounds around, Color color) {
        Color[] glint = {color, Color.WHITE};
        for (int i = 0; i < 26; i++) {
            double edge = random.nextDouble() * 2 * (around.getWidth() + around.getHeight());
            Point2D at = pointOnEdge(around, edge);
            Particle p = spawn(Kind.GLINT, at, 30 + random.nextDouble() * 70, 0.5 + random.nextDouble() * 0.5);
            p.drag = 1.5;
            p.size = 3 + random.nextDouble() * 4;
            p.colours = glint;
        }
        start();
    }

    private static Point2D pointOnEdge(Bounds b, double d) {
        double w = b.getWidth(), h = b.getHeight();
        if (d < w) return new Point2D(b.getMinX() + d, b.getMinY());
        if (d < w + h) return new Point2D(b.getMaxX(), b.getMinY() + d - w);
        if (d < 2 * w + h) return new Point2D(b.getMaxX() - (d - w - h), b.getMaxY());
        return new Point2D(b.getMinX(), b.getMaxY() - (d - 2 * w - h));
    }

    private Particle spawn(Kind kind, Point2D at, double speed, double life) {
        double angle = random.nextDouble() * 2 * Math.PI;
        Particle p = new Particle();
        p.kind = kind;
        p.seed = random.nextDouble() * 10;
        p.x = at.getX();
        p.y = at.getY();
        p.vx = Math.cos(angle) * speed;
        p.vy = Math.sin(angle) * speed;
        p.life = life;
        alive.add(p);
        return p;
    }

    private void start() {
        toFront();
        if (!running) {
            running = true;
            timer.start();
        }
        // The timer begins with the next frame, and what this is the end of is gone from this one.
        draw();
    }

    /**
     * Moves everything on by that much time and draws it. The timer calls this every frame; the
     * preview calls it once, to photograph an effect in the middle of happening.
     */
    public void advance(double seconds) {
        for (Iterator<Particle> it = alive.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.age += seconds;
            if (p.age >= p.life) {
                it.remove();
                continue;
            }
            double slow = Math.exp(-p.drag * seconds);
            p.vx *= slow;
            p.vy = p.vy * slow + (p.falls ? GRAVITY * seconds : 0);
            if (p.kind != Kind.SHOT || p.age < FLIGHT) {
                p.x += p.vx * seconds;
                p.y += p.vy * seconds;
            }
            p.angle += p.spin * seconds;
        }
        draw();
    }

    private void draw() {
        GraphicsContext g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        for (Particle p : alive) {
            // Ink does not fade: what is on its way out gets smaller.
            double left = 1 - p.age / p.life, size = p.size * Math.min(1, left * 2.5);
            double line = Math.clamp(1.6 * p.scale, 0.7, 2.4) * Math.min(1, left * 2.5);
            double heading = Math.toDegrees(Math.atan2(p.vy, p.vx));
            switch (p.kind) {
                case BLAST -> Ink.burst(g, p.x, p.y, p.size, p.age / p.life, p.seed, line);
                case SHARD -> Ink.shard(g, p.x, p.y, Math.toDegrees(p.angle), size, p.seed, p.colours, line);
                case SPARK -> Ink.spark(g, p.x, p.y, heading, size, p.colours, line * 0.7);
                case GLINT -> Ink.star(g, p.x, p.y, size, 0, p.colours, 0);
                case FLASH -> landing(g, p, p.age / p.life, p.size, line);
                case SHOT -> shot(g, p, heading, line);
            }
        }
    }

    private static void shot(GraphicsContext g, Particle p, double heading, double line) {
        if (p.age < FLIGHT) {
            // The tail grows out of the gun, and is never longer than the way it has come.
            double come = Math.hypot(p.vx, p.vy) * p.age;
            Ink.flame(g, p.x, p.y, heading + 90, new Ink.Mouth(p.size, 1, 0), Math.min(come, p.size * 5), p.age, p.seed, Ink.SHOT, line);
        } else {
            landing(g, p, (p.age - FLIGHT) / LANDING, p.size * 2.4, line);
        }
    }

    private static void landing(GraphicsContext g, Particle p, double gone, double size, double line) {
        Ink.star(g, p.x, p.y, size * Math.sqrt(1 - gone), 20 + p.seed * 36, Ink.FLASH, line);
    }
}
