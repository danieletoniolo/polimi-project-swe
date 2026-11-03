package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.GiveUp;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract class representing the main game screen for the TUI (Text User Interface).
 * Handles the display and interaction logic for the cards game, including options for viewing spaceships,
 * giving up, and closing the program.
 */
public abstract class CardsGame implements TuiScreenView {
    /**
     * List of selectable options for the user.
     */
    protected ArrayList<String> options = new ArrayList<>();

    /**
     * Index of the currently selected option.
     */
    protected int selected;
    /**
     * Message to be displayed on the screen.
     */
    protected static String message;
    /**
     * The spaceship view currently being displayed.
     */
    protected static SpaceShipView spaceShipView;
    /**
     * The next screen to be shown after this one.
     */
    protected TuiScreenView nextScreen;

    /**
     * Reference to the board view.
     */
    protected BoardView boardView = MiniModel.getInstance().getBoardView();
    /**
     * Reference to the client player's data.
     */
    protected PlayerDataView clientPlayer = MiniModel.getInstance().getClientPlayer();
    /**
     * Reference to the shuffled deck view.
     */
    protected DeckView shuffledDeckView = MiniModel.getInstance().getShuffledDeckView();

    /**
     * Constructs a new CardsGame screen, initializing options and calculating the total lines to draw.
     * @param otherOptions Additional options to be included in the options list.
     */
    public CardsGame(List<String> otherOptions) {
        if (otherOptions != null && !otherOptions.isEmpty()) options.addAll(otherOptions);

        for (PlayerDataView p : MiniModel.getInstance().getOtherPlayers()) {
            options.add(I18n.get("common.viewShip", p.drawLineTui(0)));
        }
        options.add(I18n.get("tui.giveUp"));
        options.add(I18n.get("tui.closeProgram"));

    }

    /**
     * Reads the user's command from the parser and updates the selected option.
     * @param parser The parser handling user input.
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
    }

    /**
     * Determines and returns the next screen based on the user's selection.
     * Handles viewing other players, giving up, and closing the program.
     * @return The next TuiScreenView to display.
     */
    @Override
    public TuiScreenView setNewScreen() {
        if ((selected < options.size() - 2) && (selected >= options.size() - 2 - MiniModel.getInstance().getOtherPlayers().size())) {
            int i = selected - (options.size() - MiniModel.getInstance().getOtherPlayers().size() - 2);

            return new OtherPlayer(MiniModel.getInstance().getOtherPlayers().get(i), this);
        }

        if (selected == options.size() - 2) {
            // Send a request to give up
            StatusEvent status = GiveUp.requester(Client.transceiver, new Object()).request(new GiveUp(MiniModel.getInstance().getUserID()));
            if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                setMessage(((Pota) status).errorMessage());
            }
            return this;
        }

        if (selected == options.size() - 1) {
            return ClosingProgram.leaving(this);
        }

        if (selected < 0 || selected >= options.size()) {
            return this;
        }

        return null;
    }

    @Override
    public Block body(int width, int height) {
        if (spaceShipView == null) {
            spaceShipView = clientPlayer.getShip();
        }
        Block board = Panels.board(boardView);
        Block deck = Panels.deck(shuffledDeckView);
        Block ship = Panels.ship(spaceShipView);
        Block side = Block.column(1, Panels.player(clientPlayer), Panels.reserved(spaceShipView));

        // From everything side by side down to everything stacked, whichever fits first.
        return Panels.first(width, height,
                Block.row(Panels.GAP, ship, side, Block.column(1, board, deck)),
                Block.column(1, Block.row(Panels.GAP, board, deck), Block.row(Panels.GAP, ship, side)),
                Block.row(Panels.GAP, ship, Block.column(1, deck, side)),
                Block.row(Panels.GAP, ship, deck),
                // Narrower than a ship and a card side by side: the card says what it says on one line.
                Block.column(0, Block.of(Text.fit(Panels.cardLine(shuffledDeckView.getDeck().peek()), width)), ship));
    }

    /** Whose turn it is goes in the title bar, where it is seen first and takes no rows. */
    @Override
    public String title() {
        PlayerDataView currentPlayer = MiniModel.getInstance().getCurrentPlayer();
        String turn = currentPlayer == null || currentPlayer.equals(clientPlayer) ? I18n.get("tui.yourTurn")
                : I18n.get("tui.playerTurn", currentPlayer.drawLineTui(0));
        return TuiScreenView.super.title() + "  ·  " + Text.BOLD + turn + Text.RESET;
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the line to be displayed before the input prompt.
     * @return The command prompt line.
     */
    public String lineBeforeInput() {
        return I18n.get("tui.commands");
    }

    /**
     * Sets the message to be displayed on the screen.
     * @param message The message to display.
     */
    @Override
    public synchronized void setMessage(String message) {
        CardsGame.message = message;
    }

    /**
     * Returns the type of the TUI screen.
     * @return The TuiScreens enum value representing this screen.
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Game;
    }

    /**
     * Sets the next screen to be displayed after this one.
     * @param nextScreen The next TuiScreenView.
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }
}
