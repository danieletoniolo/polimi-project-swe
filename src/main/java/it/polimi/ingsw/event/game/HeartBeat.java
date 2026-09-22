package it.polimi.ingsw.event.game;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This is the {@link Event} is used to check if the client is still connected to the server.
 * The {@link it.polimi.ingsw.network.Connection} manage the heart beat, so the view doesn't need to
 * @author Vittorio Sironi
 */
public record HeartBeat(

) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
