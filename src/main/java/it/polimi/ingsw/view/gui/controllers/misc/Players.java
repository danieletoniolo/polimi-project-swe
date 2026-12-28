package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.gui.utils.Picture;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import java.util.Locale;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Who a colour is: the trucker that says whose something is, and the shuttle that goes where they go.
 *
 * @author Daniele Toniolo
 */
public final class Players {
    /** How many ways a shuttle is drawn, all the way round: the light on it stays where it is. */
    public static final int WAYS = 24;

    private static final double APART = 360.0 / WAYS;

    /** Standing still, with its nose towards who is looking. */
    private static final double PARKED = 45;

    private Players() {
    }

    /**
     * The trucker of a colour, to say who something belongs to.
     *
     * @param marker the colour
     * @param size   how wide
     */
    public static ImageView face(MarkerView marker, double size) {
        return show(facePath(marker), Picture.TRUCKER, size);
    }

    /**
     * The shuttle of a colour, parked, to say who got to a place.
     *
     * @param marker the colour
     * @param size   how wide
     */
    public static ImageView shuttle(MarkerView marker, double size) {
        return show(shuttlePath(marker, way(PARKED)), Picture.SHUTTLE, size);
    }

    /**
     * Draws the shuttle of a colour on its way, with its middle where the canvas has its origin.
     *
     * @param g       what to draw it on
     * @param marker  the colour
     * @param heading which way it is going, in degrees clockwise from the right
     * @param size    how wide
     * @param pixels  how many pixels of the screen a unit of the canvas is
     */
    public static void drawShuttle(GraphicsContext g, MarkerView marker, double heading, double size, double pixels) {
        int way = way(heading);
        Image picture = Assets.image(shuttlePath(marker, way), Picture.SHUTTLE, size * pixels);
        // The nearest picture there is, turned by the little that is left: seen moving, it never jumps.
        double rest = Math.IEEEremainder(heading - way * APART, 360);
        g.save();
        g.rotate(rest);
        g.drawImage(picture, -size / 2, -size / 2, size, size);
        g.restore();
    }

    /** Which of the pictures is the nearest to a heading. */
    static int way(double heading) {
        return Math.floorMod((int) Math.round(heading / APART), WAYS);
    }

    static String facePath(MarkerView marker) {
        return "/image/players/" + marker.name().toLowerCase(Locale.ROOT) + ".png";
    }

    static String shuttlePath(MarkerView marker, int way) {
        return "/image/players/" + marker.name().toLowerCase(Locale.ROOT) + "-" + way + ".png";
    }

    private static ImageView show(String path, int full, double size) {
        ImageView view = PlayerPlate.icon((Image) null, size);
        new Picture(view, full).show(path);
        return view;
    }
}
