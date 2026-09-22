package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Represents a phase in the combat zone of the game.
 * @param phaseNumber the number of the phase
 *                    0, 1, 2
 * @author Vittorio Sironi
 */
public record CombatZonePhase(
        int phaseNumber
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
