package it.polimi.ingsw.model.state;

import it.polimi.ingsw.model.player.PlayerColor;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.good.Good;
import it.polimi.ingsw.model.good.GoodType;
import it.polimi.ingsw.model.spaceship.Battery;
import it.polimi.ingsw.model.spaceship.Storage;
import it.polimi.ingsw.model.spaceship.ConnectorType;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Handler holds the rules that decide what a move costs. Both cases here were reachable from an
 * ordinary client.
 */
class HandlerTest {

    /** The cell the ship's own tests use, so it is known to be a valid spot. */
    private static final int ROW = 6;
    private static final int COLUMN = 7;

    private static PlayerData playerWithBattery(int batteryId, int energy) {
        SpaceShip ship = new SpaceShip(Level.SECOND, PlayerColor.BLUE);
        ConnectorType[] connectors = {
                ConnectorType.SINGLE, ConnectorType.SINGLE, ConnectorType.SINGLE, ConnectorType.SINGLE
        };
        ship.placeComponent(new Battery(batteryId, connectors, energy), ROW, COLUMN);
        return new PlayerData("p", "123e4567-e89b-12d3-a456-426614174001", PlayerColor.BLUE, ship);
    }

    @Test
    void loseBatteries_takesOneCellPerEntryInTheList() {
        PlayerData player = playerWithBattery(1, 3);
        int before = player.getSpaceShip().getBattery(1).getEnergyNumber();

        // Naming the same battery twice must cost two cells. The loop used to run once per
        // entry and then drain the counted total each time, so this took the count squared:
        // four cells for a battery that only had three.
        Handler.loseBatteries(player, List.of(1, 1), 2);

        assertEquals(before - 2, player.getSpaceShip().getBattery(1).getEnergyNumber());
    }

    @Test
    void loseBatteries_takesOneCellForOneEntry() {
        PlayerData player = playerWithBattery(1, 3);
        int before = player.getSpaceShip().getBattery(1).getEnergyNumber();

        Handler.loseBatteries(player, List.of(1), 1);

        assertEquals(before - 1, player.getSpaceShip().getBattery(1).getEnergyNumber());
    }

    @Test
    void loseGoods_checksEveryGoodOfferedNotJustTheFirstHalf() {
        SpaceShip ship = new SpaceShip(Level.SECOND, PlayerColor.BLUE);
        ConnectorType[] connectors = {
                ConnectorType.SINGLE, ConnectorType.SINGLE, ConnectorType.SINGLE, ConnectorType.SINGLE
        };
        // A component has to touch the hull already there, so these chain out from (6, 7).
        Storage yellow = new Storage(10, connectors, false, 4);
        Storage blue = new Storage(12, connectors, false, 2);
        ship.placeComponent(yellow, ROW, COLUMN);
        ship.placeComponent(blue, ROW, COLUMN + 1);

        // Goods go in through the ship, not straight into the storage: the ship keeps its own
        // tally and that is what the "most valuable" rule is checked against.
        ship.exchangeGood(List.of(new Good(GoodType.YELLOW), new Good(GoodType.YELLOW),
                new Good(GoodType.YELLOW), new Good(GoodType.YELLOW)), List.of(), 10);
        ship.exchangeGood(List.of(new Good(GoodType.BLUE), new Good(GoodType.BLUE)), List.of(), 12);

        PlayerData player = new PlayerData("p", "123e4567-e89b-12d3-a456-426614174002", PlayerColor.BLUE, ship);

        // Four goods have to go and the ship holds four yellow ones, so two yellow plus two blue
        // is not the most valuable selection. The first two entries are right and the last two
        // are not: the loop used to read its bound from a queue its body shortens, stop after
        // two, and wave the rest through.
        assertThrows(IllegalStateException.class,
                () -> Handler.loseGoods(player, List.of(10, 10, 12, 12), 4));
    }
}
