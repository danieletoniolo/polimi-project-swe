package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;
import java.io.Serializable;

/**
 * Use when a player receives coins.
 * @param nickname is the userID of the player who receives the coins.
 * @param coins    The number of coins received by the player.
 * @author Vittorio Sironi
 */
public record UpdateCoins(
        String nickname,
        int coins
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
