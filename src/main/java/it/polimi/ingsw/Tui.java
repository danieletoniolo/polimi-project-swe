package it.polimi.ingsw;

/**
 * The same game, started in a terminal.
 * <p>
 * This exists so the app image can carry a second launcher pointing at it. jpackage bakes the
 * main class into each launcher, and its {@code arguments=} line is only a default — it is
 * dropped the moment the player passes an argument of their own, so a launcher that has to mean
 * "terminal" cannot say so with an argument. It says so by being this class.
 *
 * @author Daniele Toniolo
 */
public class Tui {
    private Tui() {
    }

    /**
     * @param args what the launcher was given, which reaches the game unchanged
     */
    public static void main(String[] args) {
        String[] withTui = new String[args.length + 1];
        withTui[0] = "--tui";
        System.arraycopy(args, 0, withTui, 1, args.length);
        Client.main(withTui);
    }
}
