package it.polimi.ingsw.view.gui.sound;

/**
 * The things the game can be heard doing.
 *
 * @author Daniele Toniolo
 */
public enum Sound {
    /** A tile settling onto the hull. */
    TILE_PLACED("tile-placed.wav"),

    /** A tile taken from the board or the reserve. */
    TILE_PICKED("tile-picked.wav"),

    /** A tile turned a quarter. */
    TILE_ROTATED("tile-rotated.wav"),

    /** The hourglass turned over. */
    TIMER_FLIPPED("timer-flipped.wav"),

    /** The last ten seconds, once a second. */
    TIMER_URGENT("timer-urgent.wav"),

    /** A card turned face up. */
    CARD_REVEALED("card-revealed.wav"),

    /** Something struck the ship. */
    HIT("hit.wav"),

    /** A small meteor on the smooth side of a part, going back where it came from. */
    BOUNCE("bounce.wav"),

    /** A cannon fired. */
    CANNON("cannon.wav"),

    /** The engines pushed as far as they go. */
    ENGINES("engines.wav"),

    /** A shield coming up. */
    SHIELD("shield.wav"),

    /** The server refused what was asked. */
    REFUSED("refused.wav"),

    /** The flight is over. */
    REWARD("reward.wav");

    private final String file;

    Sound(String file) {
        this.file = file;
    }

    /**
     * @return where this effect lives on the classpath
     */
    public String path() {
        return "/sound/" + file;
    }
}
