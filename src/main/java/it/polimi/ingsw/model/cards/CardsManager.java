package it.polimi.ingsw.model.cards;

import it.polimi.ingsw.model.game.board.Deck;
import it.polimi.ingsw.model.game.board.Level;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.polimi.ingsw.utils.Logger;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import it.polimi.ingsw.utils.Rng;

/**
 * Manages cards for the game by loading them from a JSON file and providing
 * utility methods to create decks and access card data.
 * @author Lorenzo Trenti
 */
public class CardsManager {
    /** Input stream for reading the Cards.json file from resources */
    private static final InputStream inputStream = CardsManager.class.getResourceAsStream("/json/Cards.json");

    /** JSON string content loaded from the Cards.json file */
    private static final String json;

    /**
     * Static initializer block that loads the JSON content from the input stream.
     * Throws IllegalArgumentException if the file is not found.
     */
    static {
        if (inputStream == null) {
            throw new IllegalArgumentException("File not found!");
        }
        json = new Scanner(inputStream, StandardCharsets.UTF_8).useDelimiter("\\A").next();
    }

    /** ObjectMapper instance for JSON deserialization */
    static ObjectMapper objectMapper = new ObjectMapper();

    /** Array containing all cards loaded from the JSON file */
    private static final Card[] cards;

    /**
     * Static initializer block that deserializes the JSON content into Card objects.
     * Throws RuntimeException if JSON processing fails.
     */
    static {
        try {
            cards = objectMapper.readValue(json, Card[].class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * CardsManager constructor
     */
    public CardsManager(){}

    /**
     * Create decks of cards for the board
     * @return an array of decks
     */
    public static Deck[] createDecks(Level gameLevel)  throws IllegalStateException {
        if (gameLevel == Level.LEARNING) {
            throw new IllegalStateException("Decks are not available in LEARNING mode");
        }

        ArrayList<Card> deck1 = new ArrayList<>();
        ArrayList<Card> deck2 = new ArrayList<>();
        ArrayList<Card> deck3 = new ArrayList<>();
        ArrayList<Card> deck4 = new ArrayList<>();
        ArrayList<Card> selectedCards = new ArrayList<>();

        // Draw by shuffling the halves and taking from the top. This used to keep picking at
        // random until it had enough distinct cards, which never ends if a half holds fewer than
        // it is asked for — and it runs on the dispatch thread, inside createLobby.
        selectedCards.addAll(drawDistinct(cards, 0, cards.length / 2, 4));
        selectedCards.addAll(drawDistinct(cards, cards.length / 2, cards.length, 8));
        int i;

        // Distribute the selected cards into 4 decks
        Deck[] decks = new Deck[4];
        for (i = 0; i < selectedCards.size(); i++) {
            switch (i % 4) {
                case 0 -> deck1.add(selectedCards.get(i));
                case 1 -> deck2.add(selectedCards.get(i));
                case 2 -> deck3.add(selectedCards.get(i));
                case 3 -> deck4.add(selectedCards.get(i));
            }
        }

        decks[0] = new Deck(deck1);
        decks[0].setPickable(true);
        decks[1] = new Deck(deck2);
        decks[1].setPickable(true);
        decks[2] = new Deck(deck3);
        decks[2].setPickable(true);
        decks[3] = new Deck(deck4);
        decks[3].setPickable(false);

        return decks;
    }

    /**
     * Create the learning deck: cards of level 1 with the 'L'
     * @return a stack of cards for the learning deck
     */
    public static Stack<Card> createLearningDeck() {
        Stack<Card> learningDeck = new Stack<>();

        learningDeck.push(cards[1]);
        learningDeck.push(cards[3]);
        learningDeck.push(cards[4]);
        learningDeck.push(cards[8]);
        learningDeck.push(cards[12]);
        learningDeck.push(cards[15]);
        learningDeck.push(cards[17]);
        learningDeck.push(cards[18]);

        Collections.shuffle(learningDeck, Rng.get());

        return learningDeck;
    }

    /**
     * Create a shuffled deck of cards: the first card is a level 2 card
     * @param decks the decks to shuffle
     * @return a shuffled stack of cards
     * @throws IllegalArgumentException if decks is null or empty
     */
    public static Stack<Card> createShuffledDeck(Deck[] decks) throws IllegalArgumentException {
        if (decks == null || decks.length == 0) {
            throw new IllegalArgumentException("Decks cannot be null or empty");
        }

        Stack<Card> shuffledDeck = new Stack<>();
        for (Deck deck : decks) {
            ArrayList<Card> cards = deck.getCards();
            shuffledDeck.addAll(cards);
        }
        // The first card drawn has to be a level 2 one. This used to reshuffle the whole deck
        // until it happened to land that way, which never ends if the deck holds no level 2 card.
        Collections.shuffle(shuffledDeck, Rng.get());
        if (shuffledDeck.peek().getCardLevel() != 2) {
            int top = -1;
            for (int j = shuffledDeck.size() - 1; j >= 0; j--) {
                if (shuffledDeck.get(j).getCardLevel() == 2) {
                    top = j;
                    break;
                }
            }
            if (top < 0) {
                throw new IllegalStateException("The shuffled deck holds no level 2 card to draw first");
            }
            Collections.swap(shuffledDeck, top, shuffledDeck.size() - 1);
        }

        return shuffledDeck;
    }

    /**
     * Draws {@code count} distinct cards from {@code cards} between {@code from} and {@code to}.
     * <p>
     * Shuffling the range and taking from the top terminates by construction, where drawing at
     * random and discarding repeats does not.
     *
     * @param cards the whole deck
     * @param from  first index of the range, inclusive
     * @param to    last index of the range, exclusive
     * @param count how many to draw
     * @return the drawn cards
     * @throws IllegalArgumentException if the range holds fewer cards than asked for
     */
    private static List<Card> drawDistinct(Card[] cards, int from, int to, int count) {
        List<Card> range = new ArrayList<>(Arrays.asList(cards).subList(from, to));
        if (range.size() < count) {
            throw new IllegalArgumentException(
                    "Asked for " + count + " cards but the range holds only " + range.size());
        }
        Collections.shuffle(range, Rng.get());
        return range.subList(0, count);
    }
}
