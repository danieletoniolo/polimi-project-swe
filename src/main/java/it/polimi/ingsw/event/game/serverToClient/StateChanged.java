package it.polimi.ingsw.event.game.serverToClient;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Represents an event that notifies a change in the state of the game or system.
 * This record encapsulates the new state that has been reached.
 *
 * @param newState The identifier of the new state after the change has occurred.
 * @author Vittorio Sironi
 */
public record StateChanged(
    Integer newState
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
