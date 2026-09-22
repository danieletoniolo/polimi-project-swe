package it.polimi.ingsw.event.lobby.serverToClient;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Event to leave a lobby.
 *
 * @param nickname userID of the user leaving the lobby
 * @param lobbyID  The lobbyID is the lobbyID of the lobby the user is leaving.
 * @author Vittorio Sironi
 */
public record LobbyLeft(
        String nickname,
        String lobbyID
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;
}
