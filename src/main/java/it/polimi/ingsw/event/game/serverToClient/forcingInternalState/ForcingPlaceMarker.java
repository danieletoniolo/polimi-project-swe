package it.polimi.ingsw.event.game.serverToClient.forcingInternalState;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This record represents the forcing place marker event.
 * @param nickname The nickname of the player that is forced to place a marker.
 * @author Vittorio Sironi
 */
public record ForcingPlaceMarker(
    String nickname
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
