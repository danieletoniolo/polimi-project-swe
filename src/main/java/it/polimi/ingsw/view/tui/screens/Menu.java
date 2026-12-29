package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.menuScreens.ChooseNumberPlayers;
import it.polimi.ingsw.view.tui.frame.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the main menu screen in the TUI (Text User Interface).
 * Allows the user to view available lobbies, create a new lobby, reload lobbies, or close the program.
 * Handles user input and navigation between different screens.
 */
public class Menu implements TuiScreenView {
    /**
     * List of menu options displayed to the user.
     */
    protected final ArrayList<String> options = new ArrayList<>();

    /**
     * Index of the currently selected menu option.
     */
    protected int selected;
    /**
     * Message to be displayed to the user (e.g., errors or notifications).
     */
    protected String message;

    /**
     * Maximum number of players allowed in a lobby.
     */
    protected static int maxPlayers;
    /**
     * Level of the lobby or menu (usage context-specific).
     */
    protected int level;

    /**
     * Constructs the Menu, initializing the options list with available lobbies and actions.
     */
    public Menu() {
        int i = 0;
        for (LobbyView lobby : MiniModel.getInstance().getLobbiesView()) {
            i++;
            options.add(I18n.get("tui.joinLobby", i, lobby.title(),
                    lobby.getNumberOfPlayers() + "/" + lobby.getMaxPlayer(), lobby.getLevel().displayName()));
        }
        options.add(I18n.get("tui.createLobby"));
        options.add(I18n.get("tui.reloadLobbies"));
        options.add(I18n.get("connect.backToStart"));
        options.add(I18n.get("tui.closeProgram"));
    }

    /**
     * Reads the user's command from the parser and updates the selected option.
     *
     * @param parser the parser used to read user input
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
    }

    /**
     * Returns the line to be displayed before the input prompt.
     *
     * @return a string describing the section before input
     */
    public String lineBeforeInput(){
        return I18n.get("tui.availableLobbies");
    }

    /**
     * Determines and returns the next screen based on the user's selection.
     *
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        if (selected == options.size() - 4) {
            return new ChooseNumberPlayers();
        }

        if (selected == options.size() - 3) {
            // Request refresh Lobbies
            return new Menu();
        }

        if (selected == options.size() - 2) {
            ClientBoot.startOver();
            return new Connect();
        }

        if (selected == options.size() - 1) {
            return ClosingProgram.leaving(this);
        }

        if (selected >= 0 && selected < MiniModel.getInstance().getLobbiesView().size()) {
            // Join the selected lobby
            StatusEvent status = JoinLobby.requester(Client.transceiver, new Object())
                    .request(new JoinLobby(MiniModel.getInstance().getUserID(), MiniModel.getInstance().getLobbiesView().get(selected).getLobbyName()));
            if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                setMessage(((Pota) status).errorMessage());
                return this;
            }

            return new Lobby();
        }

        return this;
    }

    @Override
    public Block body(int width, int height) {
        return Block.of(I18n.get("tui.welcome", MiniModel.getInstance().getNickname()));
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Sets the message to be displayed to the user.
     *
     * @param message the message to display
     */
    @Override
    public synchronized void setMessage(String message) {
        this.message = message;
    }

    /**
     * Returns the type of this TUI screen.
     *
     * @return the TuiScreens enum value representing this screen
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Menu;
    }

    /**
     * Sets the next screen to be displayed. (Currently not implemented)
     *
     * @param nextScreen the next TuiScreenView to display
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {

    }
}
