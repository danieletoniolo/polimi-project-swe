package it.polimi.ingsw.model.cards;

/**
 * Represents an open space card in the game.
 * Open space cards are special types of cards that provide additional gameplay mechanics.
 * @author Lorenzo Trenti
 */
public class OpenSpace extends Card {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;


    /**
     * Constructor
     * @param level level of the card
     * @param ID ID of the card
     */
    public OpenSpace(int level, int ID) {
        super(level, ID);
    }

    /**
     * Default constructor
     */
    public OpenSpace() {
        super();
    }

    /**
     * Get the card type
     * @return card type
     */
    @Override
    public CardType getCardType() {
        return CardType.OPENSPACE;
    }

}
