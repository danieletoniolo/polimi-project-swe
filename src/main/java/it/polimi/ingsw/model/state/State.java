package it.polimi.ingsw.model.state;

import it.polimi.ingsw.event.game.serverToClient.player.RemoveMarker;
import it.polimi.ingsw.model.state.exception.SynchronousStateException;
import java.util.UUID;
import it.polimi.ingsw.utils.GameException;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.controller.StateTransitionHandler;
import it.polimi.ingsw.event.game.serverToClient.player.CurrentPlayer;
import it.polimi.ingsw.event.game.serverToClient.player.PlayerGaveUp;
import it.polimi.ingsw.event.game.serverToClient.StateChanged;
import it.polimi.ingsw.model.cards.*;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.good.Good;
import it.polimi.ingsw.model.player.PlayerColor;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.controller.EventCallback;
import org.javatuples.Pair;
import org.javatuples.Triplet;

import java.io.Serializable;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * Abstract base class representing a state in the game's state machine.
 * Each state manages player interactions, board state, and transitions to other states.
 * Implements Serializable to support game state persistence.
 * @author Daniele Toniolo
 */
public abstract class State implements Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /** Event callback handler for triggering game events */
    protected final EventCallback eventCallback;
    /** Handler for managing state transitions */
    protected final StateTransitionHandler transitionHandler;
    /** List of players participating in the current game */
    protected ArrayList<PlayerData> players;
    /** Map tracking the current status of each player in this state */
    protected Map<PlayerColor, PlayerStatus> playersStatus;
    /** The game board associated with this state */
    protected Board board;
    /** Flag indicating whether the state has been played/executed */
    protected Boolean played;

    /**
     * Enum to represent the status of the player in the state.
     */
     public enum PlayerStatus {
        WAITING,
        PLAYING,
        PLAYED,
        SKIPPED
    }

    /**
     * Constructor for State
     *
     * @param board Board associated with the game
     * @throws NullPointerException if board is null
     */
    public State(Board board, EventCallback eventCallback, StateTransitionHandler transitionHandler) throws NullPointerException {
        if (board == null) {
            throw new NullPointerException("board is null");
        }
        this.board = board;
        this.eventCallback = eventCallback;
        this.transitionHandler = transitionHandler;
        this.players = new ArrayList<>(board.getInGamePlayers());
        this.playersStatus = new HashMap<>();
        for (PlayerData player : players) {
            this.playersStatus.put(player.getColor(), PlayerStatus.WAITING);
        }
        this.played = false;
    }

    /**
     * Check if all players have played in the state.
     * If so, then change state to the next one.
     *
     * @param nextGameState represents the next game state
     */
    protected void nextState(GameState nextGameState) {
        try {
            exit();
        } catch (IllegalStateException e) {
            return;
        }

        if (board.getInGamePlayers().isEmpty() && nextGameState != GameState.FINISHED) {
            nextGameState = GameState.REWARD;
        }

        if (nextGameState != GameState.CARDS) {
            eventCallback.trigger(new StateChanged(nextGameState.getValue()));
        }

        switch (nextGameState) {
            case LOBBY ->      transitionHandler.changeState(new LobbyState(board, eventCallback, transitionHandler));
            case BUILDING ->   transitionHandler.changeState(new BuildingState(board, eventCallback, transitionHandler));
            case VALIDATION -> transitionHandler.changeState(new ValidationState(board, eventCallback, transitionHandler));
            case CREW ->       transitionHandler.changeState(new CrewState(board, eventCallback, transitionHandler));
            case CARDS -> {
                try {
                    Card card = board.drawCard();
                    eventCallback.trigger(new StateChanged(nextGameState.getValue()));
                    switch (card.getCardType()) {
                        case PLANETS ->          transitionHandler.changeState(new PlanetsState(board, eventCallback, (Planets) card, transitionHandler));
                        case ABANDONEDSHIP ->    transitionHandler.changeState(new AbandonedShipState(board, eventCallback, (AbandonedShip) card, transitionHandler));
                        case ABANDONEDSTATION -> transitionHandler.changeState(new AbandonedStationState(board, eventCallback, (AbandonedStation) card, transitionHandler));
                        case SMUGGLERS ->        transitionHandler.changeState(new SmugglersState(board, eventCallback, (Smugglers) card, transitionHandler));
                        case SLAVERS ->          transitionHandler.changeState(new SlaversState(board, eventCallback, (Slavers) card, transitionHandler));
                        case PIRATES ->          transitionHandler.changeState(new PiratesState(board, eventCallback, (Pirates) card, transitionHandler));
                        case OPENSPACE ->        transitionHandler.changeState(new OpenSpaceState(board, eventCallback, transitionHandler));
                        case METEORSWARM ->      transitionHandler.changeState(new MeteorSwarmState(board, eventCallback, (MeteorSwarm) card, transitionHandler));
                        case COMBATZONE ->       transitionHandler.changeState(new CombatZoneState(board, eventCallback, (CombatZone) card, transitionHandler));
                        case STARDUST ->         transitionHandler.changeState(new StardustState(board, eventCallback, transitionHandler));
                        case EPIDEMIC ->         transitionHandler.changeState(new EpidemicState(board, eventCallback, transitionHandler));
                        default -> throw new GameException(GameError.INVALID_TYPE, card.getCardType());
                    }
                } catch (IllegalStateException e) {
                    eventCallback.trigger(new StateChanged(GameState.REWARD.getValue()));
                    transitionHandler.changeState(new RewardState(board, eventCallback, transitionHandler));
                }
            }
            case REWARD ->   transitionHandler.changeState(new RewardState(board, eventCallback, transitionHandler));
            case FINISHED -> eventCallback.triggerEndGame();
            default -> throw new GameException(GameError.INVALID_VALUE, nextGameState);
        }
    }

    /**
     * Check if all players have played in the state.
     *
     * @throws IllegalStateException if not all players have played
     */
    protected void allPlayersPlayed() throws IllegalStateException {
        for (PlayerData player : players) {
            if (playersStatus.get(player.getColor()) == PlayerStatus.PLAYING || playersStatus.get(player.getColor()) == PlayerStatus.WAITING) {
                throw new GameException(GameError.NOT_ALL_PLAYED);
            }
        }
    }

    /**
     * Get the player who has not played yet (current player to play)
     *
     * @return PlayerData of the current player that is playing
     * @throws IllegalStateException if all players have played
     */
    public PlayerData getCurrentPlayer() throws IllegalStateException {
        for (PlayerData player : players) {
            if (playersStatus.get(player.getColor()) == PlayerStatus.WAITING || playersStatus.get(player.getColor()) == PlayerStatus.PLAYING) {
                return player;
            }
        }
        throw new GameException(GameError.ALL_PLAYED);
    }

    /**
     * Make the player playing in the state
     *
     * @param player PlayerData of the player which is playing
     * @throws NullPointerException player == null
     */
    public void play(PlayerData player) throws NullPointerException {
        if (player == null) {
            throw new NullPointerException("player is null");
        }
        // Said again after having finished, it opened a turn that nobody was waiting for any more,
        // and everybody else waited for it to close.
        if (hasPlayed(player)) {
            throw new GameException(GameError.ALREADY_PLAYED);
        }
        playersStatus.replace(player.getColor(), PlayerStatus.PLAYING);
    }

    /**
     * @param player who to look at
     * @return whether they have already done their part in this state
     */
    protected boolean hasPlayed(PlayerData player) {
        PlayerStatus status = playersStatus.get(player.getColor());
        return status == PlayerStatus.PLAYED || status == PlayerStatus.SKIPPED;
    }

    /**
     * Mark a player as having given up the game.
     * Sets the player's gaveUp flag to true and triggers a PlayerGaveUp event.
     *
     * @param player PlayerData of the player who is giving up
     * @throws NullPointerException if player is null
     */
    public void giveUp(PlayerData player) throws NullPointerException {
        player.setGaveUp(true);

        PlayerGaveUp playerGaveUpEvent = new PlayerGaveUp(player.getUsername());
        eventCallback.trigger(playerGaveUpEvent);
    }

    /**
     * Who is giving up, if they may: the player whose turn it is. Where everybody plays at once
     * there is no such player, and nobody may, unless the state says otherwise.
     *
     * @param uuid who is asking
     * @return the player who is giving up
     * @throws GameException if they may not
     */
    public PlayerData givingUp(UUID uuid) {
        PlayerData playing;
        try {
            playing = getCurrentPlayer();
        } catch (SynchronousStateException e) {
            throw new GameException(GameError.WRONG_STATE);
        }
        if (!playing.getUUID().equals(uuid)) {
            throw new GameException(GameError.NOT_CURRENT_PLAYER);
        }
        return playing;
    }

    /**
     * Execute at the beginning of the state
     */
    public void entry() {
        CurrentPlayer currentPlayerEvent = new CurrentPlayer(this.getCurrentPlayer().getUsername());
        eventCallback.trigger(currentPlayerEvent);
    }

    /**
     * Make the player play in the state
     *
     * @param player PlayerData of the player to play
     * @throws NullPointerException player == null
     */
    public void execute(PlayerData player) throws NullPointerException {
        if (player == null) {
            throw new NullPointerException("player is null");
        }

        PlayerStatus playerStatus = playersStatus.get(player.getColor());
        if (playerStatus == PlayerStatus.PLAYING) {
            playersStatus.replace(player.getColor(), PlayerStatus.PLAYED);
        } else {
            playersStatus.replace(player.getColor(), PlayerStatus.SKIPPED);
        }
    }

    /**
     * Check if all players have played
     *
     * @throws IllegalStateException if not all players have played
     */
    public void exit() throws IllegalStateException {
        if (!played) {
            allPlayersPlayed();
        }
        List<PlayerData> flying = new ArrayList<>(board.getInGamePlayers());
        board.refreshInGamePlayers();
        flying.removeAll(board.getInGamePlayers());
        for (PlayerData out : flying) {
            if (out == null) {
                continue;
            }
            // Whoever gave up has said so; whoever was lapped finds out now, with everybody else.
            if (!out.hasGivenUp()) {
                eventCallback.trigger(new PlayerGaveUp(out.getUsername()));
            }
            eventCallback.trigger(new RemoveMarker(out.getUsername()));
        }
    }

    /* LobbyState methods */
    /**
     * Manage the joining and leaving of the player from the lobyy
     *
     * @param player PlayerData of the player who is joining or leaving the lobby.
     * @param type   Type of the operation: 0 = join, 1 = leave.
     */
    public void manageLobby(PlayerData player, int type) {
        throw new GameException(GameError.WRONG_STATE);
    }

    /* GameState methods */

    /**
     * Starts the game.
     *
     * @throws IllegalStateException if the state does not allow starting the game.
     */
    public void startGame(LocalTime startTime, int timerDuration) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Picks a tile from the board, reserve or spaceship.
     *
     * @param player    PlayerData of the player who is picking the tile.
     * @param fromWhere Where the tile is being picked from: 0 = board, 1 = reserve, 2 = spaceship.
     * @param tileID    ID of the tile being picked.
     * @throws IllegalStateException if the state does not allow picking a tile.
     */
    public void pickTile(PlayerData player, int fromWhere, int tileID) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Places a tile on the board, reserve or spaceship.
     *
     * @param player  PlayerData of the player who is placing the tile.
     * @param toWhere Where the tile is being placed: 0 = board, 1 = reserve, 2 = spaceship.
     * @param row     Row of the tile being placed (Just for the Spaceship).
     * @param col     Column of the tile being placed (Just for the Spaceship).
     * @throws IllegalStateException if the state does not allow placing a tile.
     * @see BuildingState#placeTile(PlayerData, int, int, int)
     */
    public void placeTile(PlayerData player, int toWhere, int row, int col) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Get or leave a deck from the board.
     *
     * @param player    PlayerData of the player who is getting or leaving the deck.
     * @param usage     The usage of the deck: 0 = get, 1 = leave.
     * @param deckIndex Index of the deck being used.
     * @throws IllegalStateException if the state does not allow getting or leaving a deck.
     * @see BuildingState#useDeck(PlayerData, int, int)
     */
    public void useDeck(PlayerData player, int usage, int deckIndex) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Rotates a tile in the player's hand.
     *
     * @param player PlayerData of the player who is rotating the tile.
     * @throws IllegalStateException if the state does not allow rotating a tile.
     * @see BuildingState#rotateTile(PlayerData)
     */
    public void rotateTile(PlayerData player) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Flips the timer of the building phase.
     *
     * @param player PlayerData of the player who is flipping the timer.
     * @throws IllegalStateException if the state does not allow flipping the timer.
     * @see BuildingState#flipTimer(PlayerData)
     */
    public void flipTimer(PlayerData player) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Places a marker on the board.
     *
     * @param player   PlayerData of the player who is placing the marker.
     * @param position Position of the marker on the board.
     * @throws IllegalStateException if the state does not allow placing a marker.
     * @see BuildingState#placeMarker(PlayerData, int)
     */
    public void placeMarker(PlayerData player, int position) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Adds or removes a crew member from the player's ship.
     *
     * @param player   PlayerData of the player who is managing the crew member.
     * @param mode     Mode of the operation: 0 = add, 1 = remove, 2 = humans in every empty cabin.
     * @param crewType Type of crew member to manage: 0 = crew, 1 = brown alien, 2 = purple alien.
     * @param cabinID  ID of the cabin where the crew member will be managed; not looked at when mode is 2.
     * @throws IllegalStateException if the state does not allow managing a crew member.
     */
    public void manageCrewMember(PlayerData player, int mode, int crewType, int cabinID) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Use engines or cannons to add strength to the current ship stats.
     *
     * @param player          PlayerData of the player who is using the cannons or engines.
     * @param type            Type of the extra strength to use: 0 = engine, 1 = cannon.
     * @param IDs             List of Integers representing the ID of the engines or cannons from which we take the energy to use.
     * @param batteriesID     List of Integers representing the batteryID from which we take the energy to use the cannon or engine
     *                        (we use one energy from each batteryID in the list).
     * @throws IllegalStateException if the state does not allow using extra power.
     */
    public void useExtraStrength(PlayerData player, int type, List<Integer> IDs, List<Integer> batteriesID) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Set the goods, batteries or crew members to discard to serve the penalty.
     *
     * @param player      PlayerData of the player who is discarding the goods.
     * @param type        Type of the penalty: 0 = goods, 1 = batteries, 2 = crew members.
     * @param penaltyLoss List of Integers representing the ID of storage, batteries or cabins from
     *                    which we take the penalty to serve.
     *                    We pick one from each ID in the list, in case of goods we pick the most valuable ones.
     * @throws IllegalStateException if there is no penalty to serve in this state.
     */
    public void setPenaltyLoss(PlayerData player, int type, List<Integer> penaltyLoss) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Select a planet to land on.
     *
     * @param player       PlayerData of the player who is selecting the planet.
     * @param planetNumber Number of the planet to select.
     * @throws IllegalStateException if the state does not allow selecting a planet.
     */
    public void selectPlanet(PlayerData player, int planetNumber) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Select which fragment of the ship to preserve
     *
     * @param fragmentChoice         Choice of the fragment to preserve: 0 = left, 1 = right, 2 = center.
     * @throws IllegalStateException if the state does not allow setting the fragment choice.
     */
    public void setFragmentChoice(PlayerData player, int fragmentChoice) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Set component to destroy in the ship.
     *
     * @param player              PlayerData of the player who is destroying the component.
     * @param componentsToDestroy List of pairs representing the coordinates of the components to destroy.
     * @throws IllegalStateException    if the state does not allow destroying components.
     * @throws IllegalArgumentException if the coordinates are invalid.
     */
    public void setComponentToDestroy(PlayerData player, List<Pair<Integer, Integer>> componentsToDestroy) throws IllegalStateException, IllegalArgumentException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Roll the two dice.
     *
     * @throws IllegalStateException if the state does not allow rolling the dice.
     */
    public void rollDice(PlayerData player) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Set the protect mode for the player.
     *
     * @param player    PlayerData of the player who is setting the protect mode.
     * @param batteryID ID of the battery to use for the protect mode.
     * @throws IllegalStateException    if the state does not allow setting the protect mode.
     * @throws IllegalArgumentException if the batteryID is invalid.
     */
    public void setProtect(PlayerData player, List<Integer> batteryID) throws IllegalStateException, IllegalArgumentException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Set the goods to exchange (the goods to leave and the goods to get).
     * @param player PlayerData of the player who is exchanging the goods.
     * @param exchangeData contains a List of triplets, each triplet contains (in this order):
     * the goods that the player wants to get, the good that the player wants to leave, the storage ID.
     * @throws IllegalStateException if the state does not allow setting the goods to exchange.
     * @throws IllegalArgumentException if the exchangeData is invalid.
     */
    public void setGoodsToExchange(PlayerData player, List<Triplet<List<Good>, List<Good>, Integer>> exchangeData) throws IllegalStateException, IllegalArgumentException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Swap goods between two storage.
     * @param player PlayerData of the player who is swapping the goods.
     * @param storageID1 ID of the first storage.
     * @param storageID2 ID of the second storage.
     * @param goods1to2 List of goods to exchange from storage 1 to storage 2.
     * @param goods2to1 List of goods to exchange from storage 2 to storage 1.
     * @throws IllegalStateException if the state does not allow swapping goods.
     * @throws IllegalArgumentException if the storageID is invalid or if the goods are not in the storage.
     */
    public void swapGoods(PlayerData player, int storageID1, int storageID2, List<Good> goods1to2, List<Good> goods2to1) throws IllegalStateException {
        throw new GameException(GameError.WRONG_STATE);
    }

    /**
     * Create a default ship for the player.
     * @param player                 PlayerData of the player who is creating the ship.
     * @param shipIndex              Index of the ship to create.
     * @throws IllegalStateException if the state does not allow creating a ship.
     */
    public void cheatCode(PlayerData player, int shipIndex) throws IllegalStateException, IllegalArgumentException {
        throw new GameException(GameError.WRONG_STATE);
    }
}