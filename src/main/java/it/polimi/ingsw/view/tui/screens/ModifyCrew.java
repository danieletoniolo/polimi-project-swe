package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract class representing a TUI screen for modifying the crew.
 * Handles the display and navigation logic for the crew modification screen,
 * including options for viewing other players' spaceships and closing the program.
 */
public abstract class ModifyCrew implements TuiScreenView {
    /**
     * List of available options for the user.
     */
    protected ArrayList<String> options = new ArrayList<>();

    /**
     * Index of the currently selected option.
     */
    protected int selected;
    /**
     * Message to display to the user.
     */
    protected String message;
    /**
     * Reference to the next screen to display.
     */
    protected TuiScreenView nextScreen;

    /**
     * Reference to the client's spaceship view.
     */
    protected final SpaceShipView spaceShipView = MiniModel.getInstance().getClientPlayer().getShip();
    /**
     * Reference to the client's player data view.
     */
    protected final PlayerDataView clientPlayer = MiniModel.getInstance().getClientPlayer();

    /**
     * Constructs a ModifyCrew screen with additional options.
     * Adds options for viewing other players' spaceships and closing the program.
     *
     * @param otherOptions Additional options to display.
     */
    public ModifyCrew(List<String> otherOptions) {
        if (otherOptions != null && !otherOptions.isEmpty()) options.addAll(otherOptions);

        for (PlayerDataView p : MiniModel.getInstance().getOtherPlayers()) {
            options.add(I18n.get("common.viewShip", p.drawLineTui(0)));
        }
        options.add(I18n.get("tui.closeProgram"));

    }

    /**
     * Reads the user's command input and updates the selected option.
     *
     * @param parser The parser to read user input.
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
    }

    /**
     * Determines and returns the next screen based on the user's selection.
     *
     * @return The next TuiScreenView to display.
     */
    @Override
    public TuiScreenView setNewScreen() {
        if ((selected < options.size() - 1) && (selected >= options.size() - 1 - MiniModel.getInstance().getOtherPlayers().size())) {
            int i = selected - (options.size() - MiniModel.getInstance().getOtherPlayers().size() - 1);

            return new OtherPlayer(MiniModel.getInstance().getOtherPlayers().get(i), this);
        }

        if (selected == options.size() - 1) {
            return ClosingProgram.leaving(this);
        }

        if (selected < 0 || selected >= options.size()) {
            return this;
        }

        return null;
    }

    /**
     * Sets the message to be displayed on the screen.
     *
     * @param message The message to display.
     */
    @Override
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Returns the type of this TUI screen.
     *
     * @return The TuiScreens enum value for ModifyCrew.
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.ModifyCrew;
    }

    @Override
    public Block body(int width, int height) {
        return Panels.shipWithPlayer(spaceShipView, clientPlayer, spaceShipView, width, height);
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the line to display before the input prompt.
     *
     * @return The string to display before input.
     */
    public String lineBeforeInput() {
        return I18n.get("tui.commands");
    }

    /**
     * Sets the next screen to be displayed.
     *
     * @param nextScreen The next TuiScreenView.
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }
}
