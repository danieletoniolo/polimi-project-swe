package it.polimi.ingsw.view.gui;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.polimi.ingsw.view.gui.utils.Picture;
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
    private static final double EDGE = 0.02;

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
    @DisplayName("Every module is drawn, with the pipes the rules give it on each side")
    void pipesAreTheOnesInTheRules() throws IOException {
        List<Executable> checks = new ArrayList<>();
        try (InputStream in = TileArtTest.class.getResourceAsStream("/json/Tiles.json")) {
            for (JsonNode module : new ObjectMapper().readTree(in)) {
                checks.add(() -> {
                    BufferedImage image = picture(module.get("ID").asText());
                    for (int side = 0; side < SIDES.length; side++) {
                        assertEquals(module.get("connectors").get(side).asText(), pipes(image, side),
                                module.get("type").asText() + " " + module.get("ID") + ", " + SIDES[side]);
                    }
                });
            }
        }
        assertEquals(156, checks.size());
        assertAll(checks);
    }

    @Test
    @DisplayName("A tile nobody has turned is drawn too")
    void covered() throws IOException {
        picture("covered");
    }
}
