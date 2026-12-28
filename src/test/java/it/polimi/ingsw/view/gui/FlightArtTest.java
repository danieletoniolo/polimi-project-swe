package it.polimi.ingsw.view.gui;

import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the meteors have all the pictures of their film, from every side they can come from.
 * <p>
 * Their names are put together while the game runs, so a missing one would only be found by the player
 * a meteor was flying at.
 *
 * @author Daniele Toniolo
 */
class FlightArtTest {
    private static final int PICTURES = 8;

    /** How far from the middle of the picture the rock is, on the side it is going to. */
    private static final double AHEAD = 1.22 / 6;

    @ParameterizedTest
    @EnumSource(HitDirectionView.class)
    @DisplayName("A meteor has every picture of its film, with the rock ahead of the fire")
    void everyPictureIsThere(HitDirectionView side) throws IOException {
        for (String rock : new String[]{"meteorSmall", "meteorLarge"}) {
            for (int i = 0; i < PICTURES; i++) {
                String path = "/image/flight/" + rock + "-" + side.name().toLowerCase(Locale.ROOT) + "-" + i + ".png";
                try (InputStream in = FlightArtTest.class.getResourceAsStream(path)) {
                    assertNotNull(in, "No picture at " + path);
                    BufferedImage image = ImageIO.read(in);
                    assertEquals(image.getWidth(), image.getHeight(), path);
                    double across = side == HitDirectionView.WEST ? AHEAD : side == HitDirectionView.EAST ? -AHEAD : 0;
                    double down = side == HitDirectionView.NORTH ? AHEAD : side == HitDirectionView.SOUTH ? -AHEAD : 0;
                    assertTrue(opaque(image, 0.5 + across, 0.5 + down), path + ": no rock where it should be");
                    assertTrue(!opaque(image, 0.5 - across * 2.4, 0.5 - down * 2.4), path + ": something behind the fire");
                }
            }
        }
    }

    private static boolean opaque(BufferedImage image, double across, double down) {
        return image.getRGB((int) (across * image.getWidth()), (int) (down * image.getHeight())) >>> 24 > 200;
    }
}
