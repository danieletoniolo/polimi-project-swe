package it.polimi.ingsw.view.tui.screens.buildingScreens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.pickTile.PickTileFromBoard;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Building;
import it.polimi.ingsw.view.tui.screens.Panels;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

import java.util.List;

/**
 * Taking a face-up tile from the pile, by moving onto it.
 * <p>
 * It used to be "type the row and the column" of a grid drawn 21 tiles wide whatever the terminal,
 * and then the tile was looked up at row × column instead of at (row − 1) × 21 + column: row 2,
 * column 3 took the sixth tile, not the twenty-fourth. Here the pile is laid out as wide as the
 * terminal, and the tile taken is the one the cursor is on.
 *
 * @author Daniele Toniolo
 */
public class PickFromPile extends Building {
    private int picked = -1;

    /** The first row of tiles on screen, when the pile is taller than the room for it. */
    private int scroll;

    public PickFromPile() {
        super(null);
        options.clear();
    }

    private static List<ComponentView> tiles() {
        return MiniModel.getInstance().getViewablePile().getViewableComponents();
    }

    @Override
    public void readCommand(Parser parser) {
        picked = parser.pick(tiles().size());
    }

    @Override
    public Block body(int width, int height) {
        return body(width, height, Parser.asking());
    }

    @Override
    public Block body(int width, int height, Parser.Ask ask) {
        List<ComponentView> tiles = tiles();
        int perRow = Panels.tilesPerRow(width);
        // The parser moves the cursor up and down by however many tiles this row holds.
        Parser.cursorColumns(perRow);
        int at = ask instanceof Parser.Cursor cursor ? cursor.at() : -1;

        int allRows = Panels.tileRows(tiles.size(), width);
        int rows = Math.max(1, (height - 2) / ComponentView.getRowsToDraw());
        int atRow = Math.max(0, at) / perRow;
        scroll = Math.max(Math.min(scroll, atRow), atRow - rows + 1);

        String label = Text.BOLD + I18n.get("tui.pile") + Text.RESET + Text.DIM + "  "
                + I18n.get("tui.pileCount", tiles.size())
                + (allRows > rows ? "  " + I18n.get("tui.pileRows", scroll + 1, Math.min(allRows, scroll + rows), allRows) : "")
                + Text.RESET;
        return Block.column(1, Block.of(label), Panels.tiles(tiles, width, scroll, rows, at));
    }

    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.pickWhichTile");
    }

    @Override
    public TuiScreenView setNewScreen() {
        List<ComponentView> tiles = tiles();
        // An empty pile has nothing to move a cursor over; better to say so than to come back
        // to the main screen without a word.
        if (tiles.isEmpty()) {
            TuiScreenView back = new MainBuilding();
            back.setMessage(I18n.get("tui.pileNothing"));
            return back;
        }
        // Going back, or a pile that shrank under the cursor while it was being moved.
        if (picked < 0 || picked >= tiles.size()) {
            return new MainBuilding();
        }
        StatusEvent status = PickTileFromBoard.requester(Client.transceiver, new Object())
                .request(new PickTileFromBoard(MiniModel.getInstance().getUserID(), tiles.get(picked).getID()));
        TuiScreenView next = new MainBuilding();
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            next.setMessage(((Pota) status).errorMessage());
        }
        return next;
    }
}
