package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.player.PlaceMarker;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.buildingScreens.MainBuilding;
import it.polimi.ingsw.view.tui.screens.buildingScreens.WatchingBuilding;
import it.polimi.ingsw.view.tui.frame.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * The ChoosePosition class represents a TUI screen where the player can choose a starting position
 * or perform building actions in the game. It manages user input, validates the selected position,
 * and handles transitions to other screens based on the game state.
 */
public class ChoosePosition implements TuiScreenView {
    /** List of selectable options for the user. */
    private final ArrayList<String> options = new ArrayList<>();

    /** The next screen to transition to after this one. */
    private TuiScreenView nextScreen;

    /** Reference to the board view for rendering. */
    private final BoardView boardView = MiniModel.getInstance().getBoardView();
    /** The currently selected option index. */
    private int selected;
    /** Message to display to the user (e.g., errors). */
    private String message;

    /**
     * Constructs a ChoosePosition screen.
     * @param isBuilding true if the screen is for building actions, false otherwise
     */
    public ChoosePosition(boolean isBuilding) {
        options.add("1");
        options.add("2");
        options.add("3");
        options.add("4");

        if (isBuilding) {
            options.add(I18n.get("common.back"));
        }


    }

    /**
     * Reads the user's command from the parser and updates the selected option.
     * @param parser the input parser
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
    }

    /**
     * Handles the logic for transitioning to a new screen based on the user's selection.
     * Validates the selected position and manages error messages.
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        if (selected == 4) {
            return new MainBuilding();
        }

        // Validate the selected position
        StatusEvent status = PlaceMarker.requester(Client.transceiver, new Object()).request(new PlaceMarker(MiniModel.getInstance().getUserID(), selected));
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            setMessage(((Pota) status).errorMessage());
            return this;
        }

        // If the position is valid, end the turn
        status = EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(MiniModel.getInstance().getUserID()));
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            setMessage(((Pota) status).errorMessage());
            return this;
        }

        if (nextScreen == null) {
            return new WatchingBuilding();
        }
        return nextScreen;
    }

    /**
     * Sets the message to be displayed to the user.
     * @param message the message string
     */
    @Override
    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public Block body(int width, int height) {
        return Panels.board(boardView);
    }

    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.choosePosition");
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the type of this TUI screen.
     * @return the TuiScreens enum value for this screen
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.ChoosePosition;
    }

    /**
     * Sets the next screen to transition to after this one.
     * @param nextScreen the next TuiScreenView
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }
}
