package it.polimi.ingsw.view.miniModel.good;


/**
 * Enum representing the different types of goods in the view.
 * Each good has an associated integer value and color codes for TUI representation.
 */
public enum GoodView {
    BLUE(1), GREEN(2), YELLOW(3), RED(4);

    private final int value;
    // ANSI color codes for TUI representation
    private final String blue =   "\033[34m";
    private final String green =  "\033[32m";
    private final String yellow = "\033[33m";
    private final String red =    "\033[31m";
    private final String reset =  "\033[0m";
    private final String Cell = "■";

    /**
     * Constructor for GoodView.
     * @param value the integer value associated with the good
     */
    GoodView(int value) {
        this.value = value;
    }

    /**
     * Gets the integer value associated with the good.
     * @return the value of the good
     */
    public int getValue() {
        return value;
    }

    /**
     * Returns the GoodView enum constant corresponding to the given integer value.
     *
     * @param value the integer value associated with the good
     * @return the GoodView constant matching the value
     * @throws IllegalArgumentException if no GoodView with the specified value exists
     */
    public static GoodView fromValue(int value) {
        for (GoodView good : values()) {
            if (good.value == value) {
                return good;
            }
        }
        throw new IllegalArgumentException("No GoodView with value " + value);
    }

    /**
     * Returns a string representation of the good for TUI display,
     * including the appropriate ANSI color codes.
     *
     * @return the colored string representation of the good for TUI
     */
    public String drawTui() {
        return switch (this) {
            case BLUE -> blue + Cell + reset;
            case GREEN -> green + Cell + reset;
            case YELLOW -> yellow + Cell + reset;
            case RED -> red + Cell + reset;
        };
    }
}


