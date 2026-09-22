package it.polimi.ingsw.event.lobby.serverToClient;

import it.polimi.ingsw.event.type.Event;
import java.io.Serializable;

/**
 * Represents an event signaling the start of the game.
 *
 * This event is typically sent once all necessary players have set ready in the lobby.
 * It serves to notify relevant components or clients that the game has officially begun.
 *
 * @param startingTime  The time at which the game is set to start, formatted as a string
 * @param timerDuration The duration of the timer for the game, in milliseconds
 * @author Vittorio Sironi
 */
public record StartingGame(
        String startingTime,
        int timerDuration
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
