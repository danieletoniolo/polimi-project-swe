package it.polimi.ingsw.view.tui.frame;

import org.jline.utils.AttributedString;

/**
 * A line of terminal text, measured the way a terminal measures it.
 * <p>
 * Every drawing in the game is a string with colour escapes inside, and a string's length is not
 * its width: the escapes take none, a box-drawing character takes one, a wide one takes two. The
 * old screens padded with {@code length()} and literal spaces counted by hand, and twenty copies
 * of a regex stripped the escapes before counting. The terminal library already knows how wide a
 * string is; this asks it.
 *
 * @author Daniele Toniolo
 */
public final class Text {
    public static final String RESET = "\033[0m";
    public static final String BOLD = "\033[1m";
    public static final String DIM = "\033[2m";

    private Text() {
    }

    /** How many columns this takes on screen. */
    public static int width(String ansi) {
        return ansi == null ? 0 : AttributedString.fromAnsi(ansi).columnLength();
    }

    /** The same text with its colours taken out. */
    public static String strip(String ansi) {
        return ansi == null ? "" : AttributedString.fromAnsi(ansi).toString();
    }

    /**
     * Exactly that many columns: cut if longer, filled with spaces if shorter. Colours are closed
     * first, so the filling never inherits one.
     */
    public static String pad(String ansi, int width) {
        if (width <= 0) {
            return "";
        }
        String text = ansi == null ? "" : ansi;
        AttributedString measured = AttributedString.fromAnsi(text);
        int length = measured.columnLength();
        String close = text.contains("\033") ? RESET : "";
        if (length > width) {
            return measured.columnSubSequence(0, width).toAnsi() + close;
        }
        return text + close + " ".repeat(width - length);
    }

    /** Like {@link #pad}, but cut with an ellipsis, so it is clear something is missing. */
    public static String fit(String ansi, int width) {
        if (width(ansi) <= width || width < 2) {
            return pad(ansi, width);
        }
        return pad(AttributedString.fromAnsi(ansi).columnSubSequence(0, width - 1).toAnsi() + RESET + "…", width);
    }

    /** In the middle of that many columns. */
    public static String center(String ansi, int width) {
        int free = Math.max(0, width - width(ansi));
        return pad(" ".repeat(free / 2) + ansi, width);
    }

    /** Text on a background that survives the resets inside it. */
    public static String lit(String ansi, String background) {
        return background + ansi.replace(RESET, RESET + background) + RESET;
    }
}
