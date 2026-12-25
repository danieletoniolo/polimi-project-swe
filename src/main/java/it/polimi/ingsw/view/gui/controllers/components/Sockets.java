package it.polimi.ingsw.view.gui.controllers.components;

import it.polimi.ingsw.view.gui.utils.Picture;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.util.List;

/**
 * Where on a module its goods, crew and charges sit.
 * <p>
 * A module is drawn empty, with a place for each of them: a crate has its hold, a charge its cell,
 * and a trucker a seat behind the glass. These are those places, as fractions of the tile before it
 * was turned, and they follow {@code tools/art/cards/scenes/tile.metal}.
 */
final class Sockets {
    static final List<Point2D> ONE = List.of(new Point2D(0.50, 0.50));

    static final List<Point2D> CREW = List.of(new Point2D(0.365, 0.50), new Point2D(0.635, 0.50));

    private static final List<Point2D> TWO_HOLDS = List.of(new Point2D(0.50, 0.315), new Point2D(0.50, 0.685));

    private static final List<Point2D> THREE_HOLDS = List.of(new Point2D(0.3225, 0.50), new Point2D(0.6825, 0.3175), new Point2D(0.6825, 0.6825));

    private static final List<Point2D> TWO_CELLS = List.of(new Point2D(0.3925, 0.50), new Point2D(0.6075, 0.50));

    private static final List<Point2D> THREE_CELLS = List.of(new Point2D(0.285, 0.50), new Point2D(0.50, 0.50), new Point2D(0.715, 0.50));

    private Sockets() {
    }

    static List<Point2D> holds(int capacity) {
        return capacity >= 3 ? THREE_HOLDS : capacity == 2 ? TWO_HOLDS : ONE;
    }

    static List<Point2D> cells(int capacity) {
        return capacity >= 3 ? THREE_CELLS : TWO_CELLS;
    }

    /**
     * Puts tokens on a module, replacing the ones there were.
     *
     * @param pane     what is laid over the tile
     * @param tile     the tile
     * @param tokens   the pictures of the tokens
     * @param places   where they go; there may be more places than tokens
     * @param share    how much of the tile a token takes
     * @param quarters how many quarters the places are turned by, when the pane does not turn itself
     */
    static void fill(Pane pane, ImageView tile, List<String> tokens, List<Point2D> places, double share, int quarters) {
        NumberBinding size = Bindings.min(tile.fitWidthProperty(), tile.fitHeightProperty());
        NumberBinding left = tile.fitWidthProperty().subtract(size).divide(2);
        NumberBinding top = tile.fitHeightProperty().subtract(size).divide(2);
        pane.getChildren().clear();
        for (int i = 0; i < Math.min(tokens.size(), places.size()); i++) {
            Point2D place = turned(places.get(i), quarters);
            ImageView token = new ImageView();
            token.setPreserveRatio(true);
            token.setSmooth(true);
            token.fitWidthProperty().bind(size.multiply(share));
            token.fitHeightProperty().bind(size.multiply(share));
            token.layoutXProperty().bind(left.add(size.multiply(place.getX() - share / 2)));
            token.layoutYProperty().bind(top.add(size.multiply(place.getY() - share / 2)));
            new Picture(token, Picture.TOKEN).show(tokens.get(i));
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
            if (node.getOpacity() == 1.0) {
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
