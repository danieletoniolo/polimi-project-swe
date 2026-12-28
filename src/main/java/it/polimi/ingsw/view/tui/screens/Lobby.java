package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.lobby.clientToServer.PlayerReady;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.lobby.clientToServer.LeaveLobby;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.screens.lobbyScreens.Invite;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Represents the Lobby screen in the TUI.
 * Allows the user to set their ready status, leave the lobby, or close the program.
 */
public class Lobby implements TuiScreenView {
    /** Where inviting a friend is among the options. */
    private static final int INVITE = 2;

    private final boolean hosting = ClientBoot.hostedAt().isPresent();

    /**
     * List of available options in the lobby screen.
     */
    protected final ArrayList<String> options = new ArrayList<>();
    /**
     * The next screen to display after this one.
     */
    private TuiScreenView nextScreen;
    /**
     * The current lobby view model.
     */
    private final LobbyView currentLobbyView = MiniModel.getInstance().getCurrentLobby();
    /**
     * The index of the selected option.
     */
    private int selected;
    /**
     * Message to display to the user.
     */
    protected String message;

    /**
     * Constructs a new Lobby screen and initializes the options.
     */
    public Lobby() {
        options.add(I18n.get("tui.ready"));
        options.add(I18n.get("tui.notReady"));
        // Only from the machine the game is on: it is the one a friend has to reach.
        if (hosting) {
            options.add(I18n.get("online.inviteButton"));
        }
        options.add(I18n.get("tui.leave"));
        options.add(I18n.get("tui.closeProgram"));
    }

    /**
     * Reads the user's command from the parser and updates the selected option.
     *
     * @param parser the input parser
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
        // Where it is not offered, what comes after it is one place up.
        if (!hosting && selected >= INVITE) {
            selected++;
        }
    }

    /**
     * Handles the transition to a new screen based on the user's selection.
     *
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        StatusEvent status;
        switch (selected) {
            case 0, 1:
                // Request to set player status (ready/not ready)
                status = PlayerReady.requester(Client.transceiver, new Object()).request(new PlayerReady(MiniModel.getInstance().getUserID(), selected == 0));
                setMessage(null);
                if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                    setMessage(((Pota) status).errorMessage());
                }

                return nextScreen != null ? nextScreen : this;
            case INVITE:
                setMessage(I18n.get("online.making"));
                Frame.requestRedraw();
                TuiScreenView invite = new Invite(this);
                setMessage(null);
                return invite;
            case 3:
                // Request to leave the lobby
                status = LeaveLobby.requester(Client.transceiver, new Object()).request(new LeaveLobby(MiniModel.getInstance().getUserID(), MiniModel.getInstance().getCurrentLobby().getLobbyName()));
                if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                    setMessage(((Pota) status).errorMessage());
                    return this;
                }
                return new Menu();
            case 4:
                return ClosingProgram.leaving(this);
        }

        return this;
    }

    @Override
    public Block body(int width, int height) {
        List<String> rows = new ArrayList<>();
        for (Map.Entry<String, Boolean> player : currentLobbyView.getPlayers().entrySet()) {
            rows.add(player.getKey() + "  " + (player.getValue()
                    ? "\033[32m" + I18n.get("lobby.statusReady") + Text.RESET
                    : Text.DIM + I18n.get("lobby.statusNotReady") + Text.RESET));
        }
        rows.add("");
        rows.add(Text.DIM + currentLobbyView.getLevel().displayName() + "  ·  "
                + currentLobbyView.getNumberOfPlayers() + "/" + currentLobbyView.getMaxPlayer() + Text.RESET);
        return new Block(rows).boxed(Text.BOLD + currentLobbyView.title() + Text.RESET);
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the prompt line before user input.
     *
     * @return the prompt string
     */
    public String lineBeforeInput() {
        return I18n.get("tui.lobbyPrompt");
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
     * @return the TuiScreens enum value for Lobby
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Lobby;
    }

    /**
     * Sets the next screen to be displayed after this one.
     *
     * @param nextScreen the next TuiScreenView
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }
}
