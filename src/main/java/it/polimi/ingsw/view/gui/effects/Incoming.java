package it.polimi.ingsw.view.gui.effects;

import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * What is flying at a ship: meteors and enemy shots.
 * <p>
 * Whatever there is something to decide about comes in, and waits in front of the ship until it is told
 * what to do; the rest goes straight on to its end. It is drawn on the ship, in tiles, so that it is as
 * large as the ship is, and the panels of the screen are in front of it.
 * <p>
 * The rocks are the ones on the cards. They burn on their own: eight pictures that go round, drawn by
 * {@code tools/art/cards/tiles.py} from each of the sides they can come from, because the light does
 * not turn with them.
 *
 * @author Daniele Toniolo
 */
public final class Incoming {
    /** Room around the grid, in tiles: they start and end behind something, or off the screen. */
    private static final double MARGIN = 3.4;

    /** How far off the hull they start, and how long they take to get to where they wait, in seconds. */
    private static final double START = 2.8;
    static final double ARRIVAL = 0.8;

    /** How fast something goes that has nothing to wait for, in tiles for each second. */
    private static final double SPEED = 5.5;

    /** Drawing back, and then the blow. */
    static final double RECOIL = 0.14;
    static final double BLOW = 0.20;

    /** The film of a rock: how many pictures, how many each second, and where the rock is in them, as shares of one. */
    private static final int PICTURES = 8;
    private static final double RATE = 13;
    private static final double ROCK = 1.12 / 3;
    private static final double AHEAD = 1.22 / 6;

    /** How much further than the rock itself the fire in front of it reaches. */
    private static final double FIRE = 1.5;

    /** A stretch of the way, and what happens at the end of it. */
    private record Leg(Point2D from, Point2D to, double seconds, DoubleUnaryOperator pace, Runnable then) {
    }

    /** One thing in flight. Where it is and where it goes are in tiles, from the corner of the grid. */
    private static final class Body {
        final HitTypeView type;
        final HitDirectionView side;
        final Deque<Leg> way = new ArrayDeque<>();
        final double seed = Math.random() * 10;
        Point2D at;
        /** Which way it is going, once it has been turned away. */
        Point2D loose;
        double age;
        double left;
        boolean waiting;
        /** What it is aimed at, how that looked, and whether the ship has lost it already. */
        Point2D target;
        Image tile;
        BooleanSupplier lost;

        Body(HitTypeView type, HitDirectionView side) {
            this.type = type;
            this.side = side;
        }

        /** Half as wide as the rock is, or the fire. */
        double radius() {
            return switch (type) {
                case SMALLMETEOR -> 0.25;
                case LARGEMETEOR -> 0.43;
                case LIGHTFIRE -> 0.11;
                case HEAVYFIRE -> 0.20;
            };
        }

        boolean rock() {
            return type == HitTypeView.SMALLMETEOR || type == HitTypeView.LARGEMETEOR;
        }

        /** How far ahead of its middle it reaches. */
        double nose() {
            return radius() * (rock() ? FIRE : 1);
        }
    }

    private final List<Body> flying = new ArrayList<>();
    private final Canvas canvas = new Canvas(0, 0);
    private final AnimationTimer timer;

    private double left;
    private double top;
    private double cell;
    private double wide;
    private double high;
    private double clock;
    private Runnable quiet = () -> {
    };

    /** @param hull what the ship is drawn in, with all of it in there already */
    public Incoming(Group hull) {
        canvas.setMouseTransparent(true);
        canvas.setManaged(false);
        hull.getChildren().add(canvas);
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
                // A screen that is brought up to date takes the ship off and puts it straight back.
                Platform.runLater(() -> {
                    if (hull.getScene() == null && !flying.isEmpty()) {
                        flying.clear();
                        fit();
                        quiet.run();
                    }
                });
            } else if (!flying.isEmpty()) {
                timer.start();
            }
        });
    }

    /** Follows the ship as the window resizes, as {@link ShipPower#place} does. */
    public void place(double left, double top, double cell, int cols, int rows) {
        this.left = left;
        this.top = top;
        this.cell = cell;
        this.wide = (cols + 2 * MARGIN) * cell;
        this.high = (rows + 2 * MARGIN) * cell;
        fit();
    }

    private void fit() {
        canvas.setWidth(flying.isEmpty() ? 0 : wide);
        canvas.setHeight(flying.isEmpty() ? 0 : high);
        canvas.relocate(left - MARGIN * cell, top - MARGIN * cell);
    }

    /** What to do every time there is nothing left in flight. */
    public void whenQuiet(Runnable then) {
        quiet = then;
    }

    // What it can be told -----------------------------------------------------------------------

    /**
     * Something comes in and waits in front of the ship. Whatever was waiting before is forgotten.
     *
     * @param hull   the columns and rows the ship takes up
     * @param target the column and row it will hit
     * @param shield whether a shield can go up between the two, and needs the room
     * @param tile   how what it will hit looks, to be there until it is hit
     * @param lost   whether the ship has lost that already: the server says so before it can be seen
     */
    public void waits(HitTypeView type, HitDirectionView side, Rectangle2D hull, Point2D target, boolean shield, Image tile, BooleanSupplier lost) {
        flying.removeIf(body -> body.waiting);
        Body body = new Body(type, side);
        body.target = target;
        body.tile = tile;
        body.lost = lost;
        body.waiting = true;
        double line = line(side, target);
        double stop = (shield ? edge(side, hull) - ShipPower.WALL : edge(side, target)) - 0.12 - body.nose();
        fly(body, on(side, line, edge(side, hull) - START), on(side, line, stop), ARRIVAL, t -> 1 - Math.pow(1 - t, 3), null);
        begin(body);
        heard(coming(type), body);
    }

    /** Whether there is nothing in flight. */
    public boolean quiet() {
        return flying.isEmpty();
    }

    /** Whether something is waiting to be told what to do. */
    public boolean waiting() {
        return waiter().isPresent();
    }

    /** Where that is, in the scene. */
    public Optional<Point2D> where() {
        return waiter().map(body -> scene(body.way.isEmpty() ? body.at : body.way.getLast().to()));
    }

    /**
     * What was waiting hits the ship.
     *
     * @param cell  the column and row of what it destroys
     * @param lands what happens then, given where in the scene
     */
    public void strikes(Point2D cell, Consumer<Point2D> lands) {
        waiter().ifPresent(body -> {
            body.waiting = false;
            body.target = cell;
            Point2D middle = cell.add(0.5, 0.5);
            Point2D hit = middle.subtract(heading(body.side).multiply(0.5 - body.radius() * 0.4));
            blow(body, hit, () -> {
                flying.remove(body);
                lands.accept(scene(middle));
            });
        });
    }

    /**
     * What was waiting is stopped by the shield.
     *
     * @param hull  the columns and rows the ship takes up
     * @param stops what happens then, given where in the scene
     */
    public void stopped(Rectangle2D hull, Consumer<Point2D> stops) {
        waiter().ifPresent(body -> {
            body.waiting = false;
            double wall = edge(body.side, hull) - ShipPower.WALL;
            double line = line(body.side, body.target);
            blow(body, on(body.side, line, wall - body.radius()), () -> {
                stops.accept(scene(on(body.side, line, wall)));
                if (body.rock()) {
                    turnAway(body);
                } else {
                    flying.remove(body);
                }
            });
        });
    }

    /** What was waiting is not there any more. */
    public void gone() {
        flying.removeIf(body -> body.waiting);
        fit();
    }

    /**
     * Something comes in and is thrown back by what it hits.
     *
     * @param target the column and row of that
     * @param hits   what happens then, given where in the scene
     */
    public void bounces(HitTypeView type, HitDirectionView side, Rectangle2D hull, Point2D target, Consumer<Point2D> hits) {
        Body body = new Body(type, side);
        double line = line(side, target), edge = edge(side, target);
        double from = edge(side, hull) - START, to = edge - body.radius();
        double nearly = to - SPEED * (RECOIL + BLOW);
        fly(body, on(side, line, from), on(side, line, nearly), (nearly - from) / SPEED, t -> t, () -> heard(Sound.LUNGE, body));
        fly(body, on(side, line, nearly), on(side, line, to), RECOIL + BLOW, t -> t, () -> {
            hits.accept(scene(on(side, line, edge)));
            turnAway(body);
        });
        begin(body);
    }

    /**
     * Something goes by without touching anything.
     *
     * @param line the column or the row it goes along
     */
    public void passes(HitTypeView type, HitDirectionView side, Rectangle2D hull, double line) {
        Body body = new Body(type, side);
        double from = edge(side, hull) - START, to = -edge(opposite(side), hull) + START;
        fly(body, on(side, line, from), on(side, line, to), (to - from) / (SPEED * 1.3), t -> t, () -> flying.remove(body));
        begin(body);
        heard(Sound.PASSING, body);
    }

    /**
     * Something comes in and is shot down before it gets there.
     *
     * @param line    the column or the row it comes along
     * @param seconds how long it has
     * @param ends    what happens then
     * @return where that will be, in the scene: to be asked when it is needed, because the ship moves
     */
    public Supplier<Point2D> shotDown(HitTypeView type, HitDirectionView side, Rectangle2D hull, double line, double seconds, Runnable ends) {
        Body body = new Body(type, side);
        double from = edge(side, hull) - START, to = edge(side, hull) - 0.5 - body.nose();
        fly(body, on(side, line, from), on(side, line, to), seconds, t -> 1 - Math.pow(1 - t, 2), () -> {
            flying.remove(body);
            ends.run();
        });
        begin(body);
        heard(coming(type), body);
        return () -> scene(on(side, line, to));
    }

    // How it gets there --------------------------------------------------------------------------

    private void begin(Body body) {
        flying.add(body);
        fit();
        if (canvas.getScene() != null) {
            timer.start();
        }
    }

    private Optional<Body> waiter() {
        return flying.stream().filter(body -> body.waiting).findFirst();
    }

    private static void fly(Body body, Point2D from, Point2D to, double seconds, DoubleUnaryOperator pace, Runnable then) {
        body.at = body.at == null ? from : body.at;
        body.way.add(new Leg(from, to, seconds, pace, then));
    }

    /** From wherever it is now, back a little and then all the way. */
    private void blow(Body body, Point2D to, Runnable then) {
        Point2D back = body.at.subtract(heading(body.side).multiply(0.28));
        Point2D from = body.at;
        body.way.clear();
        body.left = 0;
        fly(body, from, back, RECOIL, t -> 1 - (1 - t) * (1 - t), null);
        fly(body, back, to, BLOW, t -> t * t, then);
        heard(Sound.LUNGE, body);
    }

    private static Sound coming(HitTypeView type) {
        return switch (type) {
            case LARGEMETEOR -> Sound.METEOR_LARGE;
            case SMALLMETEOR -> Sound.METEOR_SMALL;
            case LIGHTFIRE, HEAVYFIRE -> Sound.SHOT_COMING;
        };
    }

    /** From the side it is on now: what comes from the left is heard on the left. */
    private void heard(Sound sound, Body body) {
        Sounds.play(sound, canvas, scene(body.at));
    }

    private static void turnAway(Body body) {
        double aside = Math.toRadians((body.seed < 5 ? -1 : 1) * (24 + body.seed * 2));
        Point2D back = heading(body.side).multiply(-SPEED * 0.9);
        body.loose = new Point2D(back.getX() * Math.cos(aside) - back.getY() * Math.sin(aside),
                back.getX() * Math.sin(aside) + back.getY() * Math.cos(aside));
    }

    /**
     * Moves everything on by that much time and draws it. The timer calls this every frame; the
     * preview calls it by hand, to photograph a moment.
     */
    public void advance(double seconds) {
        clock += seconds;
        for (Body body : List.copyOf(flying)) {
            body.age += seconds;
            if (body.loose != null) {
                body.at = body.at.add(body.loose.multiply(seconds));
                Point2D off = body.at.add(MARGIN, MARGIN);
                if (off.getX() < 0 || off.getY() < 0 || off.getX() * cell > wide || off.getY() * cell > high) {
                    flying.remove(body);
                }
                continue;
            }
            body.left += seconds;
            while (!body.way.isEmpty() && body.left >= body.way.getFirst().seconds()) {
                Leg done = body.way.removeFirst();
                body.left -= done.seconds();
                body.at = done.to();
                if (done.then() != null) {
                    done.then().run();
                }
            }
            if (!body.way.isEmpty()) {
                Leg leg = body.way.getFirst();
                body.at = leg.from().interpolate(leg.to(), leg.pace().applyAsDouble(body.left / leg.seconds()));
            }
        }
        draw();
        if (flying.isEmpty()) {
            timer.stop();
            fit();
            quiet.run();
        }
    }

    // How it looks -------------------------------------------------------------------------------

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (Body body : flying) {
            if (body.target != null && body.loose == null) {
                if (body.tile != null && body.lost.getAsBoolean()) {
                    Point2D corner = pixels(body.target);
                    g.drawImage(body.tile, corner.getX(), corner.getY(), cell, cell);
                }
                if (body.waiting) {
                    aim(g, body);
                }
            }
        }
        for (Body body : flying) {
            // It hangs there, but it never stands still.
            double sway = body.waiting && body.way.isEmpty() ? 0.045 * Math.sin(body.left * 5) : 0;
            Point2D at = pixels(body.at.add(heading(body.side).multiply(sway)));
            Point2D going = body.loose == null ? heading(body.side) : body.loose.normalize();
            if (body.rock()) {
                rock(g, body, at, going);
            } else {
                double size = body.radius() * 2 * cell;
                double beat = 1 + 0.06 * Math.sin(clock * 27 + body.seed);
                Ink.flame(g, at.getX(), at.getY(), Math.toDegrees(Math.atan2(going.getY(), going.getX())) + 90,
                        new Ink.Mouth(size * beat, 1, 0.05), size * 4.2, clock, body.seed,
                        body.type == HitTypeView.HEAVYFIRE ? Ink.SHELL : Ink.SHOT, line());
            }
        }
    }

    /** The rock, from the side nearest to the one it is coming from, turned by as much as is left. */
    private void rock(GraphicsContext g, Body body, Point2D at, Point2D going) {
        HitDirectionView from = body.side;
        for (HitDirectionView side : HitDirectionView.values()) {
            from = heading(side).dotProduct(going) > heading(from).dotProduct(going) + 1e-6 ? side : from;
        }
        Point2D ahead = heading(from);
        double turn = Math.toDegrees(Math.atan2(ahead.getX() * going.getY() - ahead.getY() * going.getX(), ahead.dotProduct(going)));
        int picture = (int) ((clock + body.seed) * RATE) % PICTURES;
        Image film = Assets.image("/image/flight/" + (body.type == HitTypeView.LARGEMETEOR ? "meteorLarge" : "meteorSmall")
                + "-" + from.name().toLowerCase(Locale.ROOT) + "-" + picture + ".png");
        double size = body.radius() * 2 * cell / ROCK;
        g.save();
        g.translate(at.getX(), at.getY());
        g.rotate(turn);
        g.drawImage(film, -size / 2 - ahead.getX() * AHEAD * size, -size / 2 - ahead.getY() * AHEAD * size, size, size);
        g.restore();
    }

    /** Four corners around what it is going to hit, closing in and letting go. */
    private void aim(GraphicsContext g, Body body) {
        Point2D corner = pixels(body.target);
        double shown = Math.min(1, body.age / 0.35);
        double inset = cell * (0.05 - 0.035 * Math.sin(body.age * 6) - 0.5 * (1 - shown) * (1 - shown));
        double arm = cell * 0.24, size = cell - 2 * inset;
        double x = corner.getX() + inset, y = corner.getY() + inset;
        for (int pass = 0; pass < 3; pass++) {
            g.setStroke(pass == 0 ? Ink.LINE : pass == 1 ? Ink.TARGET[0] : Ink.TARGET[1]);
            g.setLineWidth(cell * (pass == 0 ? 0.085 : pass == 1 ? 0.050 : 0.018));
            g.setLineCap(StrokeLineCap.ROUND);
            g.setLineJoin(StrokeLineJoin.ROUND);
            for (int i = 0; i < 4; i++) {
                double cx = i % 2 == 0 ? x : x + size, cy = i < 2 ? y : y + size;
                double dx = i % 2 == 0 ? arm : -arm, dy = i < 2 ? arm : -arm;
                g.strokePolyline(new double[]{cx + dx, cx, cx}, new double[]{cy, cy, cy + dy}, 3);
            }
        }
    }

    private double line() {
        return Math.max(0.8, cell * 0.014);
    }

    // Where things are ---------------------------------------------------------------------------

    private Point2D pixels(Point2D tiles) {
        return tiles.add(MARGIN, MARGIN).multiply(cell);
    }

    private Point2D scene(Point2D tiles) {
        return canvas.localToScene(pixels(tiles));
    }

    /** Which way something from that side goes. */
    private static Point2D heading(HitDirectionView side) {
        return switch (side) {
            case NORTH -> new Point2D(0, 1);
            case WEST -> new Point2D(1, 0);
            case SOUTH -> new Point2D(0, -1);
            case EAST -> new Point2D(-1, 0);
        };
    }

    private static HitDirectionView opposite(HitDirectionView side) {
        return HitDirectionView.fromValue((side.getValue() + 2) % 4);
    }

    /** The middle of the column or row that cell is in, whichever something from that side goes along. */
    private static double line(HitDirectionView side, Point2D cell) {
        return 0.5 + (heading(side).getX() == 0 ? cell.getX() : cell.getY());
    }

    /** A place on the way of something from that side: how far across, and how far along. */
    private static Point2D on(HitDirectionView side, double line, double along) {
        Point2D ahead = heading(side);
        return ahead.getX() == 0 ? new Point2D(line, ahead.getY() * along) : new Point2D(ahead.getX() * along, line);
    }

    /** How far along the first of those columns or rows begins, for something from that side. */
    private static double edge(HitDirectionView side, Rectangle2D tiles) {
        return switch (side) {
            case NORTH -> tiles.getMinY();
            case WEST -> tiles.getMinX();
            case SOUTH -> -tiles.getMaxY();
            case EAST -> -tiles.getMaxX();
        };
    }

    private static double edge(HitDirectionView side, Point2D cell) {
        return edge(side, new Rectangle2D(cell.getX(), cell.getY(), 1, 1));
    }
}
