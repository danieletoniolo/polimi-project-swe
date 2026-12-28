package it.polimi.ingsw.view.gui.controllers.components;

import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that whoever fades when picked is the one who then goes.
 *
 * @author Daniele Toniolo
 */
class LoadTest {
    private static List<String> crew(int aboard) {
        CabinView cabin = new CabinView(0, new int[4], 0);
        cabin.setCrewNumber(aboard);
        return Load.crew(cabin);
    }

    private static List<String> charges(int left) {
        BatteryView battery = new BatteryView(0, new int[4], 0, 3);
        battery.setNumberOfBatteries(left);
        return Load.charges(battery);
    }

    /** Picks them one at a time, and compares what is still at full strength with what will be left. */
    private static void picked(int most, IntFunction<List<String>> layers) {
        List<String> all = layers.apply(most);
        Pane pane = new Pane(all.stream().map(_ -> new Region()).toArray(Node[]::new));
        for (int left = most - 1; left >= 0; left--) {
            Load.spendOne(pane);
            List<String> standing = IntStream.range(0, most).filter(i -> pane.getChildren().get(i).getOpacity() == 1).mapToObj(all::get).toList();
            assertEquals(layers.apply(left), standing);
        }
        Load.unspend(pane);
        assertEquals(most, pane.getChildren().stream().filter(node -> node.getOpacity() == 1).count());
    }

    @Test
    @DisplayName("Whoever is picked in a cabin is the one who leaves it")
    void crewPicked() {
        picked(2, LoadTest::crew);
    }

    @Test
    @DisplayName("The charge picked in a battery is the one that is spent")
    void chargePicked() {
        picked(3, LoadTest::charges);
    }
}
