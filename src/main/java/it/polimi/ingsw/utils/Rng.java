package it.polimi.ingsw.utils;

import java.util.Random;

/**
 * The one source of randomness in the game: the card decks, the tile pile, the tile rotations and
 * the dice all draw from here.
 * <p>
 * It exists so a game can be replayed. Every draw used to come from its own {@code new Random()} or
 * from {@code Math.random()}, which made a failing game — or a failing test — impossible to
 * reproduce: {@code PiratesStateTest.setProtect} passed or failed on the toss of a die.
 * <p>
 * Set {@code -Dgalaxytrucker.seed=<n>} to fix the sequence; leave it unset and the game is
 * unpredictable as it should be. {@link Random} is thread-safe, so the instance is shared.
 *
 * @author Daniele Toniolo
 */
public final class Rng {
    /** System property that fixes the sequence. */
    public static final String SEED_PROPERTY = "galaxytrucker.seed";

    private static Random random = fromProperty();

    private Rng() {
    }

    /**
     * @return the shared generator
     */
    public static synchronized Random get() {
        return random;
    }

    /**
     * Restarts the sequence from a known point. Tests use this to make a scenario repeatable.
     *
     * @param seed the seed to start from
     */
    public static synchronized void seed(long seed) {
        random = new Random(seed);
    }

    /**
     * Rolls one six-sided die.
     *
     * @return a value from 1 to 6
     */
    public static int rollDie() {
        return get().nextInt(6) + 1;
    }

    private static Random fromProperty() {
        String configured = System.getProperty(SEED_PROPERTY);
        if (configured == null || configured.isBlank()) {
            return new Random();
        }
        return new Random(Long.parseLong(configured.trim()));
    }
}
