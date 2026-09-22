package it.polimi.ingsw.event.game.serverToClient.spaceship;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Event to set the strength of the engine on the spaceship.
 * It is sent only to the client who has to set the strength of the engine in the view
 * @param singleEnginesStrength the strength of the single engines
 * @param maxEnginesStrength    the maximum strength of the engineù
 * @author Vittorio Sironi
 */
public record SetEngineStrength(
        String nickname,
        int singleEnginesStrength,
        int maxEnginesStrength
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}