package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This event is used when a player has to remove their marker from the board.
 * @param nickname The nickname of the player that has to remove the marker.
 * @author Vittorio Sironi
 */
public record RemoveMarker(
    String nickname
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
