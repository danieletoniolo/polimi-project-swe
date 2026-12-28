package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Picture;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Checks that every colour has its trucker, and its shuttle for every way it can be going.
 *
 * @author Daniele Toniolo
 */
class PlayersTest {
    @ParameterizedTest
    @EnumSource(MarkerView.class)
    @DisplayName("A colour has its face and its shuttle all the way round, as large as the game thinks")
    void everyPictureIsThere(MarkerView marker) throws IOException {
        assertEquals(Picture.TRUCKER, height(Players.facePath(marker)));
        for (int way = 0; way < Players.WAYS; way++) {
            assertEquals(Picture.SHUTTLE, height(Players.shuttlePath(marker, way)));
        }
    }

    @Test
    @DisplayName("The picture is the nearest to where the shuttle is going, whichever way it is counted")
    void theNearestWay() {
        assertEquals(0, Players.way(0));
        assertEquals(0, Players.way(359));
        assertEquals(0, Players.way(-7));
        assertEquals(6, Players.way(90));
        assertEquals(18, Players.way(-90));
        assertEquals(18, Players.way(270));
        assertEquals(1, Players.way(8));
    }

    private static int height(String path) throws IOException {
        try (InputStream in = PlayersTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "No picture at " + path);
            return ImageIO.read(in).getHeight();
        }
    }
}
