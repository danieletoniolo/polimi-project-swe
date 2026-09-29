package it.polimi.ingsw.event.game.serverToClient.status;

import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.utils.GameException;
import it.polimi.ingsw.utils.I18n;

import java.io.Serializable;
import java.util.List;

/**
 * Pota = expression used to convey surprise, resignation, enthusiasm, or agreement
 * Pota = "Panic Occurred, Try Again"
 * Pota = "Please, Observe This Anomaly"
 * Pota = "Problem? Oh, That's Awkward"
 * Event to send an error message to the client.
 * <p>
 * It used to carry a sentence written on the server, in English, which meant an Italian client
 * received English errors whatever it did. It now carries the code and whatever the sentence has
 * to name, and the client turns the two into words in its own language.
 *
 * @param userID    The user ID of the player who has done the request
 *                  We can put it in the event because this event will be sent only to the client who have made the request
 * @param eventType The type of the event that caused the error
 * @param error     What the server refused to do
 * @param args      Whatever the sentence has to name — a storage id, a player, a number
 * @author Vittorio Sironi
 */
public record Pota(
        String userID,
        Class<? extends Event> eventType,
        GameError error,
        List<String> args
) implements StatusEvent, Serializable  {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /**
     * @param userID    who asked
     * @param eventType what they asked
     * @param error     what was refused
     */
    public Pota(String userID, Class<? extends Event> eventType, GameError error) {
        this(userID, eventType, error, List.of());
    }

    /**
     * Builds the refusal from whatever the model threw.
     *
     * @param userID    who asked
     * @param eventType what they asked
     * @param thrown    what came back out
     */
    public Pota(String userID, Class<? extends Event> eventType, Throwable thrown) {
        this(userID, eventType,
                thrown instanceof GameException game ? game.error() : GameError.UNEXPECTED,
                thrown instanceof GameException game ? game.args()
                        : List.of(String.valueOf(thrown.getMessage())));
    }

    @Override
    public String get() {
        return "POTA";
    }

    @Override
    public String getUserID() {
        return userID;
    }

    /**
     * The sentence to show the player, in the language their client is set to.
     *
     * @return the refusal, in words
     */
    public String errorMessage() {
        return I18n.get(error.key(), args.toArray());
    }
}
