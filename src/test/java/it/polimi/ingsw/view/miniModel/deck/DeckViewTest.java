package it.polimi.ingsw.view.miniModel.deck;

import it.polimi.ingsw.view.miniModel.cards.SlaversView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that a deck with nothing left in it is a state, not a crash.
 * <p>
 * The client pops a card and then asks the deck to uncover the next one, in that order, on every
 * state change that stays inside the flight. Playing the last card is one step away from asking
 * an empty stack for its top — and the exception would travel up the dispatch thread, where it
 * shows as the game going quiet rather than as a missing card.
 *
 * @author Daniele Toniolo
 */
class DeckViewTest {
    @Test
    @DisplayName("Uncovering the top of an empty deck does nothing")
    void onlyLastOnAnEmptyDeck() {
        DeckView deck = new DeckView();

        assertDoesNotThrow(() -> deck.setOnlyLast(true));
        assertTrue(deck.isOnlyLast(), "the flag is still set, there is just nothing to uncover");
    }

    @Test
    @DisplayName("Popping past the last card does nothing")
    void popPastTheEnd() {
        DeckView deck = new DeckView();
        deck.addCard(new SlaversView(0, true, 2, 6, 5, 3, 2));

        deck.popCard();
        assertTrue(deck.getDeck().isEmpty());
        assertDoesNotThrow(deck::popCard);
    }

    @Test
    @DisplayName("The last card added is the one uncovered")
    void onlyLastUncoversTheTop() {
        DeckView deck = new DeckView();
        deck.addCard(new SlaversView(0, true, 2, 6, 5, 3, 2));
        deck.addCard(new SlaversView(20, true, 2, 6, 5, 3, 2));

        deck.setOnlyLast(true);

        assertTrue(!deck.getDeck().peek().isCovered(), "the top card is the one you can see");
    }
}
