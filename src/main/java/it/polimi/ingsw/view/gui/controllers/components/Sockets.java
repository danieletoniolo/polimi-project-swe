package it.polimi.ingsw.view.gui.controllers.components;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.geometry.Point2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.util.List;

/**
 * Where on a module its goods, crew and charges sit.
 * <p>
 * They were lined up across the middle of the tile, over whatever was painted there. The art has a
 * place for each of them — a crate has its hold, a charge its cell — so they go where it says.
 * Places are fractions of the tile as printed, before it was turned.
 */
final class Sockets {
    static final List<Point2D> ONE = List.of(new Point2D(0.50, 0.50));

    static final List<Point2D> CREW = List.of(new Point2D(0.35, 0.51), new Point2D(0.65, 0.51));

    private static final List<Point2D> TWO_HOLDS = List.of(new Point2D(0.50, 0.31), new Point2D(0.50, 0.69));

    private static final List<Point2D> THREE_HOLDS = List.of(new Point2D(0.33, 0.50), new Point2D(0.69, 0.31), new Point2D(0.69, 0.69));

    private static final List<Point2D> TWO_CELLS = List.of(new Point2D(0.40, 0.50), new Point2D(0.605, 0.50));

    private static final List<Point2D> THREE_CELLS = List.of(new Point2D(0.29, 0.50), new Point2D(0.50, 0.50), new Point2D(0.71, 0.50));

    private Sockets() {
    }

    static List<Point2D> holds(int capacity) {
        return capacity >= 3 ? THREE_HOLDS : capacity == 2 ? TWO_HOLDS : ONE;
    }

    static List<Point2D> cells(int capacity) {
        return capacity >= 3 ? THREE_CELLS : TWO_CELLS;
    }

    /**
     * Puts one token in each place, in order, for as long as there are both.
     *
     * @param pane     what covers the tile
     * @param tile     the tile, which is square but may be shown in a space that is not
     * @param tokens   what to put there
     * @param places   where, on the tile as printed
     * @param share    how much of the tile's width a token takes
     * @param quarters how many quarter turns clockwise the tile has had; the tokens stay upright
     */
    static void fill(Pane pane, ImageView tile, List<Image> tokens, List<Point2D> places, double share, int quarters) {
        NumberBinding size = Bindings.min(tile.fitWidthProperty(), tile.fitHeightProperty());
        NumberBinding left = tile.fitWidthProperty().subtract(size).divide(2);
        NumberBinding top = tile.fitHeightProperty().subtract(size).divide(2);
        pane.getChildren().clear();
        for (int i = 0; i < tokens.size() && i < places.size(); i++) {
            Point2D place = places.get(i);
            for (int turn = 0; turn < Math.floorMod(quarters, 4); turn++) {
                place = new Point2D(1 - place.getY(), place.getX());
            }
            ImageView token = new ImageView(tokens.get(i));
            token.setPreserveRatio(true);
            token.setSmooth(true);
            token.fitWidthProperty().bind(size.multiply(share));
            token.layoutXProperty().bind(left.add(size.multiply(place.getX() - share / 2)));
            token.layoutYProperty().bind(top.add(size.multiply(place.getY() - share / 2)));
            pane.getChildren().add(token);
        }
    }
}
