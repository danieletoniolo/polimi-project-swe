package it.polimi.ingsw.view.gui.controllers.board;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;

/**
 * The lap, as places on a screen: a ring seen from above and a little behind, so what is on the
 * near side is larger than what is on the far one.
 * <p>
 * Steps are the same distance apart all the way round, which on an oval is not the same angle. The
 * first is at the upper left, as on the printed route, and they run clockwise.
 */
final class Track {
    /** Where the first step is, in degrees clockwise from the right. */
    private static final double START = 213;

    /** How much rounder it would be, seen from right above. */
    static final double FLAT = 0.72;

    private static final int FINE = 720;

    /** Half the width of a step's own ground, as a share of the ring's width. */
    private final double margin;

    private final int steps;
    private final double cx;
    private final double cy;
    private final double rx;
    private final double ry;
    /** How far along the ring each of the fine angles is, from nothing to one. */
    private final double[] along = new double[FINE + 1];

    /**
     * @param steps  how many there are in a lap
     * @param width  the room there is across
     * @param height the room there is down
     */
    Track(int steps, double width, double height) {
        this.steps = steps;
        double most = Math.min(width, height * 1.62);
        this.margin = most * 0.060;
        this.cx = width / 2;
        this.cy = height / 2;
        this.rx = most / 2 - margin;
        this.ry = Math.min(height / 2 - margin, rx * FLAT);
        Point2D before = onRing(0);
        for (int i = 1; i <= FINE; i++) {
            Point2D now = onRing(i * 360.0 / FINE);
            along[i] = along[i - 1] + now.distance(before);
            before = now;
        }
        for (int i = 1; i <= FINE; i++) {
            along[i] /= along[FINE];
        }
    }

    private Point2D onRing(double degrees) {
        double angle = Math.toRadians(START + degrees);
        return new Point2D(cx + rx * Math.cos(angle), cy + ry * Math.sin(angle));
    }

    /** The angle of a step past the first, in degrees; between two steps, one in between. */
    private double angle(double step) {
        double share = ((step % steps) + steps) % steps / steps;
        int low = 0, high = FINE;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (along[middle] <= share) {
                low = middle;
            } else {
                high = middle;
            }
        }
        double within = (share - along[low]) / Math.max(1e-9, along[high] - along[low]);
        return (low + within) * 360.0 / FINE;
    }

    /** The middle of a step. */
    Point2D at(double step) {
        return onRing(angle(step));
    }

    /** Which way is ahead at that step, in degrees clockwise from the right. */
    double heading(double step) {
        Point2D here = at(step - 0.05), next = at(step + 0.05);
        return Math.toDegrees(Math.atan2(next.getY() - here.getY(), next.getX() - here.getX()));
    }

    /** How large something at that step is, next to one half way round. */
    double depth(double step) {
        return 1 + 0.20 * (at(step).getY() - cy) / ry;
    }

    /** How large a step is half way round. */
    double size() {
        return margin * 1.36;
    }

    int steps() {
        return steps;
    }

    double centreX() {
        return cx;
    }

    double centreY() {
        return cy;
    }

    double radiusX() {
        return rx;
    }

    double radiusY() {
        return ry;
    }

    /** The room left inside the ring. */
    Rectangle2D inside() {
        double w = (rx - margin) * 1.56, h = (ry - margin) * 1.40;
        return new Rectangle2D(cx - w / 2, cy - h / 2, w, h);
    }
}
