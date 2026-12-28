package it.polimi.ingsw.model.state;

import it.polimi.ingsw.utils.GameException;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.controller.EventCallback;
import it.polimi.ingsw.controller.StateTransitionHandler;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingGiveUp;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingPenalty;
import it.polimi.ingsw.event.game.serverToClient.player.CurrentPlayer;
import it.polimi.ingsw.event.game.serverToClient.spaceship.CanProtect;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.model.cards.MeteorSwarm;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.spaceship.Component;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import it.polimi.ingsw.model.state.exception.SynchronousStateException;
import it.polimi.ingsw.model.state.utils.MutablePair;
import org.javatuples.Pair;

import java.util.*;

/**
 * State class that handles the MeteorSwarm card event in the game.
 * This state manages the meteor attack sequence including dice rolling,
 * protection decisions, and penalty application for all players.
 * @author Vittorio Sironi
 */
public class MeteorSwarmState extends State {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /** The MeteorSwarm card that triggered this state */
    private final MeteorSwarm card;

    /** Maps each player to their current internal state in the meteor sequence */
    private final Map<PlayerData, MeteorSwarmInternalState> internalStates;

    /** Maps each player to their protection result (component and battery cost) */
    private final Map<PlayerData, MutablePair<Component, Integer>> protectionResult;

    /** Maps each player to their list of fragment groups that can be destroyed */
    private final Map<PlayerData, List<List<Pair<Integer, Integer>>>> fragments;

    /** The dice values rolled for the meteor attack */
    private final MutablePair<Integer, Integer> dice;

    /** List of players who have given up due to having no human crew */
    private final ArrayList<PlayerData> playersGivenUp;

    /** Flag indicating whether the dice have been rolled for the current meteor */
    private boolean diceRolled = false;

    /** Index of the current meteor being processed from the card's meteor list */
    private int meteorsIndex;

    /**
     * Internal state of the MeteorSwarmState.
     */
    enum MeteorSwarmInternalState {
        ROLL_DICE,
        PENALTY,
        GIVE_UP
    }

    /**
     * Constructor
     * @param board The board associated with the game
     * @param card card type
     */
    public MeteorSwarmState(Board board, EventCallback callback, MeteorSwarm card, StateTransitionHandler transitionHandler) {
        super(board, callback, transitionHandler);
        this.card = card;
        this.protectionResult = new HashMap<>();
        this.meteorsIndex = 0;
        this.dice = new MutablePair<>(-1, -1);
        this.playersGivenUp = new ArrayList<>();

        this.fragments = new HashMap<>();
        for (PlayerData p : players) {
            this.fragments.put(p, new ArrayList<>());
        }

        this.internalStates = new HashMap<>();
        for (PlayerData p : players) {
            this.internalStates.put(p, MeteorSwarmInternalState.PENALTY);
        }
        this.internalStates.put(players.getFirst(), MeteorSwarmInternalState.ROLL_DICE);
    }

    /**
     * Throws a SynchronousStateException as this is a synchronous state where the concept of a "current player" doesn't apply in the traditional sense.
     * All players participate simultaneously in the meteor swarm event.
     *
     * @return Never returns a value, always throws an exception
     * @throws SynchronousStateException Always thrown to indicate this operation
     *         is not supported in synchronous states
     */
    @Override
    public PlayerData getCurrentPlayer() throws SynchronousStateException {
        throw new SynchronousStateException("Cannot invoke getCurrentPlayer in a synchronous state MeteorSwarmState");
    }

    /**
     * Implementation of {@link State#setFragmentChoice(PlayerData, int)} to set the fragment choice.
     */
    @Override
    public void setFragmentChoice(PlayerData player, int fragmentChoice) throws IllegalStateException {
        if (fragments.isEmpty()) {
            throw new GameException(GameError.NO_FRAGMENTS);
        }
        for (int i = 0; i < fragments.get(player).size(); i++) {
            if (i != fragmentChoice) {
                List<Event> events = Handler.destroyFragment(player, fragments.get(player).get(i));
                for (Event e : events) {
                    eventCallback.trigger(e);
                }
            }
        }
        fragments.get(player).clear();
    }

    /**
     * Implementation of the {@link State#setProtect(PlayerData, List)} to set whether the player wants to protect or not.
     */
    @Override
    public void setProtect(PlayerData player, List<Integer> batteryID) throws IllegalStateException, IllegalArgumentException {
        if (!diceRolled || protectionResult.get(player) == null) {
            throw new GameException(GameError.DICE_NOT_ROLLED);
        }
        if (playersStatus.get(player.getColor()) != PlayerStatus.WAITING && playersStatus.get(player.getColor()) != PlayerStatus.PLAYING) {
            throw new GameException(GameError.ALREADY_PLAYED);
        }
        if (batteryID.size() != 1) {
            throw new GameException(GameError.BATTERY_SINGLE_VALUE);
        }
        if (batteryID.getFirst() != -1 && protectionResult.get(player).getSecond() == -1) {
            throw new GameException(GameError.CANNOT_SHIELD);
        }

        MutablePair<Component, Integer> result = protectionResult.get(player);
        if (batteryID.getFirst() == -1 && result.getSecond() == 0) {
            // Against a large meteor what was named is the cannon that could have shot it, which can be in the
            // row next to it: what is lost by not shooting is what the meteor reaches.
            Component reached = player.getSpaceShip().getFirstHit(dice.getFirst() + dice.getSecond() - 1, card.getMeteors().get(meteorsIndex).getDirection());
            result = new MutablePair<>(reached, 0);
        }
        List<Event> events = Handler.protectFromHit(player, result, batteryID.getFirst());
        protectionResult.put(player, Handler.answered());
        if (events != null) {
            for (Event event : events ) {
                eventCallback.trigger(event);
            }
        }
        Event event = Handler.checkForFragments(player, fragments.get(player));
        eventCallback.trigger(event);
    }

    /**
     * Implementation of the {@link State#rollDice(PlayerData)} to roll the dice and set the value in the fight handler.
     */
    @Override
    public void rollDice(PlayerData player) throws IllegalStateException {
        if (diceRolled) {
            throw new GameException(GameError.DICE_ALREADY_ROLLED);
        }
        if (players.indexOf(player) != 0) {
            throw new GameException(GameError.ONLY_LEADER_ROLLS);
        }
        Event event = Handler.rollDice(player, dice);
        eventCallback.trigger(event);
        diceRolled = true;
    }

    /** Everybody plays at once here, so whoever has been told to give up is who can. */
    @Override
    public PlayerData givingUp(UUID uuid) {
        return players.stream()
                .filter(player -> player.getUUID().equals(uuid) && internalStates.get(player) == MeteorSwarmInternalState.GIVE_UP)
                .findFirst().orElseThrow(() -> new GameException(GameError.WRONG_STATE));
    }

    /**
     * Entry point of the MeteorSwarmState that initializes the state by setting the first player
     * as the current player and triggering the CurrentPlayer event to notify clients.
     * This method is called when the state is first entered.
     */
    @Override
    public void entry() {
        CurrentPlayer currentPlayerEvent = new CurrentPlayer(this.players.getFirst().getUsername());
        eventCallback.trigger(currentPlayerEvent);
    }

    /**
     * Execute: Check if player can protect, destroy components if necessary, choose which components to keep if necessary
     * @param player PlayerData of the player to play
     * @throws IndexOutOfBoundsException hitIndex out of bounds, toKeepComponents is out of bounds
     * @throws IllegalStateException Dice not set
     */
    @Override
    public void execute(PlayerData player) throws IndexOutOfBoundsException, IllegalStateException {
        // Whoever is giving up is not waiting for any more dice.
        if (!diceRolled && internalStates.get(player) != MeteorSwarmInternalState.GIVE_UP) {
            throw new GameException(GameError.DICE_NOT_ROLLED);
        }

        SpaceShip spaceShip = player.getSpaceShip();
        switch (internalStates.get(player)) {
            case ROLL_DICE:
                int diceValue = dice.getFirst() + dice.getSecond() - 1;

                for (PlayerData p : players) {
                    protectionResult.put(p, new MutablePair<>(p.getSpaceShip().canProtect(diceValue, card.getMeteors().get(meteorsIndex))));
                    Component component = protectionResult.get(p).getFirst();
                    CanProtect canProtectEvent = new CanProtect(p.getUsername(), new Pair<>(component != null ? component.getID() : null, protectionResult.get(p).getSecond()));
                    eventCallback.trigger(canProtectEvent, p.getUUID());
                }
                internalStates.put(player, MeteorSwarmInternalState.PENALTY);
                break;
            case PENALTY:
                // Thrown, but nobody has been told yet where it lands: it is still to come.
                if (protectionResult.get(player) == null) {
                    throw new GameException(GameError.DICE_NOT_ROLLED);
                }
                if (!hasPlayed(player) && Handler.unanswered(protectionResult.get(player))) {
                    setProtect(player, List.of(-1));
                }
                if (fragments.get(player).size() > 1) {
                    break;
                }
                fragments.get(player).clear();
                if (spaceShip.getHumanCrewNumber() == 0 && !playersGivenUp.contains(player)) {
                    this.playersGivenUp.add(player);
                }

                super.execute(player);

                boolean allPlayersPlayed = true;
                try {
                    allPlayersPlayed();
                } catch (IllegalStateException e) {
                    allPlayersPlayed = false;
                }

                if (allPlayersPlayed) {
                    meteorsIndex++;
                    protectionResult.clear();
                    diceRolled = false;
                    if (meteorsIndex >= card.getMeteors().size()) {
                        if (!playersGivenUp.isEmpty()) {
                            for (PlayerData p : playersGivenUp) {
                                internalStates.put(p, MeteorSwarmInternalState.GIVE_UP);

                                ForcingGiveUp forcingGiveUpEvent = new ForcingGiveUp(p.getUsername(), "forced.noHumans");
                                eventCallback.trigger(forcingGiveUpEvent, p.getUUID());

                                playersStatus.replace(p.getColor(), PlayerStatus.WAITING);
                            }
                        }
                    } else {
                        internalStates.put(players.getFirst(), MeteorSwarmInternalState.ROLL_DICE);
                        for (PlayerData p : players) {
                            playersStatus.replace(p.getColor(), PlayerStatus.WAITING);
                        }

                        ForcingPenalty forcingPenalty = new ForcingPenalty(players.getFirst().getUsername(), PenaltyType.HIT_PENALTY.getValue());
                        eventCallback.trigger(forcingPenalty);
                    }
                }
                break;
            case GIVE_UP:
                super.execute(player);
                break;
        }

        super.nextState(GameState.CARDS);
    }

    /**
     * Cleanup method called when exiting the MeteorSwarmState.
     * Performs any necessary cleanup operations before transitioning to another state.
     */
    @Override
    public void exit() {
        super.exit();
    }
}