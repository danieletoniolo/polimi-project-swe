package it.polimi.ingsw.view.gui.controllers.board;

import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javafx.geometry.Point2D;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the route against its picture: the ring is drawn elsewhere, and what goes round it has to be on it.
 *
 * @author Daniele Toniolo
 */
class TrackTest {
    /** Where the outer rim is, out from the middle of the road. */
    private static final double RIM = 0.146;

    /** How far up the picture its top is from there: it stands higher than the road. */
    private static final double RAISED = 0.025;

    @ParameterizedTest
    @EnumSource(LevelView.class)
    @DisplayName("Every step has its arrow in the picture, dark glass between two bright rims")
    void theRoadIsWhereItIsDrawn(LevelView level) throws IOException {
        int steps = new BoardView(level, 4).getStepsForALap();
        BufferedImage picture = picture(steps);
        assertEquals(Track.WIDTH, picture.getWidth());
        assertEquals(Track.HEIGHT, picture.getHeight());

        Track track = new Track(steps, Track.WIDTH, Track.HEIGHT);
        for (int step = 0; step < steps; step++) {
            double[][] arrow = track.arrow(step);
            // Half way from the notch to the tip.
            Point2D glass = new Point2D((arrow[0][2] + arrow[0][5]) / 2, (arrow[1][2] + arrow[1][5]) / 2);
            assertTrue(light(picture, glass) < 60, "step " + step + ": no glass where the arrow is, " + light(picture, glass));
            Point2D rim = track.at(step, RIM).subtract(0, RAISED * Track.WIDTH / 2.41 * track.depth(step));
            assertTrue(light(picture, rim) > 110, "step " + step + ": no rim outside it, " + light(picture, rim));
        }
    }

    @ParameterizedTest
    @EnumSource(LevelView.class)
    @DisplayName("The ring stays whole, and in the middle, whatever the shape of its room")
    void theRingFits(LevelView level) {
        int steps = new BoardView(level, 4).getStepsForALap();
        for (double[] room : new double[][]{{356, 252}, {600, 252}, {356, 700}}) {
            Track track = new Track(steps, room[0], room[1]);
            assertTrue(track.picture().getMinX() >= -1e-9 && track.picture().getMinY() >= -1e-9);
            assertTrue(track.picture().getMaxX() <= room[0] + 1e-9 && track.picture().getMaxY() <= room[1] + 1e-9);
            assertTrue(track.picture().contains(track.inside()));
            for (int step = 0; step < steps; step++) {
                assertTrue(track.picture().contains(track.at(step)));
            }
        }
    }

    private static double light(BufferedImage picture, Point2D at) {
        int argb = picture.getRGB((int) at.getX(), (int) at.getY());
        return 0.2126 * (argb >> 16 & 255) + 0.7152 * (argb >> 8 & 255) + 0.0722 * (argb & 255);
    }

    private static BufferedImage picture(int steps) throws IOException {
        String path = "/image/route/" + steps + ".png";
        try (InputStream in = TrackTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "No picture at " + path);
            return ImageIO.read(in);
        }
    }
}
