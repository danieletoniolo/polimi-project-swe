package it.polimi.ingsw.view.miniModel.cards;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;

import java.util.List;
import java.util.Optional;

/**
 * Represents a Combat Zone card in the view layer of the MiniModel.
 * This card type contains information about combat losses, flight days, and hit effects.
 * @author Matteo Zappa
 */
public class CombatZoneView extends CardView {
    /** The loss value associated with this combat zone */
    private final int loss;
    /** The number of flight days for this combat zone */
    private final int flightDays;
    /** List of hit effects available on this combat zone card */
    private final List<HitView> hits;
    /** Counter for tracking combat zone state */
    private int cont;
    /** Which of the hits is coming: none, until the first one is announced. */
    private int currentHit = -1;

    /**
     * Constructs a new CombatZoneView with the specified parameters.
     *
     * @param ID the unique identifier for this card
     * @param covered whether the card is face down or face up
     * @param level the level of this card
     * @param loss the loss value associated with this combat zone
     * @param flightDays the number of flight days for this combat zone
     * @param hits the list of hit effects available on this card
     */
    public CombatZoneView(int ID, boolean covered, int level, int loss, int flightDays, List<HitView> hits) {
        super(ID, covered, level);
        this.loss = loss;
        this.flightDays = flightDays;
        this.hits = hits;
        this.cont = 0;
    }

    /**
     * Draws a specific line of the Text User Interface representation for this combat zone card.
     * If the card is covered, delegates to the parent class implementation.
     * Otherwise, renders different parts of the card based on the line number including
     * combat zone type, flight days, loss values, and hit effects.
     *
     * @param l the line number to draw (0-9 for a complete card representation)
     * @return a formatted string representing the specified line of the card's TUI display
     */
    @Override
    public String drawLineTui(int l) {
        if(isCovered()) return super.drawLineTui(l);

        StringBuilder line = new StringBuilder(switch (l) {
            case 0 -> Up;
            case 1 -> titleTui("card.combatZone");
            case 2 -> Clear;
            case 3 -> (getID() == 15 ? "│  " + I18n.get("card.crewShort") + " " : "│  " + I18n.get("card.cannonShort") + " ") + "=> " + I18n.get("card.flightDaysShort") + ": " + getFlightDays();
            case 4 -> "│  " + I18n.get("card.engineShort") + " => " + (getLevel() == 2 ? I18n.get("card.goodLostShort") + ": " : I18n.get("card.crewLostShort") + ": ") + getLoss();
            case 5 -> (getID() == 15 ? "│  " + I18n.get("card.cannonShort") + " " : "│  " + I18n.get("card.crewShort") + " ") + "=> H1: " + hits.get(0).drawHitTui();
            case 6 -> "│        H2: " + hits.get(1).drawHitTui();
            case 7 -> getHits().size() < 3 ? Clear : "│        H3: " + hits.get(2).drawHitTui();
            case 8 -> getHits().size() < 4 ? Clear : "│        H4: " + hits.get(3).drawHitTui();
            case 9 -> Down;
            default -> null;
        });

        return closeTui(line.toString());
    }

    /**
     * Sets the counter value for tracking combat zone state.
     *
     * @param cont the new counter value
     */
    public void setCont(int cont) {
        this.cont = cont;
    }

    /**
     * Gets the current counter value for tracking combat zone state.
     *
     * @return the current counter value
     */
    public int getCont() {
        return cont;
    }

    /**
     * Gets the loss value associated with this combat zone.
     *
     * @return the loss value
     */
    public int getLoss() {
        return loss;
    }

    /**
     * Gets the number of flight days for this combat zone.
     *
     * @return the number of flight days
     */
    public int getFlightDays() {
        return flightDays;
    }

    /**
     * Gets the list of hit effects available on this combat zone card.
     *
     * @return the list of hit effects
     */
    public List<HitView> getHits() {
        return hits;
    }

    /**
     * Gets the card view type for this combat zone card.
     *
     * @return the card view type (COMBATZONE)
     */
    @Override
    public CardViewType getCardViewType() {
        return CardViewType.COMBATZONE;
    }

    /** The next hit is announced. */
    public void nextHit() {
        this.currentHit++;
    }

    @Override
    public Optional<HitView> getComing() {
        return currentHit >= 0 && currentHit < hits.size() ? Optional.of(hits.get(currentHit)) : Optional.empty();
    }
}
