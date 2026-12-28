package it.polimi.ingsw.view.miniModel.lobby;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModelObservable;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a view of a lobby in the mini model.
 * Implements MiniModelObservable to support observer pattern.
 */
public class LobbyView implements MiniModelObservable {
    /** How the server ends the name of a game, after whoever opened it. */
    private static final String OWNED = "'s lobby";

    /** Map of player names to their ready status. */
    private final Map<String, Boolean> players;
    /** Name of the lobby. */
    private final String lobbyName;
    /** Maximum number of players allowed in the lobby. */
    private final int maxPlayer;
    /** The level associated with this lobby. */
    private final LevelView level;
    /** Current number of players in the lobby. */
    private int numberOfPlayers;
    /** List of observers registered to this lobby view. */
    private final List<MiniModelObserver> observers;

    /**
     * Constructs a LobbyView with the specified parameters.
     *
     * @param lobbyName        the name of the lobby
     * @param numberOfPlayers  the current number of players
     * @param maxPlayer        the maximum number of players
     * @param level            the level associated with the lobby
     */
    public LobbyView(String lobbyName, int numberOfPlayers, int maxPlayer, LevelView level) {
        // In the order they came in, for everybody.
        players = new LinkedHashMap<>();
        this.lobbyName = lobbyName;
        this.maxPlayer = maxPlayer;
        this.numberOfPlayers = numberOfPlayers;
        this.level = level;
        this.observers = new ArrayList<>();
    }

    /**
     * Registers an observer to this lobby view.
     *
     * @param observer the observer to register
     */
    @Override
    public void registerObserver(MiniModelObserver observer) {
        synchronized (observers) {
            observers.add(observer);
        }
    }

    /**
     * Unregisters an observer from this lobby view.
     *
     * @param observer the observer to unregister
     */
    @Override
    public void unregisterObserver(MiniModelObserver observer) {
        synchronized (observers) {
            observers.remove(observer);
        }
    }

    /**
     * Notifies all registered observers of a change.
     */
    @Override
    public void notifyObservers() {
        synchronized (observers) {
            for (MiniModelObserver observer : observers) {
                observer.react();
            }
        }
    }

    /**
     * Returns the level associated with this lobby.
     *
     * @return the LevelView object representing the level
     */
    public LevelView getLevel() {
        return level;
    }

    /**
     * Adds a player to the lobby and notifies observers.
     *
     * @param playerName the name of the player to add
     */
    public void addPlayer(String playerName) {
        players.put(playerName, false);
        numberOfPlayers++;
        notifyObservers();
    }

    /**
     * Removes a player from the lobby and notifies observers.
     *
     * @param playerName the name of the player to remove
     */
    public void removePlayer(String playerName) {
        players.remove(playerName);
        numberOfPlayers--;
        notifyObservers();
    }

    /**
     * Returns the current number of players in the lobby.
     *
     * @return the number of players
     */
    public int getNumberOfPlayers() {
        return numberOfPlayers;
    }

    /**
     * Sets the ready status of a player.
     *
     * @param playerName the name of the player
     * @param status     true if the player is ready, false otherwise
     */
    public void setPlayerStatus(String playerName, boolean status) {
        players.put(playerName, status);
    }

    /**
     * Returns a map of player names to their ready status.
     *
     * @return a map of player names and their ready status
     */
    public Map<String, Boolean> getPlayers() {
        return players;
    }

    /**
     * Returns the name of the lobby.
     *
     * @return the lobby name
     */
    public String getLobbyName() {
        return lobbyName;
    }

    /**
     * What to call the game on the screen. The server names it after who opened it, once and for
     * everybody, and so in one language: the name is what it is known by, not what is read.
     */
    public String title() {
        return lobbyName.endsWith(OWNED) ? I18n.get("lobby.of", lobbyName.substring(0, lobbyName.length() - OWNED.length())) : lobbyName;
    }

    /**
     * Returns the maximum number of players allowed in the lobby.
     *
     * @return the maximum number of players
     */
    public int getMaxPlayer() {
        return maxPlayer;
    }

}

