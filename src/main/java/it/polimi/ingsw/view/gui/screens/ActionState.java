package it.polimi.ingsw.view.gui.screens;

/**
 * What the player is being asked to do on the flight screen, which decides the buttons and what
 * on the ship can be picked. Set from outside, as the server's events arrive.
 *
 * @author Daniele Toniolo
 */
public enum ActionState {
    RESET(null),
    WAITING(null),
    FORCE_GIVE_UP(null),
    ROLL_DICE("turn.rollDice"),
    PROTECTION_NOT_POSSIBLE("protect.cannot"),
    PROTECTION_NOT_REQUIRED("protect.notNeeded"),
    SELECT_ACCEPT("turn.accept"),
    SELECT_CANNONS("turn.cannon"),
    SELECT_ENGINES("turn.engine"),
    SELECT_PLANET("cards.nowSelectPlanet"),
    SELECT_GOODS("cards.nowExchange"),
    SELECT_SHIELD("protect.can"),
    SELECT_FRAGMENT("tui.fragmentsPrompt"),
    DISCARD_CABINS("cards.nowSelectCrew"),
    DISCARD_GOODS("penalty.goods"),
    DISCARD_BATTERIES("penalty.batteries");

    private final String order;

    ActionState(String order) {
        this.order = order;
    }

    /** @return the dictionary key of what to tell the player, or null if the buttons say it all */
    String order() {
        return order;
    }
}
