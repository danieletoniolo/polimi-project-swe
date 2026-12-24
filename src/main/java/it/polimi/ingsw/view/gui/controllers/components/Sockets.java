package it.polimi.ingsw.view.gui.controllers.components;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;

import java.util.List;

/**
 * Where on a module its goods, crew and charges sit, and what is behind them.
 * <p>
 * The art has a place for each of them — a crate has its hold, a charge its cell — so they go where
 * it says. It is also as bright as they are: white suits on white glass, a crate as big as its
 * hold, green cells over printed green cells. So a place that is taken goes dark first, and what
 * stands in it is a little larger than the place.
 * Places are fractions of the tile as printed, before it was turned.
 */
final class Sockets {
    static final List<Point2D> ONE = List.of(new Point2D(0.50, 0.50));

    static final List<Point2D> CREW = List.of(new Point2D(0.365, 0.50), new Point2D(0.635, 0.50));

    private static final List<Point2D> TWO_HOLDS = List.of(new Point2D(0.50, 0.32), new Point2D(0.50, 0.68));

    private static final List<Point2D> THREE_HOLDS = List.of(new Point2D(0.33, 0.50), new Point2D(0.69, 0.31), new Point2D(0.69, 0.69));

    private static final List<Point2D> TWO_CELLS = List.of(new Point2D(0.39, 0.50), new Point2D(0.61, 0.50));

    private static final List<Point2D> THREE_CELLS = List.of(new Point2D(0.285, 0.50), new Point2D(0.50, 0.50), new Point2D(0.715, 0.50));

    /** The cabin's window with somebody at home. */
    static final Back WINDOW = new Back(0.56, 0.56, 1, new RadialGradient(0, 0, 0.5, 0.42, 0.62, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#3D6FB5")), new Stop(0.6, Color.web("#16305F")), new Stop(1, Color.web("#081028"))), Color.web("#8FDCFF", 0.8));

    /** A hold with a crate in it. */
    static final Back HOLD = new Back(0.35, 0.35, 0.2, Color.web("#0A0E22", 0.88), null);

    /** The bay the cells stand in, wide enough to hide the ones printed there. */
    private static final Back TWO_BAY = new Back(0.42, 0.54, 0.1, Color.web("#0C1226"), Color.web("#46E05A", 0.55));

    private static final Back THREE_BAY = new Back(0.61, 0.54, 0.1, Color.web("#0C1226"), Color.web("#46E05A", 0.55));

    /**
     * What is behind the tokens.
     *
     * @param width  how much of the tile it takes across
     * @param height how much down
     * @param round  how round its corners are, from square to a circle
     * @param fill   what it is filled with
     * @param edge   its edge, or nothing
     */
    record Back(double width, double height, double round, Paint fill, Paint edge) {
    }

    private Sockets() {
    }

    static List<Point2D> holds(int capacity) {
        return capacity >= 3 ? THREE_HOLDS : capacity == 2 ? TWO_HOLDS : ONE;
    }

    static List<Point2D> cells(int capacity) {
        return capacity >= 3 ? THREE_CELLS : TWO_CELLS;
    }

    static Back bay(int capacity) {
        return capacity >= 3 ? THREE_BAY : TWO_BAY;
    }

    /**
     * Puts one token in each place, in order, for as long as there are both.
     *
     * @param pane     what covers the tile
     * @param tile     the tile, which is square but may be shown in a space that is not
     * @param back     what goes behind the tokens
     * @param each     whether every token has one of its own, or they share one in the middle
     * @param tokens   what to put there
     * @param places   where, on the tile as printed
     * @param share    how much of the tile's width a token takes
     * @param quarters how many quarter turns clockwise the tile has had; the tokens stay upright
     */
    static void fill(Pane pane, ImageView tile, Back back, boolean each, List<Image> tokens, List<Point2D> places, double share, int quarters) {
        NumberBinding size = Bindings.min(tile.fitWidthProperty(), tile.fitHeightProperty());
        NumberBinding left = tile.fitWidthProperty().subtract(size).divide(2);
        NumberBinding top = tile.fitHeightProperty().subtract(size).divide(2);
        List<Point2D> taken = places.stream().limit(tokens.size()).map(place -> turned(place, quarters)).toList();

        pane.getChildren().clear();
        for (Point2D place : each || taken.isEmpty() ? taken : ONE) {
            Rectangle behind = new Rectangle();
            behind.widthProperty().bind(size.multiply(back.width));
            behind.heightProperty().bind(size.multiply(back.height));
            behind.arcWidthProperty().bind(size.multiply(back.width * back.round));
            behind.arcHeightProperty().bind(size.multiply(back.height * back.round));
            behind.layoutXProperty().bind(left.add(size.multiply(place.getX() - back.width / 2)));
            behind.layoutYProperty().bind(top.add(size.multiply(place.getY() - back.height / 2)));
            behind.setFill(back.fill);
            behind.setStroke(back.edge);
            behind.setStrokeWidth(1.5);
            pane.getChildren().add(behind);
        }
        for (int i = 0; i < taken.size(); i++) {
            Point2D place = taken.get(i);
            ImageView token = new ImageView(tokens.get(i));
            token.setPreserveRatio(true);
            token.setSmooth(true);
            token.fitWidthProperty().bind(size.multiply(share));
            token.layoutXProperty().bind(left.add(size.multiply(place.getX() - share / 2)));
            token.layoutYProperty().bind(top.add(size.multiply(place.getY() - share / 2)));
            pane.getChildren().add(token);
        }
    }

    private static Point2D turned(Point2D place, int quarters) {
        for (int turn = 0; turn < Math.floorMod(quarters, 4); turn++) {
            place = new Point2D(1 - place.getY(), place.getX());
        }
        return place;
    }

    /** Fades the first token still at full strength: it has been picked to be spent. */
    static void spendOne(Pane pane) {
        for (Node node : pane.getChildren()) {
            if (node instanceof ImageView && node.getOpacity() == 1.0) {
                node.setOpacity(0.3);
                return;
            }
        }
    }

    /** Brings them all back. */
    static void unspend(Pane pane) {
        pane.getChildren().forEach(node -> node.setOpacity(1.0));
    }
}
