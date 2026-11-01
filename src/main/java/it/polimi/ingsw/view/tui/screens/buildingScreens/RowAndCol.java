package it.polimi.ingsw.view.tui.screens.buildingScreens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.game.clientToServer.placeTile.PlaceTileToSpaceship;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.view.miniModel.MiniModel;
import org.javatuples.Pair;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Building;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

/**
 * Placing the tile in hand on the ship, by typing where: the ship's rows and columns are numbered
 * on its drawing. Taking a tile from the pile used to be typed here too; it has a cursor of its
 * own now, in {@link PickFromPile}.
 */
public class RowAndCol extends Building {
    /** The row and column typed. */
    private Pair<Integer, Integer> rowAndCol;

    public RowAndCol() {
        super(null);
        options.clear();
        options.add("");
    }

    @Override
    public void readCommand(Parser parser) {
        rowAndCol = parser.getRowAndCol(I18n.get("tui.typeCoordinates"));
    }

    @Override
    public TuiScreenView setNewScreen() {
        StatusEvent status = PlaceTileToSpaceship.requester(Client.transceiver, new Object())
                .request(new PlaceTileToSpaceship(MiniModel.getInstance().getUserID(), rowAndCol.getValue0() - 1, rowAndCol.getValue1() - 1));
        TuiScreenView next = new MainBuilding();
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            next.setMessage(((Pota) status).errorMessage());
        }
        return next;
    }
}
