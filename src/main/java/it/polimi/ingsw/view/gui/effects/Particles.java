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
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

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

    private final List<Particle> alive = new ArrayList<>();
    private final Random random = new Random();
    private final StackPane root;
    private final AnimationTimer timer;
    private boolean running;

    private static final class Particle {
        double x, y, vx, vy, spin, angle, size, life, age, drag;
        double fromX, fromY;
        boolean square, falls, streak, flash;
        Color color;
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
        // The blow itself: a flash that swells and is gone before the pieces have flown.
        Particle flash = spawn(at, 0, 0.28);
        flash.flash = true;
        flash.size = 70 * scale;
        flash.color = Color.web("#FFE2A8");
        for (int i = 0; i < 18; i++) {
            Particle p = spawn(at, 90 + random.nextDouble() * 170, 0.7 + random.nextDouble() * 0.5);
            p.vy -= 120;
            p.square = true;
            p.falls = true;
            p.size = (6 + random.nextDouble() * 9) * scale;
            p.spin = (random.nextDouble() - 0.5) * 14;
            p.color = Color.hsb(25 + random.nextDouble() * 20, 0.25, 0.55 + random.nextDouble() * 0.35);
        }
        for (int i = 0; i < 22; i++) {
            Particle p = spawn(at, 200 + random.nextDouble() * 260, 0.25 + random.nextDouble() * 0.3);
            p.drag = 3;
            p.size = (2.5 + random.nextDouble() * 2.5) * scale;
            p.color = Color.hsb(30 + random.nextDouble() * 25, 0.8, 1);
        }
        start();
    }

    /**
     * A shot leaving a gun: a bright head that crosses from one point to the other with a tail
     * that fades behind it.
     */
    public void trail(Point2D from, Point2D to, Color color) {
        Particle p = new Particle();
        p.fromX = from.getX();
        p.fromY = from.getY();
        p.x = from.getX();
        p.y = from.getY();
        double flight = 0.32;
        p.vx = (to.getX() - from.getX()) / flight;
        p.vy = (to.getY() - from.getY()) / flight;
        p.life = flight + 0.18;
        p.streak = true;
        p.size = 6;
        p.color = color;
        alive.add(p);
        start();
    }

    /** A few sparks thrown off the edge of something that has just appeared. */
    public void sparkle(Bounds around, Color color) {
        for (int i = 0; i < 26; i++) {
            double edge = random.nextDouble() * 2 * (around.getWidth() + around.getHeight());
            Point2D at = pointOnEdge(around, edge);
            Particle p = spawn(at, 30 + random.nextDouble() * 70, 0.5 + random.nextDouble() * 0.5);
            p.drag = 1.5;
            p.size = 1.5 + random.nextDouble() * 2.5;
            p.color = color.deriveColor(0, 1, 0.9 + random.nextDouble() * 0.2, 1);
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

    private Particle spawn(Point2D at, double speed, double life) {
        double angle = random.nextDouble() * 2 * Math.PI;
        Particle p = new Particle();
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
            if (!p.streak || p.age < p.life - 0.18) {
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
            double fade = 1 - p.age / p.life;
            if (p.streak) {
                drawStreak(g, p, fade);
            } else if (p.flash) {
                // Grows fast and fades as it grows.
                double grown = p.size * (0.3 + 0.7 * Math.sqrt(p.age / p.life));
                g.setGlobalAlpha(0.85 * fade);
                g.setFill(new RadialGradient(0, 0, p.x, p.y, grown / 2, false, CycleMethod.NO_CYCLE,
                        new Stop(0, p.color), new Stop(0.45, p.color.deriveColor(0, 1, 1, 0.5)), new Stop(1, Color.TRANSPARENT)));
                g.fillOval(p.x - grown / 2, p.y - grown / 2, grown, grown);
            } else if (p.square) {
                g.save();
                g.translate(p.x, p.y);
                g.rotate(Math.toDegrees(p.angle));
                g.setGlobalAlpha(Math.min(1, fade * 1.6));
                g.setFill(p.color);
                g.fillRect(-p.size / 2, -p.size / 2, p.size, p.size * 0.7);
                g.restore();
            } else {
                g.setGlobalAlpha(fade);
                g.setFill(p.color);
                g.fillOval(p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
            }
        }
        g.setGlobalAlpha(1);
    }

    /** The tail runs back from the head towards the gun, at most a third of the way. */
    private static void drawStreak(GraphicsContext g, Particle p, double fade) {
        double tailX = p.x - (p.x - p.fromX) / 3;
        double tailY = p.y - (p.y - p.fromY) / 3;
        int steps = 10;
        g.setStroke(p.color);
        // A wide faint stroke under a narrow bright one: the shot glows instead of being a line.
        for (double[] pass : new double[][]{{3.2, 0.3}, {1, 1}}) {
            for (int i = 0; i < steps; i++) {
                double t0 = (double) i / steps, t1 = (double) (i + 1) / steps;
                g.setGlobalAlpha(fade * t1 * pass[1]);
                g.setLineWidth(p.size * pass[0] * (0.3 + 0.7 * t1));
                g.strokeLine(tailX + (p.x - tailX) * t0, tailY + (p.y - tailY) * t0,
                        tailX + (p.x - tailX) * t1, tailY + (p.y - tailY) * t1);
            }
        }
        g.setGlobalAlpha(fade);
        g.setFill(Color.WHITE);
        g.fillOval(p.x - p.size * 0.8, p.y - p.size * 0.8, p.size * 1.6, p.size * 1.6);
    }
}
