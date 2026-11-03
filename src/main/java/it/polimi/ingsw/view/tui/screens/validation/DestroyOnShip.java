package it.polimi.ingsw.view.tui.screens.validation;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Panels;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.Validation;
import org.javatuples.Pair;

import java.util.List;

/**
 * Taking a tile off a ship that is not valid as built, by moving onto it.
 * <p>
 * It was "type the row and the column" too; and when the cell was empty, the message saying so
 * was set on this screen and then this screen was left, so nobody ever read it.
 *
 * @author Daniele Toniolo
 */
public class DestroyOnShip extends Validation {
    private final TuiScreenView oldScreen;
    private int picked = -1;

    /**
     * @param oldScreen the screen to go back to, which keeps the ship as it is being edited
     */
    public DestroyOnShip(TuiScreenView oldScreen) {
        super(List.of(""));
        options.clear();
        this.oldScreen = oldScreen;
    }

    @Override
    public void readCommand(Parser parser) {
        Parser.cursorColumns(spaceShipView.getCols());
        int cols = spaceShipView.getCols();
        picked = parser.pick(spaceShipView.getRows() * cols, spaceShipView.getRows() / 2 * cols + cols / 2);
    }

    @Override
    public Block body(int width, int height) {
        return body(width, height, Parser.asking());
    }

    @Override
    public Block body(int width, int height, Parser.Ask ask) {
        Parser.cursorColumns(spaceShipView.getCols());
        int[] cell = Panels.cell(spaceShipView, ask);
        Block drawn = cell == null ? Panels.ship(spaceShipView) : Panels.ship(spaceShipView, cell[0], cell[1]);
        Block side = Block.column(1, Panels.player(MiniModel.getInstance().getClientPlayer()), Panels.reserved(
                MiniModel.getInstance().getClientPlayer().getShip()));
        return Panels.first(width, height, Block.row(Panels.GAP, drawn, side), drawn);
    }

    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.destroyWhich");
    }

    @Override
    public TuiScreenView setNewScreen() {
        if (picked < 0) {
            return oldScreen;
        }
        int row = picked / spaceShipView.getCols() + SpaceShipView.ROW_OFFSET;
        int col = picked % spaceShipView.getCols() + SpaceShipView.COL_OFFSET;
        try {
            spaceShipView.removeComponent(row, col);
            destroyTiles.add(new Pair<>(row, col));
        } catch (Exception _) {
            oldScreen.setMessage(I18n.get("tui.invalidCoordinatesRetry"));
        }
        return oldScreen;
    }
}
