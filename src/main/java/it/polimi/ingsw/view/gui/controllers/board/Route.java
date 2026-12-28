package it.polimi.ingsw.view.gui.controllers.board;

import it.polimi.ingsw.view.gui.controllers.misc.Players;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Transform;
import javafx.stage.Window;
import org.javatuples.Pair;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The lap and the ships on it, drawn.
 * <p>
 * A ship that moves goes round the ring, step by step, the way it was going: it is on its way
 * somewhere, and which way matters. Where the player is about to end up is marked before they get
 * there. Like the other effects it is a function of time, so any moment can be drawn on its own.
 */
final class Route extends Canvas {
    private static final Color LINE = Color.web("#B9A6FF");
    private static final Color GOLD = Color.web("#FFD23A");
    private static final Color AHEAD = Color.web("#5CF07A");
    private static final Color BACK = Color.web("#FF7A4A");

    /** What sticks out of the ring needs somewhere to be drawn: the canvas is this much larger all round. */
    static final double BLEED = 16;

    /** How long a ship takes to set off, and then for each step, in seconds. */
    private static final double SET_OFF = 0.35;
    private static final double STEP = 0.11;

    /** How long a shuttle is, next to a step. */
    private static final double LENGTH = 1.7;

    /** A ship on its way from one step to another; both count on past the end of the lap. */
    private static final class Ride {
        double from;
        double to;
        double since;

        double at(double now) {
            double lasts = SET_OFF + STEP * Math.abs(to - from);
            double t = Math.clamp((now - since) / lasts, 0, 1);
            return from + (to - from) * t * t * (3 - 2 * t);
        }
    }

    private final Map<MarkerView, Ride> rides = new EnumMap<>(MarkerView.class);
    private final List<MarkerView> waiting = new ArrayList<>();
    private final BoardView board;
    private Briefing briefing;
    private MarkerView mine;
    private Track track;
    private double clock;

    Route(BoardView board) {
        this.board = board;
        setMouseTransparent(true);
        setManaged(false);
        widthProperty().addListener((_, _, _) -> track = null);
        heightProperty().addListener((_, _, _) -> track = null);
        AnimationTimer timer = new AnimationTimer() {
            private final long born = System.nanoTime();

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
     * Catches up with the board: ships that are somewhere else set off for there.
     *
     * @param mine whose ship to pick out
     */
    void follow(MarkerView mine) {
        this.mine = mine;
        List<MarkerView> flying = board.getPlayerPositions().stream().map(Pair::getValue0).toList();
        rides.keySet().retainAll(flying);
        for (MarkerView marker : flying) {
            int to = board.getTravelled(marker);
            Ride ride = rides.get(marker);
            if (ride == null) {
                // It comes in from the yard, which is just behind the first step.
                ride = new Ride();
                ride.from = Math.min(to, -1);
                rides.put(marker, ride);
            } else if (ride.to == to) {
                continue;
            } else {
                ride.from = ride.at(clock);
            }
            ride.to = to;
            ride.since = clock;
        }
        waiting.clear();
        for (int i = 0; i < board.getNumberOfPlayers(); i++) {
            if (!flying.contains(MarkerView.fromValue(i))) {
                waiting.add(MarkerView.fromValue(i));
            }
        }
    }

    void brief(Briefing briefing) {
        this.briefing = briefing;
        drawAt(clock);
    }

    Track track() {
        if (track == null) {
            track = new Track(board.getStepsForALap(), getWidth() - 2 * BLEED, getHeight() - 2 * BLEED);
        }
        return track;
    }

    void drawAt(double seconds) {
        clock = seconds;
        GraphicsContext g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        if (getWidth() < 100 || getHeight() < 100) {
            return;
        }
        g.save();
        g.translate(BLEED, BLEED);
        draw(g, track());
        g.restore();
    }

    private void draw(GraphicsContext g, Track track) {
        ground(g, track);
        int from = 0, to = 0;
        if (briefing != null && briefing.whose() != null && rides.containsKey(briefing.whose())) {
            from = (int) rides.get(briefing.whose()).to;
            to = from + board.landing(briefing.whose(), briefing.ahead());
        }
        steps(g, track, from, to);
        line(g, track);
        for (Map.Entry<MarkerView, Ride> ride : rides.entrySet()) {
            tail(g, track, ride.getKey(), ride.getValue().at(clock));
        }
        if (to != from) {
            double blink = 0.55 + 0.25 * Math.sin(clock * 4);
            g.setGlobalAlpha(blink);
            ship(g, track, briefing.whose(), to, to > from ? AHEAD : BACK);
            g.setGlobalAlpha(1);
        }
        for (Map.Entry<MarkerView, Ride> ride : rides.entrySet()) {
            ship(g, track, ride.getKey(), ride.getValue().at(clock), ride.getKey() == mine ? GOLD : null);
        }
        double size = track.size();
        for (int i = 0; i < waiting.size(); i++) {
            // By the yard, two by two.
            double x = size * (0.6 + i % 2 * 0.95), y = size * (0.6 + i / 2 * 0.95);
            g.setGlobalAlpha(0.75);
            g.save();
            g.translate(x, y);
            Players.drawShuttle(g, waiting.get(i), track.heading(0), size * 1.05, pixels());
            g.restore();
            g.setGlobalAlpha(1);
        }
    }

    /** A dark glass dish with a lit rim, and the road around it. */
    private static void ground(GraphicsContext g, Track track) {
        double half = track.size() * 0.72;
        double cx = track.centreX(), cy = track.centreY(), rx = track.radiusX(), ry = track.radiusY();
        g.setFill(new RadialGradient(0, 0, 0.5, 0.45, 0.62, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0B0A26", 0.90)), new Stop(0.72, Color.web("#15103F", 0.86)), new Stop(1, Color.web("#3A2A86", 0.78))));
        oval(g, cx, cy, rx + half, ry + half, true);
        g.setStroke(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#E4DCFF", 0.95)), new Stop(0.4, Color.web("#7C68D8", 0.8)), new Stop(1, Color.web("#A48CFF", 0.9))));
        g.setLineWidth(1.8);
        oval(g, cx, cy, rx + half, ry + half, false);

        g.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0A0920", 0.92)), new Stop(0.8, Color.web("#0C0A28", 0.88)), new Stop(1, Color.web("#1C1550", 0.80))));
        oval(g, cx, cy, rx - half, ry - half, true);
        g.setStroke(Color.web("#8E7BE6", 0.55));
        g.setLineWidth(1.1);
        oval(g, cx, cy, rx - half, ry - half, false);
        g.setStroke(Color.web("#8E7BE6", 0.13));
        for (double ring : new double[]{0.34, 0.67}) {
            oval(g, cx, cy, (rx - half) * ring, (ry - half) * ring, false);
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6, c = Math.cos(a), s = Math.sin(a);
            g.strokeLine(cx + c * (rx - half) * 0.34, cy + s * (ry - half) * 0.34, cx + c * (rx - half), cy + s * (ry - half));
        }
    }

    private static void oval(GraphicsContext g, double cx, double cy, double rx, double ry, boolean filled) {
        if (filled) {
            g.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
        } else {
            g.strokeOval(cx - rx, cy - ry, rx * 2, ry * 2);
        }
    }

    private void steps(GraphicsContext g, Track track, int from, int to) {
        int lap = track.steps();
        double runner = clock * 5 % (lap * 1.6);
        for (int step = 0; step < lap; step++) {
            Point2D at = track.at(step);
            double size = track.size() * track.depth(step);
            // A light goes round now and then, the way the ships do.
            double lit = Math.exp(-Math.pow(runner - step, 2) / 1.6);
            Color colour = LINE;
            double fill = 0.12 + 0.30 * lit, edge = 0.50 + 0.45 * lit;

            int place = briefing != null && briefing.grid() ? board.startingPlace(step) : 0;
            if (place > 0) {
                colour = GOLD;
                fill = 0.30;
                edge = 1;
            } else if (to != from) {
                // The steps about to be taken, lighting up one after the other in the way they will be.
                int away = to > from ? Math.floorMod(step - from, lap) : Math.floorMod(from - step, lap);
                if (away > 0 && away <= Math.abs(to - from)) {
                    colour = to > from ? AHEAD : BACK;
                    double chase = 0.5 + 0.5 * Math.sin(clock * 7 - away * 0.9);
                    fill = 0.35 + 0.35 * chase;
                    edge = 1;
                }
            }

            g.save();
            g.translate(at.getX(), at.getY());
            g.rotate(track.heading(step));
            double r = size * (place > 0 ? 0.52 : 0.42);
            double[] xs = {-r * 0.95, r * 0.15, r, r * 0.15, -r * 0.95, -r * 0.35};
            double[] ys = {-r * 0.92, -r * 0.92, 0, r * 0.92, r * 0.92, 0};
            g.setGlobalAlpha(fill);
            g.setFill(colour);
            g.fillPolygon(xs, ys, 6);
            g.setGlobalAlpha(edge);
            g.setStroke(colour);
            g.setLineWidth(Math.max(1, size * 0.055));
            g.strokePolygon(xs, ys, 6);
            g.restore();

            if (place > 0) {
                g.setFont(Font.font("Anton", size * 0.70));
                g.setTextAlign(TextAlignment.CENTER);
                g.setTextBaseline(VPos.CENTER);
                g.setStroke(Color.web("#1A0E3A"));
                g.setLineWidth(size * 0.16);
                g.strokeText(String.valueOf(place), at.getX(), at.getY());
                g.setFill(Color.WHITE);
                g.fillText(String.valueOf(place), at.getX(), at.getY());
            }
        }
        g.setGlobalAlpha(1);
    }

    /** Where a lap begins, chequered. */
    private static void line(GraphicsContext g, Track track) {
        double step = -0.5;
        Point2D at = track.at(step);
        double square = track.size() * 0.185;
        g.save();
        g.translate(at.getX(), at.getY());
        g.rotate(track.heading(step));
        for (int row = -4; row < 4; row++) {
            for (int col = -1; col < 1; col++) {
                g.setFill((row + col & 1) == 0 ? Color.web("#F2F0FF") : Color.web("#140C30"));
                g.fillRect(col * square, row * square, square, square);
            }
        }
        g.restore();
    }

    private static Color colour(MarkerView marker) {
        return switch (marker) {
            case RED -> Color.web("#FF3B30");
            case BLUE -> Color.web("#2E9BFF");
            case GREEN -> Color.web("#2EE06A");
            case YELLOW -> Color.web("#FFE12E");
        };
    }

    /** What a ship leaves behind it on the road, longer the faster it goes. */
    private void tail(GraphicsContext g, Track track, MarkerView marker, double at) {
        Ride ride = rides.get(marker);
        double speed = Math.abs(ride.at(clock + 0.05) - at) / 0.05;
        double length = 1.5 + Math.min(4, speed * 0.4);
        boolean back = ride.to < ride.from && speed > 0.01;
        int pieces = 16;
        for (int i = 0; i < pieces; i++) {
            double near = (double) i / pieces;
            Point2D a = track.at(at - (back ? -1 : 1) * length * near), b = track.at(at - (back ? -1 : 1) * length * (near + 1.0 / pieces));
            g.setGlobalAlpha(0.75 * (1 - near) * (1 - near));
            g.setStroke(colour(marker));
            g.setLineWidth(track.size() * 0.42 * (1 - near * 0.7));
            g.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
        }
        g.setGlobalAlpha(1);
    }

    private void ship(GraphicsContext g, Track track, MarkerView marker, double step, Color ring) {
        Point2D at = track.at(step);
        double size = track.size() * track.depth(step) * LENGTH;
        g.save();
        g.translate(at.getX(), at.getY());
        // Its shadow and its ring lie on the road, which is seen from above and behind.
        g.setFill(Color.web("#05030F", 0.55));
        g.fillOval(-size * 0.46, -size * 0.30, size * 0.92, size * 0.70);
        if (ring != null) {
            double pulse = size * (0.52 + 0.025 * Math.sin(clock * 3));
            g.setStroke(ring);
            g.setLineWidth(size * 0.055);
            g.strokeOval(-pulse, -pulse * Track.FLAT, pulse * 2, pulse * 2 * Track.FLAT);
        }
        Players.drawShuttle(g, marker, track.heading(step), size, pixels());
        g.restore();
    }

    /** How many pixels of the screen there are to a unit of this canvas. */
    private double pixels() {
        Window window = getScene() == null ? null : getScene().getWindow();
        Transform placed = getLocalToSceneTransform();
        return Math.hypot(placed.getMxy(), placed.getMyy()) * (window == null ? 1 : window.getOutputScaleY());
    }
}
