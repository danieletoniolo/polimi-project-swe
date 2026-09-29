package it.polimi.ingsw.utils;

import java.util.Locale;
import java.util.Optional;

/**
 * The few things the game accepts on its command line.
 * <p>
 * Deliberately forgiving: an argument nobody planned for is ignored, never fatal. A launcher is
 * handed arguments by whoever starts it — the Finder and LaunchServices have historically passed
 * things like {@code -psn_0_12345} — and a strict parser would turn a double click into a crash,
 * which is exactly the kind of failure this whole rework exists to remove.
 *
 * @author Daniele Toniolo
 */
public final class Args {
    private Args() {
    }

    /**
     * @param args what the program was started with
     * @param flag the flag to look for, written as it is typed
     * @return true when the flag is there
     */
    public static boolean has(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (arg != null && arg.equalsIgnoreCase(flag)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reads the value of an argument written as {@code --name=value}.
     *
     * @param args what the program was started with
     * @param name the argument's name, without the dashes or the equals sign
     * @return the value, or empty when the argument is absent or has nothing after the sign
     */
    public static Optional<String> value(String[] args, String name) {
        if (args == null) {
            return Optional.empty();
        }
        String prefix = "--" + name.toLowerCase(Locale.ROOT) + "=";
        for (String arg : args) {
            if (arg != null && arg.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                String value = arg.substring(prefix.length());
                return value.isEmpty() ? Optional.empty() : Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
