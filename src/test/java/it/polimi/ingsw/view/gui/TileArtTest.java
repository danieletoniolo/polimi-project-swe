package it.polimi.ingsw.view.gui;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.polimi.ingsw.view.gui.controllers.components.Load;
import it.polimi.ingsw.view.gui.utils.Picture;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.crewmembers.CrewView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that every module has a picture, and that the picture tells the truth about its pipes.
 * <p>
 * A player builds by looking at them. One of the scans used before showed a side as closed where
 * the rules had a pipe, and there was no way to notice but to lose a piece of the ship.
 *
 * @author Daniele Toniolo
 */
class TileArtTest {
    /** The sides, in the order Tiles.json gives them. */
    private static final String[] SIDES = {"north", "west", "south", "east"};

    /** How far from the edge to look, where there is nothing but the end of a pipe. */
    private static final double EDGE = 0.01;

    /** How far the two outer pipes are from the middle one. */
    private static final double APART = 0.265;

    private static BufferedImage picture(String name) throws IOException {
        String path = "/image/components/" + name + ".png";
        try (InputStream in = TileArtTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "No picture at " + path);
            BufferedImage image = ImageIO.read(in);
            assertEquals(Picture.MODULE + "x" + Picture.MODULE, image.getWidth() + "x" + image.getHeight(), path);
            return image;
        }
    }

    private static boolean drawn(BufferedImage image, int side, double along) {
        double x = switch (side) {
            case 1 -> EDGE;
            case 3 -> 1 - EDGE;
            default -> along;
        };
        double y = switch (side) {
            case 0 -> EDGE;
            case 2 -> 1 - EDGE;
            default -> along;
        };
        return image.getRGB((int) (x * image.getWidth()), (int) (y * image.getHeight())) >>> 24 > 128;
    }

    private static String pipes(BufferedImage image, int side) {
        boolean middle = drawn(image, side, 0.5);
        boolean outer = drawn(image, side, 0.5 - APART) && drawn(image, side, 0.5 + APART);
        return middle && outer ? "TRIPLE" : outer ? "DOUBLE" : middle ? "SINGLE" : "EMPTY";
    }

    @Test
    @DisplayName("Every module is drawn each way it can be turned, with the pipes the rules give it on each side")
    void pipesAreTheOnesInTheRules() throws IOException {
        List<Executable> checks = new ArrayList<>();
        try (InputStream in = TileArtTest.class.getResourceAsStream("/json/Tiles.json")) {
            for (JsonNode module : new ObjectMapper().readTree(in)) {
                checks.add(() -> {
                    for (int turn = 0; turn < 4; turn++) {
                        BufferedImage image = picture(module.get("ID").asText() + "-" + turn);
                        for (int side = 0; side < SIDES.length; side++) {
                            // A quarter clockwise brings to the north what was to the west.
                            assertEquals(module.get("connectors").get((side + turn) % 4).asText(), pipes(image, side),
                                    module.get("type").asText() + " " + module.get("ID") + " turned " + turn + ", " + SIDES[side]);
                        }
                    }
                });
            }
        }
        assertEquals(156, checks.size());
        assertAll(checks);
    }

    /** Every way of loading a module, each way it can be turned. */
    private static List<String> loads() {
        List<String> layers = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            for (int cells = 2; cells <= 3; cells++) {
                BatteryView battery = new BatteryView(0, new int[4], turn, cells);
                battery.setNumberOfBatteries(cells);
                layers.addAll(Load.charges(battery));
            }
            for (GoodView good : GoodView.values()) {
                for (int hold = 0; hold < 4; hold++) {
                    StorageView storage = new StorageView(0, new int[4], turn, hold < 2, hold < 2 ? hold + 1 : hold);
                    for (int place = 0; place < storage.getCapacity(); place++) {
                        storage.addGood(good);
                    }
                    layers.addAll(Load.crates(storage));
                }
            }
        }
        for (CrewView who : CrewView.values()) {
            CabinView cabin = new CabinView(0, new int[4], 0);
            cabin.setCrewType(who);
            cabin.setCrewNumber(who == CrewView.HUMAN ? 2 : 1);
            layers.addAll(Load.crew(cabin));
        }
        return layers;
    }

    @Test
    @DisplayName("Whatever a module can carry is drawn in every place it can be")
    void loadsAreDrawn() {
        List<String> layers = loads();
        assertAll(layers.stream().map(layer -> () -> {
            try (InputStream in = TileArtTest.class.getResourceAsStream(layer)) {
                assertNotNull(in, "No picture at " + layer);
                BufferedImage image = ImageIO.read(in);
                assertEquals(Picture.MODULE + "x" + Picture.MODULE, image.getWidth() + "x" + image.getHeight(), layer);
                assertTrue(image.getRGB(0, 0) >>> 24 == 0, layer + " is not a layer: its corner is not clear");
            }
        }));
    }

    @Test
    @DisplayName("A tile nobody has turned is drawn too")
    void covered() throws IOException {
        picture("covered");
    }
}
