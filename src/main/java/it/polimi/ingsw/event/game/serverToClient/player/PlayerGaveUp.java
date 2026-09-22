package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Event sent by the server to notify that a player has given up.
 * It contains the nickname of the player who gave up.
 *
 * @param nickname the nickname of the player who gave up
 * @author Vittorio Sironi
*/
public record PlayerGaveUp(
    String nickname
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
