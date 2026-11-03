package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import org.javatuples.Pair;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.components.*;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.timer.TimerView;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract class representing a building screen in the TUI.
 * Handles the display and interaction logic for the building phase,
 * including options, player data, decks, and timer.
 */
public abstract class Building implements TuiScreenView {
    /** List of selectable options for the user. */
    protected final ArrayList<String> options = new ArrayList<>();
    /** Total number of lines to be displayed on the screen. */
    /** Message to be shown to the user. */
    protected String message;
    /** Reference to the client player data. */
    protected final PlayerDataView clientPlayer = MiniModel.getInstance().getClientPlayer();
    /** Pair containing deck views and their visibility status. */
    protected final Pair<DeckView[], Boolean[]> decksView;
    /** Reference to the timer view. */
    private final TimerView timerView = MiniModel.getInstance().getTimerView();
    /** Index of the currently selected option. */
    protected int selected;

    /**
     * Constructs a Building screen with additional options.
     * @param otherOptions List of extra options to be added to the screen.
     */
    public Building(List<String> otherOptions) {
        this.decksView = MiniModel.getInstance().getDeckViews();

        if (otherOptions != null && !otherOptions.isEmpty()) options.addAll(otherOptions);
        for (PlayerDataView p : MiniModel.getInstance().getOtherPlayers()) {
            options.add(I18n.get("common.viewShip", p.drawLineTui(0)));
        }
        options.add(I18n.get("tui.closeProgram"));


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
        if ((selected < options.size() - 1) && (selected >= options.size() - 1 - MiniModel.getInstance().getOtherPlayers().size())) {
            int i = selected - (options.size() - MiniModel.getInstance().getOtherPlayers().size() - 1);

            return new OtherPlayer(MiniModel.getInstance().getOtherPlayers().get(i), this);
        }

        if (selected == options.size() - 1) {
            return ClosingProgram.leaving(this);
        }

        if (getType() != TuiScreens.MainBuilding && selected < 0 || selected >= options.size()) {
            return this;
        }

        return null;
    }

    /**
     * Returns the type of this TUI screen.
     * @return The TuiScreens enum value representing this screen.
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Building;
    }

    @Override
    public Block body(int width, int height) {
        Block ship = Panels.ship(clientPlayer.getShip());
        Block hand = Block.column(0, Block.of(Text.DIM + I18n.get("tui.hand") + Text.RESET), Panels.tile(clientPlayer.getHand()));
        // Who you are and what you have are in the title bar; here only what you hold.
        Block side = Block.column(1, Panels.reserved(clientPlayer.getShip()), hand);
        Block decks = decks();

        // Ship, what you hold, the decks: side by side if they fit, then less and less so.
        // The decks on this screen are face down, so when they do not fit drawn, one line saying
        // which are free tells as much; looking at one is a command of its own.
        Block decksLine = decksLine();
        Block main = Panels.first(width, height - 4,
                Block.row(Panels.GAP, ship, side, decks),
                Block.row(Panels.GAP, ship, Block.column(1, side, decks)),
                Block.row(Panels.GAP, ship, Block.column(1, side, decksLine)),
                Block.column(1, ship, Block.row(Panels.GAP, side, decksLine)),
                Block.row(Panels.GAP, ship, side));

        List<ComponentView> tiles = MiniModel.getInstance().getViewablePile().getViewableComponents();
        // Short of room, the clock and the pile share one line over the ship; the tiles of the
        // pile are a command away, and so are the decks.
        if (height - main.height() < 4) {
            String summary = status() + Text.DIM + "  ·  " + Text.RESET + I18n.get("tui.pileCount", tiles.size());
            return Block.column(0, Block.of(Text.fit(summary, width)), main);
        }

        // The pile gets the rows left over: all of it if there is room, a few rows if not.
        Block status = Block.of(status());
        int allRows = Panels.tileRows(tiles.size(), width);
        int room = (height - main.height() - status.height() - 3) / ComponentView.getRowsToDraw();
        int rows = Math.min(allRows, room);
        String more = rows <= 0 ? ": " + I18n.get("tui.pileHidden")
                : rows < allRows ? " " + I18n.get("tui.pileMore", allRows - rows) : "";
        String label = Text.BOLD + I18n.get("tui.pile") + Text.RESET + Text.DIM + "  "
                + I18n.get("tui.pileCount", tiles.size()) + more + Text.RESET;
        Block pile = tiles.isEmpty() || rows <= 0 ? Block.of(label)
                : Block.column(0, Block.of(label), Panels.tiles(tiles, width, 0, rows, -1));

        return Block.column(1, status, pile, main);
    }

    /** The clock and what is left to draw, on one line. */
    private String status() {
        String hidden = I18n.get("tui.hiddenTiles", MiniModel.getInstance().getNumberViewableComponents());
        if (!clientPlayer.getShip().getLevel().equals(LevelView.SECOND)) {
            return hidden;
        }
        return timerView.drawLineTui(0) + "  ·  " + timerView.drawLineTui(1) + "  ·  " + hidden;
    }

    /** Which little decks nobody is holding, on one line. */
    private Block decksLine() {
        if (!clientPlayer.getShip().getLevel().equals(LevelView.SECOND)) {
            return Block.EMPTY;
        }
        StringBuilder free = new StringBuilder();
        for (int j = 0; j < decksView.getValue1().length; j++) {
            if (Boolean.TRUE.equals(decksView.getValue1()[j])) {
                free.append(free.isEmpty() ? "" : "  ").append(j + 1);
            }
        }
        return Block.of(Text.DIM + (free.isEmpty() ? I18n.get("tui.decksNone")
                : I18n.get("tui.decksFree", free.toString())) + Text.RESET);
    }

    /** The three little decks of a second-level flight, the ones nobody holds drawn. */
    private Block decks() {
        if (!clientPlayer.getShip().getLevel().equals(LevelView.SECOND) || decksView.getValue0()[0] == null) {
            return Block.EMPTY;
        }
        Block[] drawn = new Block[decksView.getValue0().length];
        for (int j = 0; j < drawn.length; j++) {
            Block deck = decksView.getValue1()[j] ? Panels.deck(decksView.getValue0()[j]) : Block.EMPTY;
            drawn[j] = Block.column(0, Block.of(Text.DIM + I18n.get("tui.deck", j + 1) + Text.RESET), deck);
        }
        return Block.row(2, drawn);
    }

    @Override
    public String message() {
        return message;
    }

    /**
     * Returns the line to be displayed before the input prompt.
     * @return The string to show before user input.
     */
    public String lineBeforeInput(){
        return I18n.get("tui.commands");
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
     * Sets the next screen to be displayed.
     * @param nextScreen The next TuiScreenView to display.
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {

    }
}
