package it.polimi.ingsw.view.gui.screens;

/**
 * What the player is being asked to do on the flight screen, which decides the buttons and what
 * on the ship can be picked. Set from outside, as the server's events arrive.
 *
 * @author Daniele Toniolo
 */
public enum ActionState {
    RESET,
    WAITING,
    FORCE_GIVE_UP,
    ROLL_DICE,
    PROTECTION_NOT_POSSIBLE,
    PROTECTION_NOT_REQUIRED,
    SELECT_ACCEPT,
    SELECT_CANNONS,
    SELECT_ENGINES,
    SELECT_PLANET,
    SELECT_GOODS,
    SELECT_SHIELD,
    SELECT_FRAGMENT,
    DISCARD_CABINS,
    DISCARD_GOODS,
    DISCARD_BATTERIES
}
