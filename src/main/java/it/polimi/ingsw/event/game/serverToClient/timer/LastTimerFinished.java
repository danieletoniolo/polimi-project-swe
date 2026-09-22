package it.polimi.ingsw.event.game.serverToClient.timer;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This event is sent when the last timer finishes.
 * It is used to notify the clients that the game has ended.
 * @author Daniele Toniolo
 */
public record LastTimerFinished(

) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
