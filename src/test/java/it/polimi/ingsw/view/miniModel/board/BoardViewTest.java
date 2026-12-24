package it.polimi.ingsw.view.miniModel.board;

import com.fasterxml.jackson.core.JsonProcessingException;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The route shows where a ship is about to end up. That is worth showing only if it is where the
 * server then puts it.
 */
class BoardViewTest {
    private static final int SHIPS = 4;

    private static LevelView view(Level level) {
        return level == Level.LEARNING ? LevelView.LEARNING : LevelView.SECOND;
    }

    private static PlayerData[] lineUp(Board board, BoardView view) {
        board.clearInGamePlayers();
        PlayerData[] ships = new PlayerData[SHIPS];
        for (int i = 0; i < SHIPS; i++) {
            ships[i] = new PlayerData("p" + i, new UUID(0, i + 1).toString(), null, null);
            board.setPlayer(ships[i], i);
            view.movePlayer(MarkerView.fromValue(i), ships[i].getModuleStep(board.getStepsForALap()));
        }
        return ships;
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void theStartingPlacesAreTheServersOnes(Level level) throws JsonProcessingException {
        Board board = new Board(level);
        BoardView view = new BoardView(view(level), SHIPS);
        PlayerData[] ships = lineUp(board, view);
        for (int i = 0; i < SHIPS; i++) {
            assertEquals(ships[i].getStep(), view.startingStep(i + 1));
            assertEquals(i + 1, view.startingPlace(ships[i].getStep()));
        }
        assertEquals(0, view.startingPlace(5));
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void aShipLandsWhereTheForecastSaid(Level level) throws JsonProcessingException {
        Random random = new Random(7);
        Board board = new Board(level);
        int lap = board.getStepsForALap();
        int laps = 0;
        for (int flight = 0; flight < 200; flight++) {
            BoardView view = new BoardView(view(level), SHIPS);
            PlayerData[] ships = lineUp(board, view);
            for (int move = 0; move < 200; move++) {
                int who = random.nextInt(SHIPS);
                int steps = random.nextInt(9) - 2;
                int before = ships[who].getStep();
                int forecast = view.landing(MarkerView.fromValue(who), steps);

                board.addSteps(ships[who], steps);
                assertEquals(ships[who].getStep() - before, forecast, "flight " + flight + ", move " + move);

                if (ships[who].getStep() < 0 || spread(ships) > lap) {
                    // Behind the start, or lapped and out of the flight: neither goes on.
                    break;
                }
                view.movePlayer(MarkerView.fromValue(who), ships[who].getModuleStep(lap));
                assertEquals(ships[who].getStep(), view.getTravelled(MarkerView.fromValue(who)));
                laps = Math.max(laps, ships[who].getStep() / lap);
            }
        }
        assertTrue(laps > 1, "no ship went round: the test proves nothing about laps");
    }

    private static int spread(PlayerData[] ships) {
        return Arrays.stream(ships).mapToInt(PlayerData::getStep).max().orElseThrow()
                - Arrays.stream(ships).mapToInt(PlayerData::getStep).min().orElseThrow();
    }

    @Test
    void aShipThatIsNotOnTheBoardGoesNowhere() {
        BoardView view = new BoardView(LevelView.SECOND, SHIPS);
        assertEquals(0, view.landing(MarkerView.RED, 5));
        view.movePlayer(MarkerView.RED, 6);
        assertEquals(5, view.landing(MarkerView.RED, 5));
        view.removePlayer(MarkerView.RED);
        assertEquals(0, view.landing(MarkerView.RED, 5));
    }
}
