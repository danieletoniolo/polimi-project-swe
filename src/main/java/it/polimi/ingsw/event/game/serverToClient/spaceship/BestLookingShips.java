package it.polimi.ingsw.event.game.serverToClient.spaceship;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;
import java.util.List;

/**
 * This class represents the best looking ships in the game.
 * @param nicknames The list of users' nicknames with the best looking ships
 * @author Vittorio Sironi
 */
public record BestLookingShips(
        List<String> nicknames
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
