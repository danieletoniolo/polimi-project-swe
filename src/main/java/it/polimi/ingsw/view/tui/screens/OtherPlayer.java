package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the TUI screen for viewing another player's information.
 * Displays the player's ship, discard/reserved pile, and other relevant data.
 */
public class OtherPlayer implements TuiScreenView {
    /** List of available options for this screen. */
    private final ArrayList<String> options = new ArrayList<>(List.of(I18n.get("common.back")));

    /** Reference to the previous screen. */
    private final TuiScreenView oldScreen;
    /** Message to display on the screen. */
    protected String message;
    /** The next screen to display, if set. */
    private TuiScreenView nextScreen;

    /** The player whose data is being viewed. */
    private final PlayerDataView playerToView;

    /**
     * Constructs a new OtherPlayer screen.
     * @param playerToView the player whose data will be shown
     * @param oldScreen the previous screen to return to
     */
    public OtherPlayer(PlayerDataView playerToView, TuiScreenView oldScreen) {
        this.playerToView = playerToView;
        this.oldScreen = oldScreen;
    }

    /**
     * Gets the player whose data is being viewed.
     * @return the PlayerDataView instance
     */
    public PlayerDataView getPlayerToView() {
        return playerToView;
    }

    /**
     * Reads a command from the user using the provided parser.
     * @param parser the input parser
     */
    @Override
    public void readCommand(Parser parser) {
        parser.getCommand(options);
    }

    /**
     * Determines and returns the next screen to display.
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        if (nextScreen != null) {
            return nextScreen;
        }
        return oldScreen;
    }

    @Override
    public Block body(int width, int height) {
        return Panels.shipWithPlayer(playerToView.getShip(), playerToView, playerToView.getShip(), width, height);
    }

    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.commands");
    }

    @Override
    public String title() {
        return I18n.get("common.viewShipShort", playerToView.getUsername());
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Sets a message to be displayed on this and the previous screen.
     * @param message the message to display
     */
    @Override
    public synchronized void setMessage(String message) {
        this.message = message;
        oldScreen.setMessage(message);
    }

    /**
     * Gets the type of this TUI screen.
     * @return the TuiScreens enum value for this screen
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.OtherPlayer;
    }

    /**
     * Sets the next screen to be displayed after this one.
     * @param nextScreen the next TuiScreenView
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }
}
