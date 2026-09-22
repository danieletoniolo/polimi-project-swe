package it.polimi.ingsw.model.state;

import it.polimi.ingsw.model.player.PlayerColor;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.spaceship.Battery;
import it.polimi.ingsw.model.spaceship.ConnectorType;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
