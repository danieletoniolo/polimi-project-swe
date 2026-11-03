package it.polimi.ingsw.view.tui.screens.buildingScreens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.placeTile.PlaceTileToSpaceship;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Building;
import it.polimi.ingsw.view.tui.screens.Panels;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

/**
 * Placing the tile in hand on the ship, by moving onto the cell it goes in.
 * <p>
 * It was "type the row and the column", read off the numbers round the ship's drawing; the
 * cursor sits on the cell instead, so what is placed is what is seen.
 *
 * @author Daniele Toniolo
 */
public class PlaceOnShip extends Building {
    private int picked = -1;

    public PlaceOnShip() {
        super(null);
        options.clear();
    }

    private SpaceShipView ship() {
        return clientPlayer.getShip();
    }

    @Override
    public void readCommand(Parser parser) {
        SpaceShipView ship = ship();
        Parser.cursorColumns(ship.getCols());
        picked = parser.pick(ship.getRows() * ship.getCols(), ship.getRows() / 2 * ship.getCols() + ship.getCols() / 2);
    }

    @Override
    public Block body(int width, int height) {
        return body(width, height, Parser.asking());
    }

    @Override
    public Block body(int width, int height, Parser.Ask ask) {
        SpaceShipView ship = ship();
        Parser.cursorColumns(ship.getCols());
        int[] cell = Panels.cell(ship, ask);
        Block drawn = cell == null ? Panels.ship(ship) : Panels.ship(ship, cell[0], cell[1]);
        Block hand = Block.column(0, Block.of(Text.DIM + I18n.get("tui.hand") + Text.RESET), Panels.tile(clientPlayer.getHand()));
        return Panels.first(width, height, Block.row(Panels.GAP, drawn, hand), Block.column(1, hand, drawn));
    }

    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.placeWhere");
    }

    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView next = new MainBuilding();
        if (picked < 0) {
            return next;
        }
        SpaceShipView ship = ship();
        int row = picked / ship.getCols() + SpaceShipView.ROW_OFFSET;
        int col = picked % ship.getCols() + SpaceShipView.COL_OFFSET;
        StatusEvent status = PlaceTileToSpaceship.requester(Client.transceiver, new Object())
                .request(new PlaceTileToSpaceship(MiniModel.getInstance().getUserID(), row, col));
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            next.setMessage(((Pota) status).errorMessage());
        }
        return next;
    }
}
