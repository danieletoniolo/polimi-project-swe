package it.polimi.ingsw.utils;

import java.util.Arrays;
import java.util.List;

/**
 * A refusal the model can explain to a player, rather than a sentence it can only print.
 * <p>
 * The rules used to be enforced with {@code IllegalStateException("Not the current player")}, and
 * the controller put that sentence straight on the wire. Carrying the code and its arguments
 * instead is what lets the client say it in its own language — and it keeps the cause, which
 * {@code new IllegalStateException(e.getMessage())} in GameController used to throw away.
 * <p>
 * It extends {@link IllegalStateException} rather than {@code RuntimeException} because that is
 * what the controller already catches, in thirty places. Making it a kind of the exception the
 * rules were written with means none of those had to be touched.
 *
 * @author Daniele Toniolo
 */
public class GameException extends IllegalStateException {
    /** Client and server ship as separate jars, so this is fixed rather than computed. */
    private static final long serialVersionUID = 1L;

    private final GameError error;
    private final List<String> args;

    /**
     * @param error what was refused
     * @param args  whatever the sentence needs to name
     */
    public GameException(GameError error, Object... args) {
        super(error.name() + (args.length == 0 ? "" : " " + Arrays.toString(args)));
        this.error = error;
        this.args = Arrays.stream(args).map(String::valueOf).toList();
    }

    /**
     * @return what was refused
     */
    public GameError error() {
        return error;
    }

    /**
     * @return whatever the sentence needs to name
     */
    public List<String> args() {
        return args;
    }
}
