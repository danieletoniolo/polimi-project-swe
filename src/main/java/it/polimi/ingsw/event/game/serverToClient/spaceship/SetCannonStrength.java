package it.polimi.ingsw.event.game.serverToClient.spaceship;


import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Event to set the strength of the cannons on the spaceship.
 * @param singleCannonsStrength the strength of the single cannons
 * @param maxCannonsStrength    the maximum strength of the cannons
 * @author Vittorio Sironi
 */
public record SetCannonStrength(
        String nickname,
        float singleCannonsStrength,
        float maxCannonsStrength
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
