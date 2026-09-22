package it.polimi.ingsw.event.game.serverToClient.player;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Use when a player defeats an enemy.
 * @param nickname    is the userID of the player that has defeated the enemy
 * @param enemyDefeat is true if the player has defeated an enemy, false if the player has less power than it is required, null if it has the same power as required
 * @author Vittorio Sironi
 */
public record EnemyDefeat(
        String nickname,
        Boolean enemyDefeat
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
