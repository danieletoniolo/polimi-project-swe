package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This class represents the event of a player playing a card.
 * It contains the nickname of the player who played the card.
 *
 * @param nickname The nickname of the player who played the card.ù
 * @author Vittorio Sironi
 */
public record CardPlayed(
        String nickname
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
