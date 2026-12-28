package it.polimi.ingsw.view.gui.controllers.components;

import it.polimi.ingsw.view.gui.utils.Picture;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * What a module carries: crates in their holds, charges in their cells, truckers in their seats.
 * <p>
 * Each of them was drawn where it goes, on the module and with the same light, and is kept as a
 * layer as large as the tile with nothing else on it: the crate, its straps, the shadow it casts.
 * So nothing here says where things go. {@code tools/art/cards/tiles.py} draws them and gives them
 * these names.
 *
 * @author Daniele Toniolo
 */
public final class Load {
    private static final String LAYERS = "/image/components/load/";

    private Load() {
    }

    /** How many quarters a module was turned clockwise, from none to three. */
    static int quarters(ComponentView module) {
        return Math.floorMod(module.getClockWise(), 4);
    }

    /** @return a layer for each crate, each in the place it has in the hold */
    public static List<String> crates(StorageView hold) {
        GoodView[] goods = hold.getGoods();
        String kind = (hold.isDangerous() ? "dangerous" : "storage") + hold.getCapacity();
        List<String> layers = new ArrayList<>();
        for (int place = 0; place < Math.min(goods.length, hold.getCapacity()); place++) {
            if (goods[place] != null) {
                layers.add(LAYERS + kind + "-" + place + "-" + goods[place].name().toLowerCase(Locale.ROOT) + "-" + quarters(hold) + ".png");
            }
        }
        return layers;
    }

    /** @return a layer for each charge left; a spent cell is part of the module */
    public static List<String> charges(BatteryView battery) {
        return IntStream.range(0, battery.getNumberOfBatteries())
                .mapToObj(place -> LAYERS + "battery" + battery.getMaximumBatteries() + "-" + place + "-" + quarters(battery) + ".png")
                .toList();
    }

    /** @return a layer for each of the crew; the seats swing, so they are upright however the cabin is turned */
    public static List<String> crew(CabinView cabin) {
        return IntStream.range(0, cabin.getCrewNumber())
                .mapToObj(seat -> LAYERS + switch (cabin.getCrewType()) {
                    case BROWALIEN -> "brownAlien";
                    case PURPLEALIEN -> "purpleAlien";
                    default -> "human-" + seat;
                } + ".png")
                .toList();
    }

    /**
     * Loads a module, in place of what it carried.
     *
     * @param pane   what is laid over the tile
     * @param tile   the tile
     * @param layers what to lay on it
     */
    static void fill(Pane pane, ImageView tile, List<String> layers) {
        // The tile is a square in the middle of whatever room it was given.
        NumberBinding side = Bindings.min(tile.fitWidthProperty(), tile.fitHeightProperty());
        pane.getChildren().clear();
        for (String layer : layers) {
            ImageView view = new ImageView();
            view.setPreserveRatio(true);
            view.setSmooth(true);
            view.fitWidthProperty().bind(side);
            view.fitHeightProperty().bind(side);
            view.layoutXProperty().bind(tile.fitWidthProperty().subtract(side).divide(2));
            view.layoutYProperty().bind(tile.fitHeightProperty().subtract(side).divide(2));
            new Picture(view, Picture.MODULE).show(layer);
            pane.getChildren().add(view);
        }
    }

    /**
     * Fades the last of them still at full strength: it has been picked to be spent. The last, because
     * places are filled from the first, so it is the one that will not be there afterwards.
     */
    static void spendOne(Pane pane) {
        for (Node node : pane.getChildren().reversed()) {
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
