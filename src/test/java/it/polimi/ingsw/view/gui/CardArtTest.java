package it.polimi.ingsw.view.gui;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
 * Checks that the deck has a picture for every card in it.
 * <p>
 * The pictures are drawn by {@code tools/art/cards/deck.py}, which needs a Mac and so cannot run
 * in continuous integration. A card added to the deck and not drawn would otherwise be found out
 * by whoever turned it over.
 *
 * @author Daniele Toniolo
 */
class CardArtTest {
    private static BufferedImage picture(String path) throws IOException {
        try (InputStream in = CardArtTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "No picture at " + path);
            BufferedImage image = ImageIO.read(in);
            assertNotNull(image, path + " is not a picture");
            return image;
        }
    }

    @Test
    @DisplayName("Every card is drawn in both languages, and so are the two backs, all of one size")
    void everyCardIsDrawn() throws IOException {
        List<String> paths = new ArrayList<>(List.of("/image/card/covered_1.jpg", "/image/card/covered_2.jpg"));
        try (InputStream in = CardArtTest.class.getResourceAsStream("/json/Cards.json")) {
            for (JsonNode card : new ObjectMapper().readTree(in)) {
                paths.add("/image/card/it/" + card.get("ID").asInt() + ".jpg");
                paths.add("/image/card/en/" + card.get("ID").asInt() + ".jpg");
            }
        }
        assertTrue(paths.size() > 2, "The deck has cards in it");

        assertAll(paths.stream().map(path -> () -> {
            BufferedImage image = picture(path);
            assertEquals("720x1104", image.getWidth() + "x" + image.getHeight(), path);
        }));
    }
}
