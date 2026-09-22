package it.polimi.ingsw.view.miniModel.components.crewmembers;

import it.polimi.ingsw.view.miniModel.MiniModelObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Enum representing different types of crew members with their visual representations
 * and observer pattern implementation for GUI updates.
 * Each crew type has a unique value and can be rendered in both GUI and TUI modes.
 */
public enum CrewView {
    /** Human crew member (value: 0) */
    HUMAN(0),
    /** Brown alien crew member (value: 1) */
    BROWALIEN(1),
    /** Purple alien crew member (value: 2) */
    PURPLEALIEN(2),
    /** Uncolored alien crew member (value: 3) */
    UNCOLOREDALIEN(3);

    /** List of observers that react to changes in this crew view */
    private final List<MiniModelObserver> listeners = new ArrayList<>();
    /** Unique identifier value for this crew type */
    private final int value;
    /** ANSI color code for brown text in terminal */
    private final String brown = "\033[38;5;220m";
    /** ANSI color code for purple text in terminal */
    private final String purple = "\033[35m";
    /** ANSI reset code to return to default terminal color */
    private final String reset = "\033[0m";

    /**
     * Constructor for CrewView enum values.
     * @param value the unique identifier for this crew type
     */
    CrewView(int value) {
        this.value = value;
    }

    /**
     * Gets the unique identifier value for this crew type.
     * @return the integer value associated with this crew type
     */
    public int getValue() {
        return value;
    }


    /**
     * Adds an observer to the list of listeners that will be notified of changes.
     * @param listener the observer to add to the notification list
     */
    public void addListener(MiniModelObserver listener) {
        listeners.add(listener);
    }

    /**
     * Removes an observer from the list of listeners.
     * @param listener the observer to remove from the notification list
     */
    public void removeListener(MiniModelObserver listener) {
        listeners.remove(listener);
    }

    /**
     * Notifies all registered observers by calling their react() method.
     * This method is called internally when the crew view state changes.
     */
    private void notifyListeners() {
        for (MiniModelObserver listener : listeners) {
            listener.react();
        }
    }

    /**
     * Creates a CrewView instance from its corresponding integer value.
     * @param value the integer value representing the crew type
     * @return the CrewView enum constant that matches the given value
     * @throws IllegalArgumentException if no CrewView exists with the specified value
     */
    public static CrewView fromValue(int value) {
        for (CrewView crew : values()) {
            if (crew.value == value) {
                return crew;
            }
        }
        throw new IllegalArgumentException("No GoodView with value " + value);
    }

    /**
     * Renders the crew member as a text character for Terminal User Interface (TUI) display.
     * Returns colored ANSI text for aliens and a simple Unicode character for humans.
     * @return a string representation of the crew member with appropriate coloring for terminal display
     */
    public String drawTui() {
        return switch (this) {
            case HUMAN -> "☺";
            case BROWALIEN -> brown + "&" + reset;
            case PURPLEALIEN -> purple + "&" + reset;
            case UNCOLOREDALIEN -> "&";
        };
    }
}

