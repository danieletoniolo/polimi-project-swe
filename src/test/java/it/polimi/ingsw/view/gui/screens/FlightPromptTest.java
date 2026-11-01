package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.cards.CardViewType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks what the player is asked to do on each card, without a window.
 * <p>
 * The same decisions used to sit inside the window's event handler, where the only way to see
 * them was to play until the right card came up.
 *
 * @author Daniele Toniolo
 */
class FlightPromptTest {
    private static void asks(FlightPrompt prompt, ActionState state, String detail) {
        assertEquals(state, prompt.state());
        assertEquals(detail, prompt.detail());
        assertFalse(prompt.silent());
        assertFalse(I18n.get(detail).startsWith("!"), detail + " is in the dictionary");
    }

    @Test
    @DisplayName("Every card asks for what it is played with")
    void everyCard() {
        asks(FlightPrompt.turnStart(CardViewType.OPENSPACE, 1, 0), ActionState.SELECT_ENGINES, "turn.engine");
        for (CardViewType enemy : new CardViewType[]{CardViewType.SLAVERS, CardViewType.SMUGGLERS, CardViewType.PIRATES}) {
            asks(FlightPrompt.turnStart(enemy, 2, 0), ActionState.SELECT_CANNONS, "turn.cannon");
        }
        asks(FlightPrompt.turnStart(CardViewType.STARDUST, 1, 0), ActionState.RESET, "turn.stardust");
        asks(FlightPrompt.turnStart(CardViewType.EPIDEMIC, 2, 0), ActionState.RESET, "turn.epidemic");
        for (CardViewType offer : new CardViewType[]{CardViewType.PLANETS, CardViewType.ABANDONEDSHIP, CardViewType.ABANDONEDSTATION}) {
            asks(FlightPrompt.turnStart(offer, 1, 0), ActionState.SELECT_ACCEPT, "turn.accept");
        }
        asks(FlightPrompt.turnStart(CardViewType.METEORSSWARM, 1, 0), ActionState.ROLL_DICE, "turn.rollDice");
    }

    @Test
    @DisplayName("A combat zone asks something different in each phase, and each level orders them its own way")
    void combatZone() {
        asks(FlightPrompt.turnStart(CardViewType.COMBATZONE, 1, 0), ActionState.RESET, "turn.penaltyLowestCrew");
        asks(FlightPrompt.turnStart(CardViewType.COMBATZONE, 2, 0), ActionState.SELECT_CANNONS, "turn.cannon");
        asks(FlightPrompt.turnStart(CardViewType.COMBATZONE, 1, 1), ActionState.SELECT_ENGINES, "turn.engine");
        asks(FlightPrompt.turnStart(CardViewType.COMBATZONE, 2, 1), ActionState.SELECT_ENGINES, "turn.engine");
        asks(FlightPrompt.turnStart(CardViewType.COMBATZONE, 1, 2), ActionState.SELECT_CANNONS, "turn.cannon");

        FlightPrompt quiet = FlightPrompt.turnStart(CardViewType.COMBATZONE, 2, 2);
        assertTrue(quiet.silent(), "the last phase of the second-level card has nothing to ask");
        assertNull(quiet.state(), "and leaves the screen as it is");
    }

    @Test
    @DisplayName("Each penalty asks for what is to be paid, and an unknown one asks for nothing")
    void penalties() {
        asks(FlightPrompt.penalty(0), ActionState.DISCARD_CABINS, "penalty.crew");
        asks(FlightPrompt.penalty(1), ActionState.DISCARD_GOODS, "penalty.goods");
        asks(FlightPrompt.penalty(2), ActionState.DISCARD_BATTERIES, "penalty.batteries");
        asks(FlightPrompt.penalty(3), ActionState.ROLL_DICE, "penalty.hit");

        FlightPrompt unknown = FlightPrompt.penalty(7);
        assertTrue(unknown.silent(), "an empty message used to pop up for it");
        assertNull(unknown.state());
    }
}
