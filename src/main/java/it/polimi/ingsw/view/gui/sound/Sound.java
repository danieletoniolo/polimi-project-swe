package it.polimi.ingsw.view.gui.sound;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The things the game can be heard doing. Each is a file of the same name, made by
 * {@code tools/sounds/generate-sounds.py}; the ones heard again and again are made more than once.
 *
 * @author Daniele Toniolo
 */
public enum Sound {
    // The ship being built ------------------------------------------------------------------------

    /** A tile taken from the board or the reserve. */
    TILE_PICKED,

    /** A tile coming down onto the hull. */
    TILE_PLACED(3),

    /** A tile turned a quarter. */
    TILE_ROTATED,

    /** The hourglass turned over. */
    TIMER_FLIPPED,

    /** The last ten seconds, once a second. */
    TIMER_URGENT,

    /** One of the decks taken to be looked at, or put back. */
    CARDS_TAKEN,

    /** Somebody comes aboard, or leaves. */
    HATCH,

    // The flight ----------------------------------------------------------------------------------

    /** A card turned face up. */
    CARD_REVEALED,

    /** The table is waiting for this player. */
    YOUR_TURN,

    /** Two dice on the table. */
    DICE,

    /** Goods loaded, moved or left behind. */
    CRATES,

    /** Cosmic credits, coming or going. */
    COINS,

    /** A battery put into something. */
    CHARGE,

    /** The engines pushed as far as they go. */
    ENGINES,

    /** One barrel of a cannon. */
    CANNON(4),

    /** A shield coming up. */
    SHIELD,

    // What flies at a ship, and how it ends -------------------------------------------------------

    /** A large meteor coming to where it waits. */
    METEOR_LARGE,

    /** A small one. */
    METEOR_SMALL,

    /** Enemy fire. */
    SHOT_COMING,

    /** Something that goes by without touching anything. */
    PASSING,

    /** The last stretch before it hits something. */
    LUNGE,

    /** A piece of a ship blown off. */
    HIT(3),

    /** A meteor shot to pieces. */
    ROCK_BROKEN,

    /** A small meteor on the smooth side of a part, going back where it came from. */
    BOUNCE,

    /** Something stopped by a shield. */
    SHIELD_HIT,

    // The game around it --------------------------------------------------------------------------

    /** A button pressed. */
    BUTTON,

    /** A second less to the start of the game. */
    COUNTDOWN,

    /** The game starts. */
    HORN,

    /** The server refused what was asked. */
    REFUSED,

    /** The flight is over. */
    REWARD;

    private final List<String> paths;

    Sound() {
        paths = List.of(path(""));
    }

    /** @param many how many of it there are, to be heard in turn */
    Sound(int many) {
        paths = IntStream.rangeClosed(1, many).mapToObj(turn -> path("-" + turn)).toList();
    }

    private String path(String which) {
        return "/sound/" + name().toLowerCase(Locale.ROOT).replace('_', '-') + which + ".wav";
    }

    /** @return where it lives on the classpath, once for each time it was made */
    public List<String> paths() {
        return paths;
    }
}
