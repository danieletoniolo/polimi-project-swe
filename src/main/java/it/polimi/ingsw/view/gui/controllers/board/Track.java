package it.polimi.ingsw.view.gui.controllers.board;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;

/**
 * The lap, as places on a screen: a ring seen from above and a little behind, so what is on the
 * near side is larger than what is on the far one.
 * <p>
 * The ring itself is a picture, drawn by {@code route.metal}. The numbers here are the ones it was
 * drawn with, and that is all it takes for what moves to be on the road. Distances across the road
 * and along it are shares of the ring's radius. The first step is at the upper left, as on the
 * printed route, and they run clockwise.
 */
final class Track {
    /** The size of the pictures, as they are kept. */
    static final int WIDTH = 1424;
    static final int HEIGHT = 1052;

    /** Half the picture's width, and how far below the middle of the ring its own middle is. */
    private static final double VIEW = 1.205;
    private static final double MIDDLE = 0.155;

    /** How far the eye is, how flat the ring looks from there, and how much of what is far that hides. */
    private static final double EYE = 6;
    static final double FLAT = 0.68;
    private static final double AWAY = Math.sqrt(1 - FLAT * FLAT);

    /** Where the first step is, in degrees clockwise from the right. */
    private static final double START = 213;

    /** Half the length of an arrow of the road. */
    private static final double ARROW = 0.090;

    /** An arrow: along the road and across it. */
    private static final double[][] SHAPE = {{-0.90, -0.92}, {0.05, -0.92}, {0.95, 0}, {0.05, 0.92}, {-0.90, 0.92}, {0, 0}};

    /** How large what goes round is, and the room there is inside the ring. */
    private static final double SIZE = 0.20;
    private static final double INSIDE_WIDTH = 1.41;
    private static final double INSIDE_HEIGHT = 0.76;
    private static final double INSIDE_MIDDLE = 0.085;

    private final int steps;
    private final double cx;
    private final double cy;
    private final double radius;
    private final Rectangle2D picture;

    /**
     * @param steps  how many there are in a lap
     * @param width  the room there is across
     * @param height the room there is down
     */
    Track(int steps, double width, double height) {
        this.steps = steps;
        double wide = Math.min(width, height * WIDTH / HEIGHT), tall = wide * HEIGHT / WIDTH;
        this.radius = wide / (2 * VIEW);
        this.cx = width / 2;
        this.cy = height / 2 - MIDDLE * radius;
        this.picture = new Rectangle2D((width - wide) / 2, (height - tall) / 2, wide, tall);
    }

    /** A place on the road: how many steps on from the first, and how far out from the middle of it. */
    Point2D at(double step, double across) {
        double angle = angle(step), out = 1 + across;
        double near = near(angle, out);
        return new Point2D(cx + radius * out * Math.cos(angle) * near, cy + radius * out * Math.sin(angle) * FLAT * near);
    }

    /** How much larger something is there than in the middle of the ring. */
    private static double near(double angle, double out) {
        return EYE / (EYE - out * Math.sin(angle) * AWAY);
    }

    /** Clockwise from the right, in radians. */
    private double angle(double step) {
        return Math.toRadians(START + 360 * step / steps);
    }

    /** The middle of a step. */
    Point2D at(double step) {
        return at(step, 0);
    }

    /** Which way is ahead at that step, in degrees clockwise from the right. */
    double heading(double step) {
        Point2D here = at(step - 0.05), next = at(step + 0.05);
        return Math.toDegrees(Math.atan2(next.getY() - here.getY(), next.getX() - here.getX()));
    }

    /** How large something at that step is, next to one half way round. */
    double depth(double step) {
        return near(angle(step), 1);
    }

    /** How large a step is half way round. */
    double size() {
        return radius * SIZE;
    }

    /** The corners of the arrow of a step, one after the other: x and y. */
    double[][] arrow(int step) {
        double[][] corners = new double[2][SHAPE.length];
        for (int i = 0; i < SHAPE.length; i++) {
            Point2D corner = at(step + SHAPE[i][0] * ARROW * steps / (2 * Math.PI), SHAPE[i][1] * ARROW);
            corners[0][i] = corner.getX();
            corners[1][i] = corner.getY();
        }
        return corners;
    }

    int steps() {
        return steps;
    }

    /** Where the picture of the ring goes. */
    Rectangle2D picture() {
        return picture;
    }

    /** The room left inside the ring. */
    Rectangle2D inside() {
        double w = radius * INSIDE_WIDTH, h = radius * INSIDE_HEIGHT;
        return new Rectangle2D(cx - w / 2, cy + INSIDE_MIDDLE * radius - h / 2, w, h);
    }
}
