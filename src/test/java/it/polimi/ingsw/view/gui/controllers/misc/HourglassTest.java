package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Picture;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the hourglass against its pictures: the sand has to go down in them, and only down.
 *
 * @author Daniele Toniolo
 */
class HourglassTest {
    @Test
    @DisplayName("There is a picture for each amount of sand, and none left over")
    void everyPictureIsThere() throws IOException {
        for (int i = 0; i < Hourglass.SANDS; i++) {
            assertEquals(Picture.GLASS, picture(i).getHeight(), "picture " + i);
        }
        assertNull(HourglassTest.class.getResource(Hourglass.path(Hourglass.SANDS)));
    }

    @Test
    @DisplayName("The sand leaves the top and fills the bottom")
    void theSandRuns() throws IOException {
        int before = Integer.MAX_VALUE, fallen = -1;
        for (int i = 0; i < Hourglass.SANDS; i += 6) {
            int above = sand(picture(i), 0.22, 0.46), below = sand(picture(i), 0.54, 0.84);
            assertTrue(above < before, "picture " + i + ": as much sand on top as before");
            assertTrue(below > fallen, "picture " + i + ": no more sand at the bottom than before");
            assertTrue(i > 0 || below == 0, "it starts with sand at the bottom");
            before = above;
            fallen = below;
        }
        assertEquals(0, before, "some sand never goes through");
    }

    /** How much of the glass is the colour of sand, in the light or in the shade, between two heights and well inside the pipes. */
    private static int sand(BufferedImage picture, double from, double to) {
        int found = 0;
        for (int y = (int) (from * picture.getHeight()); y < to * picture.getHeight(); y++) {
            for (int x = (int) (0.30 * picture.getWidth()); x < 0.70 * picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int red = argb >> 16 & 255, blue = argb & 255;
                if (red > 140 && red > 2 * blue) {
                    found++;
                }
            }
        }
        return found;
    }

    private static BufferedImage picture(int i) throws IOException {
        try (InputStream in = HourglassTest.class.getResourceAsStream(Hourglass.path(i))) {
            assertNotNull(in, "No picture at " + Hourglass.path(i));
            return ImageIO.read(in);
        }
    }
}
