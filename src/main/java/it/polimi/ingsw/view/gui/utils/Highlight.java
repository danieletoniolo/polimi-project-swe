package it.polimi.ingsw.view.gui.utils;

import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Effect;
import javafx.scene.effect.Glow;
import javafx.scene.paint.Color;

/**
 * The look of a piece of the ship you can click right now.
 * <p>
 * The same drop shadow and glow were built in five places, every time through a variable called
 * {@code redGlow} that was in turn blue, white, green and whatever a caller passed — which is what
 * happens when a thing is copied rather than named.
 *
 * @author Daniele Toniolo
 */
public final class Highlight {
    /** Wide enough to read around a tile, soft enough not to look like a border. */
    private static final double RADIUS = 22;
    private static final double SPREAD = 0.6;
    private static final double GLOW = 0.25;

    private Highlight() {
    }

    /**
     * @param colour what the piece should glow
     * @return the effect to put on it
     */
    public static Effect glow(Color colour) {
        DropShadow halo = new DropShadow();
        halo.setColor(colour);
        halo.setRadius(RADIUS);
        halo.setSpread(SPREAD);

        Glow glow = new Glow(GLOW);
        glow.setInput(halo);
        return glow;
    }
}
