package it.polimi.ingsw.event.game.serverToClient.deck;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;
import java.util.List;

/**
 * This event is used to send the decks of the game to the client.
 * It contains a list of lists of integers, where each inner list represents a deck.
 *
 * @param decks A list of lists of integers representing the cards in the decks.
 * @author Vittorio Sironi
 */
public record GetDecks(
        List<List<Integer>> decks
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
