package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.miniModel.cards.CardViewType;

/**
 * What the player is asked to do, and the words that ask it: when their turn on a card begins,
 * and when the card makes them pay.
 * <p>
 * This was a switch inside the window's event handler, setting the flight screen's state and
 * building a sentence as it went, where nothing could test it without a window. It is a plain
 * function of the card now, and the handler only applies the answer.
 *
 * @param state what the flight screen should offer, or {@code null} to leave it as it is
 * @param detail the dictionary key of what to say about it, or {@code null} for nothing more
 * @param silent whether to say nothing at all, not even whose turn it is
 * @author Daniele Toniolo
 */
public record FlightPrompt(ActionState state, String detail, boolean silent) {
    private static FlightPrompt to(ActionState state, String detail) {
        return new FlightPrompt(state, detail, false);
    }

    /**
     * When the player's turn on a card begins.
     *
     * @param card the card being played
     * @param level the card's level: a combat zone plays its phases differently on each
     * @param combatZonePhase which phase of a combat zone is being played
     */
    public static FlightPrompt turnStart(CardViewType card, int level, int combatZonePhase) {
        return switch (card) {
            case OPENSPACE -> to(ActionState.SELECT_ENGINES, "turn.engine");
            case SLAVERS, SMUGGLERS, PIRATES -> to(ActionState.SELECT_CANNONS, "turn.cannon");
            case STARDUST -> to(ActionState.RESET, "turn.stardust");
            case EPIDEMIC -> to(ActionState.RESET, "turn.epidemic");
            case PLANETS, ABANDONEDSHIP, ABANDONEDSTATION -> to(ActionState.SELECT_ACCEPT, "turn.accept");
            case METEORSSWARM -> to(ActionState.ROLL_DICE, "turn.rollDice");
            case COMBATZONE -> switch (combatZonePhase) {
                case 0 -> level == 1 ? to(ActionState.RESET, "turn.penaltyLowestCrew")
                        : to(ActionState.SELECT_CANNONS, "turn.cannon");
                case 1 -> to(ActionState.SELECT_ENGINES, "turn.engine");
                // The second-level card has nothing to ask here: whatever happens next comes
                // with an event of its own.
                case 2 -> level == 1 ? to(ActionState.SELECT_CANNONS, "turn.cannon") : new FlightPrompt(null, null, true);
                default -> to(null, null);
            };
        };
    }

    /**
     * When the card makes the player pay.
     *
     * @param penaltyType what the server says is to be paid: 0 crew, 1 goods, 2 batteries, 3 a hit
     */
    public static FlightPrompt penalty(int penaltyType) {
        return switch (penaltyType) {
            case 0 -> to(ActionState.DISCARD_CABINS, "penalty.crew");
            case 1 -> to(ActionState.DISCARD_GOODS, "penalty.goods");
            case 2 -> to(ActionState.DISCARD_BATTERIES, "penalty.batteries");
            case 3 -> to(ActionState.ROLL_DICE, "penalty.hit");
            default -> new FlightPrompt(null, null, true);
        };
    }
}
