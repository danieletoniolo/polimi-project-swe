package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract class representing a reward screen in the TUI.
 * Handles the display of options, player information, and navigation between screens.
 */
public abstract class Reward implements TuiScreenView {
    /** List of selectable options for the user. */
    private final ArrayList<String> options = new ArrayList<>();
    /** Index of the currently selected option. */
    protected int selected;
    /** Message to be displayed to the user. */
    private String message;
    /** Reference to the next screen to be displayed. */
    protected TuiScreenView nextScreen;

    /** Board view instance for drawing the board. */
    private final BoardView boardView = MiniModel.getInstance().getBoardView();
    /** List of players sorted by coins (descending). */
    protected final List<PlayerDataView> sortedPlayers;

    /**
     * Constructs a Reward screen with additional options.
     * @param otherOptions List of extra options to be added to the screen.
     */
    public Reward(List<String> otherOptions) {
        if (otherOptions != null && !otherOptions.isEmpty()) options.addAll(otherOptions);

        options.add(I18n.get("tui.viewYourShip"));
        for (PlayerDataView p : MiniModel.getInstance().getOtherPlayers()) {
            options.add(I18n.get("common.viewShip", p.drawLineTui(0)));
        }
        options.add(I18n.get("tui.closeProgram"));


        sortedPlayers = new ArrayList<>();

        sortedPlayers.add(MiniModel.getInstance().getClientPlayer());
        sortedPlayers.addAll(MiniModel.getInstance().getOtherPlayers());
        sortedPlayers.sort((p1, p2) -> Integer.compare(p2.getCoins(), p1.getCoins()));

    }

    /**
     * Reads the user's command input and updates the selected option.
     * @param parser The parser used to interpret user input.
     */
    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(options);
    }

    /**
     * Determines and returns the next screen based on the selected option.
     * @return The next TuiScreenView to display, or null if no transition.
     */
    @Override
    public TuiScreenView setNewScreen() {
        if (selected == options.size() - 2 - MiniModel.getInstance().getOtherPlayers().size()) {
            return new OtherPlayer(MiniModel.getInstance().getClientPlayer(), this);
        }

        if ((selected < options.size() - 1) && (selected >= options.size() - 1 - MiniModel.getInstance().getOtherPlayers().size())) {
            int i = selected - (options.size() - MiniModel.getInstance().getOtherPlayers().size() - 1);

            return new OtherPlayer(MiniModel.getInstance().getOtherPlayers().get(i), this);
        }

        if (selected == options.size() - 1) {
            return ClosingProgram.leaving(this);
        }

        return null;
    }

    /**
     * Sets the message to be displayed on the screen.
     * @param message The message to display.
     */
    @Override
    public synchronized void setMessage(String message) {
        this.message = message;
    }

    /**
     * Returns the type of this TUI screen.
     * @return The TuiScreens enum value for this screen.
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Reward;
    }

    /**
     * Sets the next screen to be displayed after this one.
     * @param nextScreen The next TuiScreenView.
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
        this.nextScreen = nextScreen;
    }

    @Override
    public Block body(int width, int height) {
        List<String> ranking = new ArrayList<>();
        for (PlayerDataView p : sortedPlayers) {
            ranking.add(Text.BOLD + p.drawLineTui(0) + Text.RESET + "  " + I18n.get("tui.coins", p.getCoins()));
        }
        Block board = Panels.board(boardView);
        Block players = new Block(ranking);
        return Panels.first(width, height, Block.row(Panels.GAP, board, players), Block.column(1, board, players));
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the prompt line shown before user input.
     * @return The prompt string.
     */
    public String lineBeforeInput() {
        return I18n.get("tui.selectOption");
    }
}
