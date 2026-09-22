package it.polimi.ingsw.event.lobby.serverToClient;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * Event to join a lobby.
 *
 * @param nickname The userID of the user joining the lobby
 * @param lobbyID  The ID of the lobby to join
 * @author Vittorio Sironi
 */
public record LobbyJoined(
        String nickname,
        String lobbyID
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;
}
