package it.polimi.ingsw.model.state;

import it.polimi.ingsw.controller.StateTransitionHandler;
import it.polimi.ingsw.event.game.serverToClient.player.CurrentPlayer;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.spaceship.Cabin;
import it.polimi.ingsw.model.spaceship.Component;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import it.polimi.ingsw.controller.EventCallback;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingGiveUp;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.utils.GameException;
import it.polimi.ingsw.model.state.exception.SynchronousStateException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * State class that handles epidemic events in the game.
 * During an epidemic, crew members are eliminated from adjacent cabins.
 * This is a synchronous state where all players participate simultaneously.
 * @author Vittorio Sironi
 */
public class EpidemicState extends State {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /** Who the epidemic has left without a single human aboard */
    private final List<PlayerData> playersGivenUp = new ArrayList<>();

    /**
     * Constructor for EpidemicState
     * @param board The board associated with the game
     */
    public EpidemicState(Board board, EventCallback callback, StateTransitionHandler transitionHandler) {
        super(board, callback, transitionHandler);
    }

    /**
     * This method is not supported in EpidemicState as it is a synchronous state
     * where all players participate simultaneously, so there is no concept of a "current player".
     *
     * @return Never returns as it always throws an exception
     * @throws SynchronousStateException Always thrown to indicate this operation is not supported
     */
    @Override
    public PlayerData getCurrentPlayer() throws SynchronousStateException {
        throw new SynchronousStateException("Cannot invoke getCurrentPlayer in a synchronous state EpidemicState");
    }

    /**
     * Function for eliminating the crew in two adjacent cabins
     */
    @Override
    public void entry() {
        for (PlayerData player : super.players) {
            CurrentPlayer currentPlayer = new CurrentPlayer(player.getUsername());
            eventCallback.trigger(currentPlayer, player.getUUID());
        }
    }

    /**
     * Makes the crew of a player ill, once: whoever is left without humans has to give up first,
     * and only then is done with the card.
     *
     * @param player The player data for whom the epidemic event is being executed
     */
    @Override
    public void execute(PlayerData player) {
        if (hasPlayed(player)) {
            throw new GameException(GameError.ALREADY_PLAYED);
        }

        if (!playersGivenUp.contains(player)) {
            SpaceShip ship = player.getSpaceShip();
            boolean hadHumans = ship.getHumanCrewNumber() > 0;
            Handler.Snapshot before = Handler.Snapshot.of(ship);

            // Who is ill is settled before anybody leaves: a cabin emptied first used to spare the
            // ones around it.
            for (Cabin cabin : infected(ship)) {
                ship.removeCrewMember(cabin.getID(), 1);
            }
            for (Event event : before.changes(player)) {
                eventCallback.trigger(event);
            }

            if (hadHumans && ship.getHumanCrewNumber() == 0) {
                playersGivenUp.add(player);
                eventCallback.trigger(new ForcingGiveUp(player.getUsername(), "forced.noHumans"), player.getUUID());
                return;
            }
        }

        super.execute(player);
        super.nextState(GameState.CARDS);
    }

    /**
     * The cabins with somebody in them that are joined to another with somebody in it.
     *
     * @param ship the ship to look in
     * @return the cabins that lose one
     */
    private static List<Cabin> infected(SpaceShip ship) {
        List<Cabin> infected = new ArrayList<>();
        for (Cabin cabin : ship.getCabins()) {
            List<Component> around = ship.getSurroundingComponents(cabin.getRow(), cabin.getColumn());
            for (int face = 0; face < around.size(); face++) {
                if (cabin.getCrewNumber() > 0 && around.get(face) instanceof Cabin next
                        && next.getCrewNumber() > 0 && cabin.joinedTo(next, face)) {
                    infected.add(cabin);
                    break;
                }
            }
        }
        return infected;
    }

    /** Everybody plays at once here, so whoever has been told to give up is who can. */
    @Override
    public PlayerData givingUp(UUID uuid) {
        return playersGivenUp.stream()
                .filter(player -> player.getUUID().equals(uuid) && !hasPlayed(player))
                .findFirst().orElseThrow(() -> new GameException(GameError.WRONG_STATE));
    }

    /**
     * Performs cleanup operations when exiting the epidemic state.
     * Calls the parent class's exit method to handle standard state cleanup.
     */
    @Override
    public void exit() {
        super.exit();
    }
}
