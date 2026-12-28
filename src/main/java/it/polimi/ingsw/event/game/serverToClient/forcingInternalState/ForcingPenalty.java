package it.polimi.ingsw.event.game.serverToClient.forcingInternalState;

import it.polimi.ingsw.event.type.Event;
import java.io.Serializable;

/**
 * This record represents the minimum player for the combat zone state.
 * @param nickname The userID of the player that is the minimum player.
 * @param penaltyType The type of penalty that the player will receive.
 *                    0 crew penalty, 1 for goods penalty, 2 for batteries penalty, 3 for hit penalty.
 * @param owed How many crew members, goods or batteries the player has to give up; 0 for a hit.
 * @author Vittorio Sironi
 */

public record ForcingPenalty(
        String nickname,
        int penaltyType,
        int owed
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /** A penalty that is not paid in anything: a hit. */
    public ForcingPenalty(String nickname, int penaltyType) {
        this(nickname, penaltyType, 0);
    }
}
