package it.polimi.ingsw.utils;

/**
 * Everything the server can refuse to do, as a code rather than a sentence.
 * <p>
 * {@code Pota} used to carry English prose written on the server, so an Italian client received
 * English errors whatever it did. The server now sends one of these plus its arguments, and the
 * client turns it into a sentence in its own language.
 * <p>
 * There are fewer of these than there were messages, and on purpose. Forty-odd of them read
 * "Cannot do X in this state": a well-behaved client never asks at the wrong moment, and telling
 * a player the name of an internal state helps nobody, so they all became {@link #WRONG_STATE}.
 * What is left are the refusals a player can actually run into while playing.
 *
 * @author Daniele Toniolo
 */
public enum GameError {
    // ---- Who is asking
    /** The event arrived on a connection that is not signed in. */
    UNKNOWN_SENDER,
    /** The player is not in a game. */
    NOT_IN_GAME,
    /** Said by the client to itself: the server has not answered, or can no longer. */
    NO_ANSWER,
    /** The nickname was empty. */
    NICKNAME_EMPTY,
    /** Somebody is already using that nickname. */
    NICKNAME_TAKEN,
    /** The lobby has no room left. */
    LOBBY_FULL,
    /** The lobby has nobody in it. */
    LOBBY_EMPTY,
    /** No lobby was given. */
    LOBBY_NULL,
    /** No lobby by that name. */
    LOBBY_NOT_FOUND,
    /** The board could not be built. */
    BOARD_CREATION_FAILED,

    // ---- When
    /** The action does not belong to this moment of the game. */
    WRONG_STATE,
    /** The last hourglass has run out. */
    TIMER_FINISHED,
    /** It is somebody else's turn. */
    NOT_CURRENT_PLAYER,
    /** This step has already been played. */
    ALREADY_PLAYED,
    /** Not everybody has played yet. */
    NOT_ALL_PLAYED,
    /** Everybody has played already. */
    ALL_PLAYED,

    // ---- Building
    /** Whoever has finished building has finished. */
    FINISHED_BUILDING,
    /** There is nothing in their hand to put down or to turn. */
    NO_TILE_IN_HAND,
    /** One tile at a time. */
    ALREADY_HAS_TILE,
    /** There is nothing on their ship yet. */
    NO_TILE_PLACED,
    /** That square cannot take a tile. */
    INVALID_POSITION,
    /** No tile with that id where it was looked for. */
    TILE_NOT_FOUND,
    /** Somebody else was quicker to that tile. */
    TILE_TAKEN,
    /** There are no tiles left face down. */
    NO_TILES_LEFT,
    /** Another tile is in that square. */
    PLACE_TAKEN,
    /** A tile has to be next to one that is on the ship. */
    TILE_NOT_CONNECTED,
    /** A tile cannot be taken off once another one has been picked up. */
    TILE_WELDED,
    /** Only two tiles can be put aside. */
    RESERVE_FULL,
    /** The decks can be looked at from the first tile on. */
    DECK_TOO_EARLY,
    /** Somebody else is looking at that deck. */
    DECK_TAKEN,
    /** A reserved tile cannot go back to the pile. */
    RESERVED_TO_PILE,
    /** The ship is not finished. */
    SHIP_TO_BE_BUILT,
    /** The hourglass has already been turned twice. */
    FLIP_TWICE,
    /** There is no hourglass in a learning game. */
    FLIP_LEARNING,
    /** The hourglass can only be turned by somebody who has finished building. */
    FLIP_NOT_FINISHED,
    /** The hourglass is already running. */
    FLIP_RUNNING,

    // ---- The marker
    /** Somebody else starts from there. */
    POSITION_TAKEN,
    /** In a learning game the places are taken from the first one on. */
    POSITION_NOT_FIRST,
    /** A marker cannot be placed on a ship that is broken or wrong. */
    MARKER_INVALID_SHIP,
    /** The marker is on the route already. */
    ALREADY_ON_BOARD,
    /** Markers are placed by hand only in a learning game. */
    MARKER_LEARNING_ONLY,
    /** The marker cannot be placed before the second turn of the hourglass. */
    MARKER_TOO_EARLY,

    // ---- The crew
    /** Somebody lives in that cabin already. */
    CABIN_FULL,
    CABIN_EMPTY,
    /** That alien cannot breathe in that cabin. */
    ALIEN_NEEDS_SUPPORT,
    /** One brown alien to a ship. */
    BROWN_ALIEN_ABOARD,
    /** One purple alien to a ship. */
    PURPLE_ALIEN_ABOARD,
    /** Every cabin has to be filled before going on. */
    FILL_CABINS_FIRST,
    /** An alien cannot live in the main cabin. */
    ALIEN_IN_MAIN_CABIN,
    /** That cabin has fewer crew than that. */
    NOT_ENOUGH_CREW,
    /** Too many crew members were chosen to lose. */
    TOO_MANY_CREW_LOST,
    /** Not enough crew members were chosen to lose. */
    NOT_ENOUGH_CREW_LOST,
    /** There is no crew to lose at this point. */
    NO_CREW_TO_LOSE,
    /** {0} has too few crew aboard for what the card asks. */
    PLAYER_NOT_ENOUGH_CREW,

    // ---- Goods and batteries
    /** That storage does not hold that much. */
    NOT_ENOUGH_GOODS,
    /** There is no storage with id {0}. */
    INVALID_STORAGE,
    /** That battery does not hold that much. */
    NOT_ENOUGH_ENERGY,
    /** Too many goods were chosen to discard. */
    TOO_MANY_GOODS_DISCARD,
    /** Not enough goods were chosen to discard. */
    NOT_ENOUGH_GOODS_DISCARD,
    /** Too many batteries were chosen to discard. */
    TOO_MANY_BATTERIES_DISCARD,
    /** Not enough batteries were chosen to discard. */
    NOT_ENOUGH_BATTERIES_DISCARD,
    /** The rule says the most valuable goods go first. */
    GOODS_NOT_MOST_VALUABLE,
    /** There are no goods to remove at this point. */
    NO_GOODS_TO_REMOVE,
    /** There are no batteries to remove at this point. */
    NO_BATTERIES_TO_REMOVE,
    /** The card has no such good left to give. */
    GOOD_NOT_AVAILABLE,
    /** That good needs a storage built to hold it. */
    GOOD_NEEDS_SPECIAL_STORAGE,
    /** That storage does not hold that good. */
    GOOD_NOT_IN_STORAGE,
    /** That storage has no room left. */
    STORAGE_FULL,
    /** There is a penalty waiting to be paid. */
    PENALTY_PENDING,
    /** There is no penalty to pay. */
    NO_PENALTY,

    // ---- Fighting
    /** The dice have not been rolled yet. */
    DICE_NOT_ROLLED,
    /** The dice have been rolled for this hit already. */
    DICE_ALREADY_ROLLED,
    /** Only the leader rolls. */
    ONLY_LEADER_ROLLS,
    /** There is nothing to shield against. */
    CANNOT_SHIELD,
    /** A player who has given up cannot spend more strength. */
    FORCED_GIVE_UP,
    /** As many batteries as double parts, no more and no fewer. */
    CANNONS_BATTERIES_MISMATCH,
    /** Exactly one battery here. */
    BATTERY_SINGLE_VALUE,

    // ---- Planets and wrecks
    /** The goods of a station are for who has docked at it. */
    STATION_NOT_ENTERED,
    /** Everything on the ship is where it can stay. */
    NOTHING_TO_DESTROY,
    /** No planet was chosen. */
    PLANET_NOT_SELECTED,
    /** {0} landed on that planet first. */
    PLANET_TAKEN,
    /** There is no planet number {0}. */
    INVALID_PLANET,
    /** The ship is in one piece, so there is nothing to choose. */
    NO_FRAGMENTS,
    /** There is no piece number {0}. */
    FRAGMENT_OUT_OF_BOUNDS,

    // ---- Bad arguments
    /** {0} is not a type this accepts. */
    INVALID_TYPE,
    /** {0} is not a value this accepts. */
    INVALID_VALUE,
    /** There is no ship number {0}. */
    INVALID_SHIP_INDEX,
    /** A countdown cannot last {0} seconds. */
    TIMER_NEGATIVE,

    /**
     * Something went wrong that is not a rule of the game.
     * <p>
     * This is a bug, not a move a player made, so its argument is the original message and it is
     * shown as it was written. Translating it would only make it harder to search for.
     */
    UNEXPECTED;

    /**
     * @return the dictionary key that holds the sentence for this error
     */
    public String key() {
        StringBuilder key = new StringBuilder("error.");
        boolean capitalise = false;
        for (char c : name().toCharArray()) {
            if (c == '_') {
                capitalise = true;
            } else if (capitalise) {
                key.append(c);
                capitalise = false;
            } else {
                key.append(Character.toLowerCase(c));
            }
        }
        return key.toString();
    }
}
