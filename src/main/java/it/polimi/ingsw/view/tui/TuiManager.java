package it.polimi.ingsw.view.tui;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.game.serverToClient.deck.*;
import it.polimi.ingsw.event.game.serverToClient.dice.DiceRolled;
import it.polimi.ingsw.event.game.serverToClient.energyUsed.*;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingPenalty;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingPlaceMarker;
import it.polimi.ingsw.event.game.serverToClient.goods.*;
import it.polimi.ingsw.event.game.serverToClient.pickedTile.PickedTileFromSpaceship;
import it.polimi.ingsw.event.game.serverToClient.placedTile.*;
import it.polimi.ingsw.event.game.serverToClient.planets.PlanetSelected;
import it.polimi.ingsw.event.game.serverToClient.player.*;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingGiveUp;
import it.polimi.ingsw.event.game.serverToClient.rotatedTile.RotatedTile;
import it.polimi.ingsw.event.game.serverToClient.spaceship.*;
import it.polimi.ingsw.event.game.serverToClient.timer.TimerFlipped;
import it.polimi.ingsw.event.lobby.serverToClient.*;
import it.polimi.ingsw.view.miniModel.GamePhases;
import it.polimi.ingsw.view.tui.input.ScreenChanged;
import it.polimi.ingsw.view.tui.screens.ChoosePosition;
import it.polimi.ingsw.view.tui.screens.buildingScreens.MainBuilding;
import it.polimi.ingsw.view.tui.screens.crewScreens.MainCrew;
import it.polimi.ingsw.view.tui.screens.gameScreens.*;
import it.polimi.ingsw.view.tui.screens.gameScreens.cannonsActions.ManagerCannonsCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.enemyActions.*;
import it.polimi.ingsw.view.tui.screens.gameScreens.engineActions.ManagerEnginesCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.goodsActions.MenuGoodsCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.goodsActions.exchangeGoods.ManagerExchangeGoodsCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.goodsActions.swapGoods.ManagerSwapGoodCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.hitsActions.*;
import it.polimi.ingsw.view.tui.screens.gameScreens.looseScreens.*;
import it.polimi.ingsw.view.tui.screens.gameScreens.openSpaceAcitons.OpenSpaceCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.planetsActions.PlanetsCards;
import it.polimi.ingsw.view.tui.screens.lobbyScreens.Starting;
import it.polimi.ingsw.view.tui.screens.rewardScreens.MainReward;
import it.polimi.ingsw.view.tui.screens.validation.MainValidation;
import it.polimi.ingsw.view.tui.screens.validation.ValidationFragments;
import it.polimi.ingsw.view.tui.screens.validation.WaitingValidation;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.*;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.*;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Manages the Text User Interface (TUI) for the game.
 * Handles screen transitions, user input, and updates based on server events.
 * Implements the Manager interface to receive and process game events.
 */
public class TuiManager implements Manager {
    private final Object stateLock = new Object();
    private TuiScreenView currentScreen;
    private final Parser parser;
    private TuiScreenView cardScreen;
    private volatile boolean running;
    private String rollDice;
    private final MiniModel mm = MiniModel.getInstance();

    /**
     * Screens put up only to show the screen on show again with fresher data — a new list of
     * lobbies — and, for each, the screen it refreshes. Kept until the reading thread has decided
     * where to go next.
     */
    private final Map<TuiScreenView, TuiScreenView> refreshOf = new IdentityHashMap<>();

    /**
     * Constructs a TuiManager with the specified parser.
     * @param parser the input parser for user commands
     */
    public TuiManager(Parser parser) {
        this(parser, new LogIn());
    }

    /**
     * Starting from a screen other than the login.
     *
     * @param parser the input parser for user commands
     * @param first the screen to start from
     */
    TuiManager(Parser parser, TuiScreenView first) {
        this.parser = parser;
        currentScreen = first;
        this.running = true;
    }

    /**
     * Starts the TUI, launching threads for input reading and screen rendering.
     */
    public void startTui(){
        //Reading inputs thread
        Thread parserThread = new Thread(() -> {
            while (running) {
                step();
            }
        }, "tui-read");

        // Anything that asks for a redraw wakes the thread that draws, which holds the model
        // still while it reads it.
        Frame.onRedraw(() -> {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        });

        // Drawing and waiting happen under the same lock, so a change that arrives while the
        // frame is being drawn is not lost between the two.
        Thread viewThread = new Thread(() -> {
            synchronized (stateLock) {
                while (running) {
                    Frame.draw(currentScreen);
                    if (currentScreen.getType().equals(TuiScreens.Ending)) {
                        running = false;
                        Frame.closeWith(currentScreen);
                        System.exit(currentScreen instanceof ConnectionLost ? 1 : 0);
                    }
                    try {
                        stateLock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }, "tui-draw");

        parserThread.start();
        viewThread.start();
    }

    /**
     * One question and its answer: the screen on show reads a command, and the screen that
     * follows from it takes its place — unless something else took it first.
     * <p>
     * Answering often means waiting for the server, and while this thread waits an event can put
     * up a screen of its own: a penalty to pay, the countdown, the next phase. The answer used to
     * be written over it regardless, and the player never saw what the server had asked for.
     */
    void step() {
        TuiScreenView asked;
        synchronized (stateLock) {
            asked = currentScreen;
        }
        try {
            asked.readCommand(parser);
            TuiScreenView next = asked.setNewScreen();
            synchronized (stateLock) {
                // A fresher copy of the screen being answered is still that screen: the answer
                // takes it wherever the player chose. Anything else the server put up stays.
                if (refreshOf.getOrDefault(currentScreen, currentScreen) == asked) {
                    currentScreen = next;
                }
            }
        } catch (ScreenChanged _) {
            // Replaced from outside while it was being asked: the next step asks the new one.
        }
        synchronized (stateLock) {
            refreshOf.clear();
            stateLock.notifyAll();
        }
    }

    /**
     * Puts up a fresher copy of the screen on show: the same screen with newer data, not a
     * change of screen. An answer on its way to another screen still goes there. Holds the lock.
     */
    private void refresh(TuiScreenView fresh) {
        refreshOf.put(fresh, refreshOf.getOrDefault(currentScreen, currentScreen));
        currentScreen = fresh;
        parser.changeScreen();
    }

    /** The screen on show. */
    TuiScreenView currentScreen() {
        synchronized (stateLock) {
            return currentScreen;
        }
    }

    /**
     * Notifies that the nickname has been set.
     * @param data the nickname set event data
     */
    @Override
    public void notifyNicknameSet(NicknameSet data) {

    }

    /**
     * Notifies that the connection to the server has been lost.
     */
    @Override
    public void notifyConnectionLost() {
        synchronized (stateLock) {
            currentScreen = new ConnectionLost();
            parser.changeScreen();
        }
    }

    /**
     * Notifies that the list of lobbies has been updated.
     */
    @Override
    public void notifyLobbies() {
        synchronized (stateLock) {
            if (currentScreen.getType().equals(TuiScreens.Menu)) {
                refresh(new Menu());
            }
        }
    }

    /**
     * Notifies that a new lobby has been created.
     * @param data the lobby created event data
     */
    @Override
    public void notifyCreatedLobby(LobbyCreated data) {
        // Someone else's new lobby is news for whoever is looking at the list, and nobody else:
        // it used to take a player waiting in a lobby of their own back to the list.
        if (!data.nickname().equals(mm.getNickname())) {
            synchronized (stateLock) {
                if (currentScreen.getType().equals(TuiScreens.Menu)) {
                    Menu fresh = new Menu();
                    fresh.setMessage(I18n.get("lobby.created", data.nickname()));
                    refresh(fresh);
                }
            }
        }
    }

    /**
     * Notifies that a player has joined a lobby.
     * @param data the lobby joined event data
     */
    @Override
    public void notifyLobbyJoined(LobbyJoined data) {
        if (currentScreen.getType() == TuiScreens.Menu) {
            synchronized (stateLock) {
                refresh(new Menu());
            }
        }
        else if (currentScreen.getType() == TuiScreens.Lobby) {
            synchronized (stateLock) {
                currentScreen.setMessage(I18n.get("lobby.joined", data.nickname()));
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a player has left a lobby.
     * @param data the lobby left event data
     */
    @Override
    public void notifyLobbyLeft(LobbyLeft data) {
        if (!data.nickname().equals(mm.getNickname()) && mm.getCurrentLobby() == null) {
            if (currentScreen.getType() == TuiScreens.Menu) {
                synchronized (stateLock) {
                    refresh(new Menu());
                }
            }

        }
        else {
            if (currentScreen.getType() == TuiScreens.Lobby) {
                synchronized (stateLock) {
                    currentScreen.setMessage(I18n.get("lobby.left", data.nickname()));
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that a lobby has been removed.
     * @param data the lobby removed event data
     */
    @Override
    public void notifyLobbyRemoved(LobbyRemoved data) {
        if (mm.getCurrentLobby() == null) {
            synchronized (stateLock) {
                if (currentScreen.getType() == TuiScreens.Menu) {
                    refresh(new Menu());
                } else {
                    currentScreen = new Menu();
                    parser.changeScreen();
                }
            }
        }
    }

    /**
     * Notifies that a player is ready in the lobby.
     */
    @Override
    public void notifyReadyPlayer() {
        if (currentScreen.getType().equals(TuiScreens.Lobby)) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Refreshes the starting countdown on the screen.
     */
    @Override
    public void notifyCountDown() {
        if (currentScreen.getType() == TuiScreens.Lobby ) {
            synchronized (stateLock) {
                TuiScreenView starting = new Starting();
                currentScreen.setNextScreen(starting);
                currentScreen = starting;
                parser.changeScreen();
            }
        }
        else if (currentScreen.getType() == TuiScreens.StartingLobby) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a player has picked a left deck.
     * @param data the picked left deck event data
     */
    @Override
    public void notifyPickedLeftDeck(PickedLeftDeck data) {
        if ((currentScreen.getType().equals(TuiScreens.Building) || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType().equals(TuiScreens.WatchingBuilding))  && !mm.getClientPlayer().getUsername().equals(data.nickname())) {
            synchronized (stateLock) {
                if (data.usage() == 0) {
                    currentScreen.setMessage(I18n.get("game.deckPicked", data.nickname(), data.deckIndex() + 1));
                }
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that the dice have been rolled.
     * @param data the dice rolled event data
     */
    @Override
    public void notifyDiceRolled(DiceRolled data) {
        synchronized (stateLock) {
            rollDice = I18n.get("game.diceRolled", data.nickname(), data.diceValue1(), data.diceValue2(), data.diceValue1() + data.diceValue2());
            currentScreen.setMessage(rollDice);
        }
    }

    /**
     * Notifies that batteries have been lost.
     * @param data the batteries loss event data
     */
    @Override
    public void notifyBatteriesLoss(BatteriesLoss data) {
        if (!data.batteriesIDs().isEmpty()) {
            if (mm.getNickname().equals(data.nickname())) {
                synchronized (stateLock) {
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that a player is forced to give up.
     * @param data the forcing give up event data
     */
    @Override
    public void notifyForcingGiveUp(ForcingGiveUp data) {
        synchronized (stateLock) {
            if (mm.getNickname().equals(data.nickname())) {
                TuiScreenView forceGiveUp = new ForceGiveUp();
                currentScreen.setNextScreen(forceGiveUp);
                currentScreen = forceGiveUp;
                currentScreen.setMessage(I18n.get(data.message()));
            }
            else {
                TuiScreenView notTurn = new NotClientTurnCards();
                currentScreen.setNextScreen(notTurn);
                currentScreen = notTurn;
                currentScreen.setMessage(I18n.get("tui.forcedGiveUp", data.nickname()));
            }
            parser.changeScreen();
        }
    }

    /**
     * Notifies that a penalty is being forced on a player.
     * @param data the forcing penalty event data
     */
    @Override
    public void notifyForcingPenalty(ForcingPenalty data) {
        if (mm.getNickname().equals(data.nickname())) {
            synchronized (stateLock) {
                switch (data.penaltyType()) {
                    case 0:
                        TuiScreenView crew = new LooseCrewCards();
                        currentScreen.setNextScreen(crew);
                        currentScreen = crew;
                        currentScreen.setMessage(I18n.get("penalty.owed", I18n.get("penalty.crew"), data.owed()));
                        break;
                    case 1:
                        TuiScreenView goods = new LooseGoodsCards();
                        currentScreen.setNextScreen(goods);
                        currentScreen = goods;
                        currentScreen.setMessage(I18n.get("penalty.owed", I18n.get("penalty.goods"), data.owed()));
                        break;
                    case 2:
                        TuiScreenView batteries = new LooseBatteryCards();
                        currentScreen.setNextScreen(batteries);
                        currentScreen = batteries;
                        currentScreen.setMessage(I18n.get("penalty.owed", I18n.get("penalty.batteries"), data.owed()));
                        break;
                    case 3:
                        TuiScreenView rollDice = new RollDiceCards();
                        currentScreen.setNextScreen(rollDice);
                        currentScreen = rollDice;
                        currentScreen.setMessage(I18n.get("penalty.hit"));
                        break;

                }
                parser.changeScreen();
            }
        } else {
            synchronized (stateLock) {
                TuiScreenView notTurn = new NotClientTurnCards();
                currentScreen.setNextScreen(notTurn);
                currentScreen = notTurn;
                currentScreen.setMessage(I18n.get("penalty.waiting", data.nickname()));
                parser.changeScreen();
            }
        }
    }

    /**
     * Notifies that a player must place a marker.
     * @param data the forcing place marker event data
     */
    @Override
    public void notifyForcingPlaceMarker(ForcingPlaceMarker data) {
        if (mm.getNickname().equals(data.nickname())) {
            synchronized (stateLock) {
                TuiScreenView placeMarker = new ChoosePosition(false);
                currentScreen.setNextScreen(placeMarker);
                currentScreen = placeMarker;
                currentScreen.setMessage(I18n.get("game.placeMarker"));
                parser.changeScreen();
            }
        }
    }

    /**
     * Notifies that goods have been exchanged.
     * @param data the update goods exchange event data
     */
    @Override
    public void notifyUpdateGoodsExchange(UpdateGoodsExchange data) {
        if (!data.exchangeData().isEmpty()) {
            synchronized (stateLock) {
                currentScreen.setMessage(I18n.get("game.goodsChanged", data.nickname()));
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been picked from the board.
     */
    @Override
    public void notifyPickedTileFromBoard() {
        if ((currentScreen.getType().equals(TuiScreens.Building) || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType().equals(TuiScreens.WatchingBuilding))) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been picked from a spaceship.
     * @param data the picked tile from spaceship event data
     */
    @Override
    public void notifyPickedTileFromSpaceShip(PickedTileFromSpaceship data) {
        if (data.nickname().equals(mm.getNickname())) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
        else {
            if (currentScreen.getType().equals(TuiScreens.OtherPlayer) && ((OtherPlayer) currentScreen).getPlayerToView().getUsername().equals(data.nickname())) {
                synchronized (stateLock) {
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that a hidden tile has been picked.
     * @param nickname the nickname of the player who picked the tile
     */
    @Override
    public void notifyPickedHiddenTile(String nickname) {
        if (mm.getNickname().equals(nickname)) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been placed on the board.
     * @param data the placed tile to board event data
     */
    @Override
    public void notifyPlacedTileToBoard(PlacedTileToBoard data) {
        if ((currentScreen.getType().equals(TuiScreens.Building) || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType().equals(TuiScreens.WatchingBuilding))) {
            // A tile back on the pile may start a new row of it. The frame lays the pile out
            // again on every draw, so a redraw is all it takes; the screen and the command being
            // chosen stay as they are.
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been placed in the reserve.
     * @param data the placed tile to reserve event data
     */
    @Override
    public void notifyPlacedTileToReserve(PlacedTileToReserve data) {
        if ((currentScreen.getType().equals(TuiScreens.Building) || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType().equals(TuiScreens.OtherPlayer))) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been placed on a spaceship.
     * @param data the placed tile to spaceship event data
     */
    @Override
    public void notifyPlacedTileToSpaceship(PlacedTileToSpaceship data) {
        if (data.nickname().equals(mm.getNickname())) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
        else {
            if (currentScreen.getType().equals(TuiScreens.OtherPlayer) && ((OtherPlayer) currentScreen).getPlayerToView().getUsername().equals(data.nickname())) {
                synchronized (stateLock) {
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that a planet has been selected.
     * @param data the planet selected event data
     */
    @Override
    public void notifyPlanetSelected(PlanetSelected data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("game.planetSelected", data.nickname(), data.planetNumber() + 1));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies the result of an enemy defeat event.
     * @param data the enemy defeat event data
     */
    @Override
    public void notifyEnemyDefeat(EnemyDefeat data) {
        synchronized (stateLock) {
            if (data.enemyDefeat() == null) { // Draw
                if (mm.getNickname().equals(data.nickname())) {
                    currentScreen.setNextScreen(new NotClientTurnCards());
                }
                currentScreen.setMessage(I18n.get("combat.tie"));
            } else if (data.enemyDefeat()) { // Player win
                if (mm.getNickname().equals(data.nickname())) {
                    currentScreen.setNextScreen(new EnemyRewardsCards());
                }
                currentScreen.setMessage(I18n.get("combat.defeated", data.nickname()));
            } else { // Player loose
                if (mm.getNickname().equals(data.nickname())) {
                    TuiScreenView nextScreen;

                    CardViewType cardViewType = mm.getShuffledDeckView().getDeck().peek().getCardViewType();
                    if (Objects.requireNonNull(cardViewType) == CardViewType.SLAVERS) {
                        nextScreen = new LooseCrewCards();
                    } else if (cardViewType == CardViewType.SMUGGLERS) {
                        nextScreen = new LooseGoodsCards();
                    } else if (cardViewType == CardViewType.PIRATES) {
                        nextScreen = new NotClientTurnCards();
                        nextScreen.setMessage(I18n.get("combat.lostPirates"));
                    } else {
                        nextScreen = new NotClientTurnCards();
                    }

                    currentScreen.setNextScreen(nextScreen);
                }
                else {
                    currentScreen.setMessage(I18n.get("combat.lostOther", data.nickname()));
                }
            }
            parser.changeScreen();
        }
    }

    /**
     * Notifies the minimum player event.
     * @param data the min player event data
     */
    @Override
    public void notifyMinPlayer(MinPlayer data) {

    }

    /**
     * Notifies that a marker has been moved.
     * @param data the move marker event data
     */
    @Override
    public void notifyMoveMarker(MoveMarker data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("game.moved", data.nickname()));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies that a marker has been removed.
     * @param data the remove marker event data
     */
    @Override
    public void notifyRemoveMarker(RemoveMarker data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("tui.markerRemovedBoard", data.nickname()));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies that a player has given up.
     * @param data the player gave up event data
     */
    @Override
    public void notifyPlayerGaveUp(PlayerGaveUp data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("game.gaveUp", data.nickname()));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies that a card has been played.
     * @param data the card played event data
     */
    @Override
    public void notifyCardPlayed(CardPlayed data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("game.cardAccepted", data.nickname()));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies the combat zone phase.
     * @param data the combat zone phase event data
     */
    @Override
    public void notifyCombatZonePhase(CombatZonePhase data) {
        cardScreen = new CombatZoneCards();
    }

    /**
     * Notifies the current player.
     * @param data the current player event data
     */
    @Override
    public void notifyCurrentPlayer(CurrentPlayer data) {
        synchronized (stateLock) {
            // Check if the current player is not the client
            if (!mm.getNickname().equals(data.nickname())) {
                TuiScreenView notTurn = new NotClientTurnCards();
                currentScreen.setNextScreen(notTurn);
                currentScreen = notTurn;
            } else {
                currentScreen.setNextScreen(cardScreen);
                currentScreen = cardScreen;
            }
            parser.changeScreen();
        }
    }

    /**
     * Notifies the score event.
     * @param data the score event data
     */
    @Override
    public void notifyScore(Score data) {
        synchronized (stateLock) {
            TuiScreenView reward = new MainReward();
            currentScreen.setNextScreen(reward);
            currentScreen = reward;
            parser.changeScreen();
        }
    }

    /**
     * Notifies that coins have been updated.
     * @param data the update coins event data
     */
    @Override
    public void notifyUpdateCoins(UpdateCoins data) {
        if (currentScreen.getType().equals(TuiScreens.OtherPlayer)) {
            synchronized (stateLock) {
                currentScreen.setMessage(I18n.get("game.coinsUpdated", data.nickname()));
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that a tile has been rotated.
     * @param data the rotated tile event data
     */
    @Override
    public void notifyRotatedTile(RotatedTile data) {
        if (mm.getNickname().equals(data.nickname())) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies the best looking ships event.
     * @param data the best looking ships event data
     */
    @Override
    public void notifyBestLookingShips(BestLookingShips data) {
        synchronized (stateLock) {
            StringBuilder message = new StringBuilder();
            if (data.nicknames().size() == 1) {
                message.append(I18n.get("ship.bestSingle", data.nicknames().getFirst()));
            }
            else if (data.nicknames().isEmpty()) {
                message.append(I18n.get("ship.bestNone"));
            }
            else {
                message.append(I18n.get("ship.bestMany")).append("\n");
                for (int i = 0; i < data.nicknames().size(); i++) {
                    message.append(data.nicknames().get(i));
                    if (i != data.nicknames().size() - 1) message.append(", ");
                }
            }
            currentScreen.setMessage(message.toString());
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies that the player can protect from a hit.
     * @param data the can protect event data
     */
    @Override
    public void notifyCanProtect(CanProtect data) {
        if (data.nickname().equals(mm.getNickname())) {
            synchronized (stateLock) {
                CardsGame nextScreen = null;
                switch (data.canProtect().getValue1()) {
                    case -1 -> {
                        nextScreen = new CantProtectCards();
                        currentScreen.setNextScreen(nextScreen);
                        currentScreen.setMessage(rollDice + " -> " + I18n.get("protect.cannot"));
                    }
                    case 0 -> {
                        nextScreen = new UseShieldCards();
                        currentScreen.setNextScreen(new UseShieldCards());
                        currentScreen.setMessage(rollDice + " -> " + I18n.get("protect.can"));
                    }
                    case 1 -> {
                        nextScreen = new ProtectionNotRequired();
                        currentScreen.setNextScreen(new ProtectionNotRequired());
                        currentScreen.setMessage(rollDice + " -> " + I18n.get("protect.notNeeded"));
                    }
                }
                currentScreen = nextScreen;
                parser.changeScreen();
            }
        }
        else {
            synchronized (stateLock) {
                TuiScreenView notTurn = new NotClientTurnCards();
                currentScreen.setNextScreen(notTurn);
                currentScreen = notTurn;
                currentScreen.setMessage(I18n.get("game.deciding", data.nickname()));
                parser.changeScreen();
            }
        }
    }

    /**
     * Notifies that a component has been destroyed.
     * @param data the component destroyed event data
     */
    @Override
    public void notifyComponentDestroyed(ComponentDestroyed data) {
        if (!data.destroyedComponents().isEmpty()) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that fragments have been updated.
     * @param data the fragments event data
     */
    @Override
    public void notifyFragments(Fragments data) {
        synchronized (stateLock) {
            if (data.nickname().equals(mm.getNickname())) {
                if (data.fragments().size() > 1) {
                    if (mm.getGamePhase() == GamePhases.VALIDATION) {
                        currentScreen.setNextScreen(new ValidationFragments());
                        stateLock.notifyAll();
                    } else if (mm.getGamePhase() == GamePhases.CARDS) {
                        CardsGame nextScreen = new ChooseFragmentsCards();
                        currentScreen.setNextScreen(nextScreen);
                        parser.changeScreen();
                    }
                }
            }
        }
    }

    /**
     * Notifies that invalid components have been found.
     * @param data the invalid components event data
     */
    @Override
    public void notifyInvalidComponents(InvalidComponents data) {
        if (currentScreen.getType().equals(TuiScreens.Validation)) {
            synchronized (stateLock) {
                if (data.nickname().equals(mm.getNickname())) {
                    if (data.invalidComponents().isEmpty()) {
                        currentScreen.setNextScreen(new WaitingValidation());
                    }
                    else {
                        currentScreen.setNextScreen(new MainValidation());
                    }
                }
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that the cannon strength has been set.
     * @param data the set cannon strength event data
     */
    @Override
    public void notifySetCannonStrength(SetCannonStrength data) {
        if (mm.getNickname().equals(data.nickname())) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
        else {
            if (currentScreen.getType() == TuiScreens.OtherPlayer && ((OtherPlayer) currentScreen).getPlayerToView().getUsername().equals(data.nickname())) {
                synchronized (stateLock) {
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that the engine strength has been set.
     * @param data the set engine strength event data
     */
    @Override
    public void notifySetEngineStrength(SetEngineStrength data) {
        if (mm.getNickname().equals(data.nickname())) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
        else {
            if (currentScreen.getType() == TuiScreens.OtherPlayer && ((OtherPlayer) currentScreen).getPlayerToView().getUsername().equals(data.nickname())) {
                synchronized (stateLock) {
                    stateLock.notifyAll();
                }
            }
        }
    }

    /**
     * Notifies that crew members have been updated.
     * @param data the update crew members event data
     */
    @Override
    public void notifyUpdateCrewMembers(UpdateCrewMembers data) {
        synchronized (stateLock) {
            currentScreen.setMessage(I18n.get("game.crewChanged", data.nickname()));
            stateLock.notifyAll();
        }
    }

    /**
     * Notifies that the last timer has been flipped.
     */
    @Override
    public void notifyLastTimerFlipped() {
        if (currentScreen.getType() == TuiScreens.Building || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType() == TuiScreens.OtherPlayer || currentScreen.getType() == TuiScreens.Deck) {
            synchronized (stateLock) {
                currentScreen = new ChoosePosition(true);
                parser.changeScreen();
            }
        }
    }

    /**
     * Notifies that the timer has been flipped.
     * @param data the timer flipped event data
     * @param firstSecond true if it is the first or second flip
     */
    @Override
    public void notifyTimer(TimerFlipped data, boolean firstSecond) {
        if (firstSecond) {
            synchronized (stateLock) {
                if (data.nickname() != null) {
                    currentScreen.setMessage(I18n.get("game.timerFlipped", data.nickname()));
                    stateLock.notifyAll();
                }
                else {
                    currentScreen = new MainBuilding();
                    parser.changeScreen();
                }
            }

        }
        if ((currentScreen.getType().equals(TuiScreens.Building) || currentScreen.getType().equals(TuiScreens.MainBuilding) || currentScreen.getType().equals(TuiScreens.WatchingBuilding))) {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }
    }

    /**
     * Notifies that the timer has finished.
     * @param data the timer flipped event data
     */
    @Override
    public void notifyTimerFinished(TimerFlipped data) {
        if (data.numberOfFlips() == data.maxNumberOfFlips() - 1) {
            synchronized (stateLock) {
                if (currentScreen.getType() == TuiScreens.MainBuilding) {
                    currentScreen = new MainBuilding();
                }
                if (currentScreen.getType() == TuiScreens.OtherPlayer) {
                    currentScreen.setNextScreen(new MainBuilding());
                }
                parser.changeScreen();
            }
        }
    }

    /**
     * Notifies that the game state has changed and updates the screen accordingly.
     */
    @Override
    public void notifyStateChange() {
        synchronized (stateLock) {
            switch (mm.getGamePhase()) {
                case LOBBY -> {
                    currentScreen = new Lobby();
                }
                case BUILDING -> {
                    currentScreen = new MainBuilding();
                }
                case VALIDATION -> {
                    TuiScreenView validation = new MainValidation();
                    currentScreen.setNextScreen(validation);
                    currentScreen = validation;
                }
                case CREW -> {
                    TuiScreenView crew = new MainCrew();
                    currentScreen.setNextScreen(crew);
                    currentScreen = crew;
                }
                case CARDS -> {
                    CardView card = mm.getShuffledDeckView().getDeck().peek();
                    cardScreen = switch (card.getCardViewType()) {
                        case ABANDONEDSTATION -> new AbandonedStationCards();
                        case ABANDONEDSHIP -> new AbandonedShipCards();
                        case SMUGGLERS, PIRATES, SLAVERS -> new EnemyCards();
                        case PLANETS -> new PlanetsCards();
                        case COMBATZONE -> new CombatZoneCards();
                        case OPENSPACE -> new OpenSpaceCards();
                        case STARDUST -> new StarDustCards();
                        case EPIDEMIC -> new EpidemicCards();
                        case METEORSSWARM -> new MeteorsSwarmCards();
                    };
                }
                case REWARD ->{

                }
                case FINISHED -> {
                    String why = I18n.get(currentScreen.getType() == TuiScreens.Reward ? "game.over" : "game.interrupted");
                    TuiScreenView menu = new Menu();
                    currentScreen.setNextScreen(menu);
                    currentScreen = menu;
                    currentScreen.setMessage(why);

                    MenuGoodsCards.destroyStatics();
                    ManagerExchangeGoodsCards.destroyStatics();
                    ManagerSwapGoodCards.destroyStatics();
                    ManagerCannonsCards.destroyStatics();
                    ManagerEnginesCards.destroyStatics();
                    LooseCrewCards.destroyStatics();
                    LooseGoodsCards.destroyStatics();
                    LooseBatteryCards.destroyStatics();
                    Validation.destroyStatics();
                }
            }

            if (mm.getGamePhase() != GamePhases.CARDS && mm.getGamePhase() != GamePhases.REWARD) {
                parser.changeScreen();
            }
        }
    }
}
