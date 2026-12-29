package it.polimi.ingsw.view.gui;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.view.gui.controllers.misc.ConnectionLostDialog;
import it.polimi.ingsw.event.game.serverToClient.deck.PickedLeftDeck;
import it.polimi.ingsw.event.game.serverToClient.dice.DiceRolled;
import it.polimi.ingsw.event.game.serverToClient.energyUsed.BatteriesLoss;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingGiveUp;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingPenalty;
import it.polimi.ingsw.event.game.serverToClient.forcingInternalState.ForcingPlaceMarker;
import it.polimi.ingsw.event.game.serverToClient.goods.UpdateGoodsExchange;
import it.polimi.ingsw.event.game.serverToClient.pickedTile.PickedTileFromSpaceship;
import it.polimi.ingsw.event.game.serverToClient.placedTile.PlacedTileToBoard;
import it.polimi.ingsw.event.game.serverToClient.placedTile.PlacedTileToReserve;
import it.polimi.ingsw.event.game.serverToClient.placedTile.PlacedTileToSpaceship;
import it.polimi.ingsw.event.game.serverToClient.planets.PlanetSelected;
import it.polimi.ingsw.event.game.serverToClient.player.*;
import it.polimi.ingsw.event.game.serverToClient.rotatedTile.RotatedTile;
import it.polimi.ingsw.event.game.serverToClient.spaceship.*;
import it.polimi.ingsw.event.game.serverToClient.timer.TimerFlipped;
import it.polimi.ingsw.event.lobby.serverToClient.*;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.gui.screens.FlightHits;
import it.polimi.ingsw.view.gui.screens.FlightPrompt;
import it.polimi.ingsw.view.miniModel.GamePhases;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CardViewType;
import it.polimi.ingsw.view.miniModel.cards.SlaversView;
import it.polimi.ingsw.view.miniModel.cards.SmugglersView;
import it.polimi.ingsw.utils.I18n;
import javafx.application.Platform;
import javafx.scene.layout.StackPane;
import java.util.Objects;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.effects.Particles;

/**
 * What the window does when the server says something: which screen to open, what to tell the
 * player, which buttons the flight screen offers next.
 * <p>
 * These were the bulk of {@link GuiManager}, sixty reactions mixed in with the code that opens
 * the window and moves between its screens. They are the window's half of what
 * {@link it.polimi.ingsw.view.tui.TuiManager} is for the terminal; the window itself is only
 * asked to open a screen, or to tell the one on show to look again.
 *
 * @author Daniele Toniolo
 */
public class GuiEvents implements Manager {
    private final GuiManager window;
    private final MiniModel mm = MiniModel.getInstance();
    private boolean countDownStarted = false;
    private String rollDice;

    /**
     * @param window the window the reactions show up in
     */
    GuiEvents(GuiManager window) {
        this.window = window;
    }

    /**
     * Notifies that the nickname has been set and transitions to the menu scene.
     *
     * @param data the NicknameSet event data
     */
    @Override
    public void notifyNicknameSet(NicknameSet data) {
        if (ClientBoot.isAtHome()) {
            // They asked to start a game: there is nothing in the list to choose yet.
            window.newGame();
        } else if (mm.getInvitedTo() == null) {
            // Whoever was invited is on the way to their seat, and does not need the list.
            window.navigateTo(GuiScene.MENU);
        }
    }

    /** Says that the connection is gone, over whatever was on screen. */
    @Override
    public void notifyConnectionLost() {
        Platform.runLater(() -> {
            if (window.root() instanceof StackPane pane) {
                ConnectionLostDialog.show(pane);
            } else {
                Platform.exit();
                System.exit(1);
            }
        });
    }

    /**
     * Notifies that the list of lobbies has been updated and triggers a GUI update.
     */
    @Override
    public void notifyLobbies() {
        Platform.runLater(() -> {
            window.react();
        });
    }

    /**
     * Notifies that a new lobby has been created.
     * Updates the GUI to the lobby scene if the current user created the lobby,
     * otherwise shows an informational message and updates the lobby list.
     *
     * @param data the LobbyCreated event data
     */
    @Override
    public void notifyCreatedLobby(LobbyCreated data) {
        if (mm.getNickname().equals(data.nickname())) {
            window.navigateTo(GuiScene.LOBBY);
        }
        else {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.created", data.nickname())));
            // controller.setMessage("Lobby " + data.lobbyName() + " created by " + data.nickname());
            window.react();
        }
    }

    /**
     * Notifies that a player has joined a lobby.
     * If the current user is the one who joined, transitions to the lobby scene.
     * Otherwise, shows an informational message and updates the lobby view.
     *
     * @param data the LobbyJoined event data
     */
    @Override
    public void notifyLobbyJoined(LobbyJoined data) {
        if (mm.getNickname().equals(data.nickname())) {
            window.navigateTo(GuiScene.LOBBY);
        }
        else {
            Sounds.play(Sound.HATCH);
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.joined", data.nickname())));
            window.react();
        }
    }

    /**
     * Notifies that a player has left the lobby.
     * If the current user is the one who left, transitions to the menu scene.
     * Otherwise, shows an informational message and updates the lobby view.
     *
     * @param data the LobbyLeft event data
     */
    @Override
    public void notifyLobbyLeft(LobbyLeft data) {
        if (mm.getNickname().equals(data.nickname())) {
            window.navigateTo(GuiScene.MENU);
        }
        else {
            Sounds.play(Sound.HATCH);
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.left", data.nickname())));
            window.react();
        }
    }

    /**
     * Notifies that a lobby has been removed.
     * If the current scene is the lobby, transitions to the menu scene.
     * Otherwise, triggers a GUI update.
     *
     * @param data the LobbyRemoved event data
     */
    @Override
    public void notifyLobbyRemoved(LobbyRemoved data) {
        if (window.currentScene() == GuiScene.LOBBY) {
            window.navigateTo(GuiScene.MENU);
        }
        else {
            window.react();
        }
    }

    /**
     * Notifies that a player is ready in the lobby.
     * Triggers a GUI update.
     */
    @Override
    public void notifyReadyPlayer() {
        window.react();
    }

    /**
     * Notifies that the countdown has started.
     * Ensures the countdown is only started once and triggers a GUI update.
     */
    @Override
    public void notifyCountDown() {
        if (!countDownStarted) {
            countDownStarted = true;
            window.react();
        }
    }

    /**
     * Notifies that a player has picked or left the left deck.
     * Updates the GUI and shows an informational message based on the action.
     *
     * @param data the PickedLeftDeck event data
     */
    @Override
    public void notifyPickedLeftDeck(PickedLeftDeck data) {
        window.react();
        own(data.nickname(), Sound.CARDS_TAKEN);
        if (data.usage() == 0) {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.deckPicked", data.nickname(), data.deckIndex() + 1)));
        } else if (data.usage() == 1) {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.deckLeft", data.nickname(), data.deckIndex() + 1)));
        }
    }

    /**
     * Notifies that the dice have been rolled.
     * Shows the result in an informational message and updates the GUI.
     *
     * @param data the DiceRolled event data
     */
    @Override
    public void notifyDiceRolled(DiceRolled data) {
        // Whoever threw them, what they say is about everybody.
        Sounds.play(Sound.DICE);
        rollDice = I18n.get("game.diceRolled", data.nickname(), data.diceValue1(), data.diceValue2(), data.diceValue1() + data.diceValue2());
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.diceRolled", data.nickname(), data.diceValue1(), data.diceValue2(), data.diceValue1() + data.diceValue2())));
        window.react();
    }

    /**
     * Notifies that there has been a battery loss.
     * Triggers a GUI update.
     *
     * @param data the BatteriesLoss event data
     */
    @Override
    public void notifyBatteriesLoss(BatteriesLoss data) {
        window.react();
    }

    /**
     * Notifies that a player is being forced to give up.
     * Updates the GUI and shows an appropriate informational message.
     *
     * @param data the ForcingGiveUp event data
     */
    @Override
    public void notifyForcingGiveUp(ForcingGiveUp data) {
        String message;
        if (mm.getNickname().equals(data.nickname())) {
            message = I18n.get(data.message());
            CardsGameController.actionGiveUp();
        } else {
            message = I18n.get("game.forcedGiveUp", data.nickname());
            CardsGameController.waitingActionState();
        }
        Platform.runLater(() -> MessageController.showInfoMessage(message));
        window.react();
    }

    /**
     * Notifies that a penalty must be managed by a player.
     * Shows a specific message depending on the penalty type and whether the current user is involved.
     *
     * @param data the ForcingPenalty event data containing the penalty type and the player nickname
     */
    @Override
    public void notifyForcingPenalty(ForcingPenalty data) {
        String message;
        if (mm.getNickname().equals(data.nickname())) {
            FlightPrompt prompt = FlightPrompt.penalty(data.penaltyType());
            CardsGameController.owes(data.owed());
            CardsGameController.ask(prompt);
            message = prompt.silent() ? "" : I18n.get(prompt.detail());
        } else {
            CardsGameController.waitingActionState();
            message = I18n.get("penalty.waiting", data.nickname());
        }
        window.react();
        if (message.isEmpty()) {
            return;
        }
        String finalMessage = message;
        Platform.runLater(() -> MessageController.showInfoMessage(finalMessage));
    }

    /**
     * Notifies that a player is being forced to place a marker on the board.
     * Shows a message if the current user is the one required to act.
     *
     * @param data the ForcingPlaceMarker event data
     */
    @Override
    public void notifyForcingPlaceMarker(ForcingPlaceMarker data) {
        if (mm.getNickname().equals(data.nickname())) {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.placeMarker")));
        }
    }

    /**
     * Notifies that the goods exchange has been updated.
     * If the exchange data is not empty, shows an informational message.
     * Always triggers a GUI update.
     *
     * @param data the UpdateGoodsExchange event data
     */
    @Override
    public void notifyUpdateGoodsExchange(UpdateGoodsExchange data) {
        if (!data.exchangeData().isEmpty()) {
            own(data.nickname(), Sound.CRATES);
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.goodsChanged", data.nickname())));
        }
        window.react();

    }

    /**
     * Notifies that a tile has been picked from the board.
     * Triggers a GUI update.
     */
    @Override
    public void notifyPickedTileFromBoard() {
        window.react();
        Sounds.play(Sound.TILE_PICKED);
    }

    /**
     * Notifies that a tile has been picked from the spaceship.
     * Triggers a GUI update.
     *
     * @param data the PickedTileFromSpaceship event data
     */
    @Override
    public void notifyPickedTileFromSpaceShip(PickedTileFromSpaceship data) {
        window.react();
        own(data.nickname(), Sound.TILE_PICKED);
    }

    /**
     * Notifies that a hidden tile has been picked.
     * Triggers a GUI update.
     *
     * @param nickname the nickname of the player who picked the hidden tile
     */
    @Override
    public void notifyPickedHiddenTile(String nickname) {
        window.react();
        own(nickname, Sound.TILE_PICKED);

    }

    /**
     * Notifies that a tile has been placed on the board.
     * Triggers a GUI update.
     *
     * @param data the PlacedTileToBoard event data
     */
    @Override
    public void notifyPlacedTileToBoard(PlacedTileToBoard data) {
        window.react();
        own(data.nickname(), Sound.TILE_PLACED);

    }

    /**
     * Notifies that a tile has been placed in the reserve.
     * Triggers a GUI update.
     *
     * @param data the PlacedTileToReserve event data
     */
    @Override
    public void notifyPlacedTileToReserve(PlacedTileToReserve data) {
        window.react();
        own(data.nickname(), Sound.TILE_PLACED);

    }

    /**
     * Notifies that a tile has been placed on the spaceship.
     * Triggers a GUI update.
     *
     * @param data the PlacedTileToSpaceship event data
     */
    @Override
    public void notifyPlacedTileToSpaceship(PlacedTileToSpaceship data) {
        window.react();
        own(data.nickname(), Sound.TILE_PLACED);
    }

    /**
     * Notifies that a planet has been selected by a player.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the PlanetSelected event data
     */
    @Override
    public void notifyPlanetSelected(PlanetSelected data) {
        window.react();
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.planetSelected", data.nickname(), data.planetNumber() + 1)));
    }

    /**
     * Notifies that a card has been played.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the CardPlayed event data
     */
    @Override
    public void notifyCardPlayed(CardPlayed data) {
        window.react();
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.cardAccepted", data.nickname())));
    }

    /**
     * Notifies that the combat zone phase has started.
     * Triggers a GUI update.
     *
     * @param data the CombatZonePhase event data
     */
    @Override
    public void notifyCombatZonePhase(CombatZonePhase data) {
        mm.setCombatZonePhase(data.phaseNumber());
        window.react();
    }

    /**
     * Notifies that an enemy defeat event has occurred.
     * Updates the GUI and displays an appropriate message based on the outcome.
     *
     * @param data the EnemyDefeat event data
     */
    @Override
    public void notifyEnemyDefeat(EnemyDefeat data) {
        String message;

        CardsGameController.resetActionState();
        if (data.enemyDefeat() == null) {
            if (mm.getNickname().equals(data.nickname())) {
                CardsGameController.waitingActionState();
            }
            message = I18n.get("combat.tie");
        } else if (data.enemyDefeat()) {
            if (mm.getNickname().equals(data.nickname())) {
                CardsGameController.actionAccept();
            }
            // The guns won it, and it saved the whole table, so the whole table hears them. Whoever
            // fired them has already heard them go off: what is left to hear is the hit.
            if (mm.getNickname().equals(data.nickname())) {
                // The answer is here before the shots are.
                Platform.runLater(() -> CardsGameController.whenShotsLand(this::hitCard));
            } else {
                Sounds.play(Sound.CANNON);
            }
            message = I18n.get("combat.defeated", data.nickname());
        } else {
            if (mm.getNickname().equals(data.nickname())) {
                CardView card = mm.getShuffledDeckView().getDeck().peek();
                CardViewType cardViewType = card.getCardViewType();
                if (Objects.requireNonNull(cardViewType) == CardViewType.SLAVERS) {
                    message = "";
                    CardsGameController.owes(((SlaversView) card).getCrewLoss());
                    CardsGameController.actionCabins();
                } else if (cardViewType == CardViewType.SMUGGLERS) {
                    message = "";
                    CardsGameController.owes(((SmugglersView) card).getGoodsLoss());
                    CardsGameController.actionDiscardGoods();
                } else if (cardViewType == CardViewType.PIRATES) {
                    message = I18n.get("combat.lostPirates");
                } else {
                    CardsGameController.waitingActionState();
                    message = I18n.get("combat.waitingOthers");
                }
            } else {
                CardsGameController.waitingActionState();
                message = I18n.get("combat.lostOther", data.nickname());
            }
        }

        window.react();
        if (!message.isEmpty()) {
            Platform.runLater(() -> MessageController.showInfoMessage(message));
        }
    }

    /**
     * Notifies that the minimum player has been determined.
     * Updates the GUI accordingly.
     *
     * @param data the MinPlayer event containing information about the minimum player
     */
    @Override
    public void notifyMinPlayer(MinPlayer data) {
        window.react();

    }

    /**
     * Notifies that a marker has been moved by a player.
     * Updates the GUI and shows an informational message.
     *
     * @param data the MoveMarker event containing information about the movement
     */
    @Override
    public void notifyMoveMarker(MoveMarker data) {
        window.react();
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.moved", data.nickname())));

    }

    /**
     * Notifies that a marker has been removed by a player.
     * Shows an informational message in the GUI.
     *
     * @param data the RemoveMarker event containing information about the removal
     */
    @Override
    public void notifyRemoveMarker(RemoveMarker data) {
        window.react();
        // During the flight it is what comes of having left it, and that has been said already.
        if (mm.getGamePhase() != GamePhases.CARDS) {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.markerRemoved", data.nickname())));
        }
    }

    /**
     * Notifies that a player has given up.
     * Updates the GUI and shows an informational message.
     *
     * @param data the PlayerGaveUp event containing information about the player who gave up
     */
    @Override
    public void notifyPlayerGaveUp(PlayerGaveUp data) {
        window.react();
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.gaveUp", data.nickname())));
    }

    /**
     * Notifies that the current player has been updated.
     * Updates the GUI and shows an informational message about the turn.
     *
     * @param data the CurrentPlayer event containing information about the current player
     */
    @Override
    public void notifyCurrentPlayer(CurrentPlayer data) {
        String message;

        if (!mm.getNickname().equals(data.nickname())) {
            message = I18n.get("turn.waiting", data.nickname());
            CardsGameController.waitingActionState();
        } else {
            // The turn was announced in a corner message and nowhere else.
            Sounds.play(Sound.YOUR_TURN);
            Platform.runLater(() -> Animations.highlight(Nodes.of(mm.getClientPlayer().getShip()).getValue0()));
            CardView card = mm.getShuffledDeckView().getDeck().peek();
            FlightPrompt prompt = FlightPrompt.turnStart(card.getCardViewType(), card.getLevel(), mm.getCombatZonePhase());
            CardsGameController.ask(prompt);
            message = prompt.silent() ? ""
                    : I18n.get("turn.yours") + (prompt.detail() == null ? "" : " " + I18n.get(prompt.detail()));
        }

        window.react();

        if (!message.isEmpty()) {
            String finalMessage = message;
            Platform.runLater(() -> MessageController.showInfoMessage(finalMessage));
        }
    }

    /**
     * Notifies that the score has been updated.
     * Triggers a GUI update.
     *
     * @param data the Score event data
     */
    @Override
    public void notifyScore(Score data) {
        window.react();
    }

    /**
     * Notifies that the coins have been updated for a player.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the UpdateCoins event data
     */
    @Override
    public void notifyUpdateCoins(UpdateCoins data) {
        window.react();
        own(data.nickname(), Sound.COINS);
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.coinsUpdated", data.nickname())));
    }

    /**
     * Notifies that a tile has been rotated.
     * Triggers a GUI update.
     *
     * @param data the RotatedTile event data
     */
    @Override
    public void notifyRotatedTile(RotatedTile data) {
        window.react();
        own(data.nickname(), Sound.TILE_ROTATED);
    }

    /**
     * Notifies that the best looking ships have been determined.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the BestLookingShips event data
     */
    @Override
    public void notifyBestLookingShips(BestLookingShips data) {
        window.react();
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
        Platform.runLater(() -> MessageController.showInfoMessage(message.toString()));
    }

    /**
     * Notifies that a player can protect from a hit.
     * Shows a message to the current user if they are the one who can protect, otherwise informs that another player is deciding.
     *
     * @param data the CanProtect event data containing the protection status and the player's nickname
     */
    @Override
    public void notifyCanProtect(CanProtect data) {
        if (data.nickname().equals(mm.getNickname())) {
            CardsGameController.hitNames(data.canProtect().getValue0());
        }
        window.react();
        if (data.nickname().equals(mm.getNickname())) {
            String message = rollDice;
            switch (data.canProtect().getValue1()) {
                case -1:
                    CardsGameController.actionCantProtect();
                    message += " -> " + I18n.get("protect.cannot");
                    break;
                case 0:
                    CardsGameController.actionShield();
                    message += " -> " + I18n.get("protect.can");
                    break;
                case 1:
                    CardsGameController.actionProtectionNotRequired();
                    message += " -> " + I18n.get("protect.notNeeded");
                    break;
            };
            FlightHits.comes(data.canProtect().getValue1());

            String finalMessage = message;
            Platform.runLater(() -> MessageController.showInfoMessage(finalMessage));
        } else {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.deciding", data.nickname())));
        }
    }

    /**
     * Notifies that a component has been destroyed.
     * Triggers a GUI update.
     *
     * @param data the ComponentDestroyed event data
     */
    @Override
    public void notifyComponentDestroyed(ComponentDestroyed data) {
        window.react();
        if (mm.getNickname() != null && mm.getNickname().equals(data.nickname())) {
            Platform.runLater(() -> FlightHits.destroyed(data.destroyedComponents()));
        }
    }

    /**
     * Notifies that fragments have been updated.
     * Triggers a GUI update.
     *
     * @param data the Fragments event data
     */
    @Override
    public void notifyFragments(Fragments data) {
        if (data.nickname().equals(mm.getNickname())) {
            if (data.fragments().size() > 1) {
                if (mm.getGamePhase() == GamePhases.CARDS) {
                    CardsGameController.actionFragments();
                }
            }
        }
        window.react();
    }

    /**
     * Notifies that invalid components have been detected.
     * Triggers a GUI update.
     *
     * @param data the InvalidComponents event data
     */
    @Override
    public void notifyInvalidComponents(InvalidComponents data) {
        window.react();
    }

    /**
     * Notifies that the cannon strength has been set.
     * Triggers a GUI update.
     *
     * @param data the SetCannonStrength event data
     */
    @Override
    public void notifySetCannonStrength(SetCannonStrength data) {
        window.react();

    }

    /**
     * Notifies that the engine strength has been set.
     * Triggers a GUI update.
     *
     * @param data the SetEngineStrength event data
     */
    @Override
    public void notifySetEngineStrength(SetEngineStrength data) {
        window.react();

    }

    /**
     * Notifies that the crew members have been updated.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the UpdateCrewMembers event data
     */
    @Override
    public void notifyUpdateCrewMembers(UpdateCrewMembers data) {
        window.react();
        own(data.nickname(), Sound.HATCH);
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.crewChanged", data.nickname())));
    }

    /**
     * Notifies that the timer has been flipped.
     * Triggers a GUI update and shows an informational message if it is the first second and a nickname is present.
     *
     * @param data the TimerFlipped event data
     * @param firstSecond true if it is the first second after the timer was flipped
     */
    @Override
    public void notifyTimer(TimerFlipped data, boolean firstSecond) {
        window.react();
        if (firstSecond) {
            // The hourglass belongs to the table, not to a player: everyone hears it turn.
            Sounds.play(Sound.TIMER_FLIPPED);
            if (data.nickname() != null) {
                Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.timerFlipped", data.nickname())));
            }
        }
    }

    /**
     * Notifies that the timer has finished.
     * Triggers a GUI update.
     *
     * @param data the TimerFlipped event data
     */
    @Override
    public void notifyTimerFinished(TimerFlipped data) {
        window.react();

    }

    /**
     * Notifies that the last timer has been flipped.
     * Triggers a GUI update.
     */
    @Override
    public void notifyLastTimerFlipped() {
        window.react();
    }

    /**
     * Notifies that the game state has changed.
     * Updates the GUI according to the new game phase.
     */
    @Override
    public void notifyStateChange() {
        switch (mm.getGamePhase()) {
            case LOBBY:
                break;
            case BUILDING:
                window.navigateTo(GuiScene.BUILDING);
                break;
            case VALIDATION:
                window.navigateTo(GuiScene.VALIDATION);
                break;
            case CREW:
                window.navigateTo(GuiScene.CREW);
                break;
            case CARDS:
                // Either way a card has just been turned face up: the first one on entering the
                // phase, and the next one on every state change that stays inside it.
                Sounds.play(Sound.CARD_REVEALED);
                if (window.currentScene() != GuiScene.CARDS) {
                    window.navigateTo(GuiScene.CARDS);
                }
                break;
            case REWARD:
                Sounds.play(Sound.REWARD);
                window.navigateTo(GuiScene.REWARD);
                break;
            case FINISHED:
                String why = I18n.get(window.currentScene() == GuiScene.REWARD ? "game.over" : "game.interrupted");
                window.navigateTo(GuiScene.MENU);
                countDownStarted = false;
                Platform.runLater(() -> MessageController.showInfoMessage(why));
                break;
        }
    }

    /**
     * Plays an effect only when this player is the one who did it.
     * <p>
     * Four players build at the same time, and every one of their tiles arrives here. Without
     * this the building phase would be a constant clatter of other people's work.
     *
     * @param nickname who the event is about
     * @param sound    what to play if that is us
     */
    private void own(String nickname, Sound sound) {
        if (mm.getNickname() != null && mm.getNickname().equals(nickname)) {
            Sounds.play(sound);
        }
    }

    /** The enemy on the card takes what the cannons sent. */
    private void hitCard() {
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        if (card == null) {
            return;
        }
        Node target = Nodes.of(card).getValue0();
        Bounds where = target.localToScene(target.getBoundsInLocal());
        Sounds.play(Sound.HIT, target, new Point2D(where.getCenterX(), where.getCenterY()));
        Particles.over(target).ifPresent(layer -> {
            Point2D at = layer.centreOf(target);
            layer.debris(at, 1.6);
            layer.debris(at.add(-52, 34), 1);
            layer.debris(at.add(58, -28), 1);
            Animations.shake(target);
        });
    }
}
