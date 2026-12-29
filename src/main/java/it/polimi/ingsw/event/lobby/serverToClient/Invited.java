package it.polimi.ingsw.event.lobby.serverToClient;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Tells whoever came in with an invitation which game it was for, before anything else: once they
 * have a name they go and sit there, instead of looking for it in the list.
 *
 * @param lobbyID the game they were invited to
 * @author Daniele Toniolo
 */
public record Invited(
        String lobbyID
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
