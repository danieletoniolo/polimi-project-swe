package it.polimi.ingsw.event.internal;

import it.polimi.ingsw.event.EventListener;
import it.polimi.ingsw.event.EventTransceiver;
import it.polimi.ingsw.event.receiver.CastEventReceiver;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.model.game.lobby.LobbyInfo;

import java.io.Serializable;

/**
 * Event that represents the end of a game.
 * This event is fired when a game session concludes and contains
 * information about the lobby that hosted the game.
 *
 * @param lobby the lobby information associated with the ended game
 * @author Vittorio Sironi
 */
public record EndGame(
    LobbyInfo lobby
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /**
     * Registers an event handler for EndGame events.
     * Creates a new CastEventReceiver to handle the event registration
     * and binds the provided listener to EndGame events.
     *
     * @param transceiver the event transceiver to register the handler with
     * @param listener the event listener that will handle EndGame events
     */
    public static void registerHandler(EventTransceiver transceiver, EventListener<EndGame> listener) {
        new CastEventReceiver<EndGame>(transceiver, EndGame.class).registerListener(listener);
    }
}
