package it.polimi.ingsw.view.gui;

import javafx.scene.layout.HBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.geometry.Pos;
import it.polimi.ingsw.view.gui.controllers.misc.ConnectionLostDialog;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.view.EventHandlerClient;
import it.polimi.ingsw.Client;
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
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.gui.sound.Music;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.miniModel.GamePhases;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CardViewType;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.scene.text.Font;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import org.javatuples.Pair;

/**
 * Main GUI manager class for the application.
 * Extends JavaFX Application and implements the Manager interface.
 * Handles scene transitions, event notifications, and GUI updates.
 */
public class GuiManager extends Application implements Manager {
    /** Main JavaFX scene for the application. */
    private static Scene scene;
    /** Root node of the current scene. */
    private static Parent root;
    /** Controller observing the MiniModel for GUI updates. */
    private static MiniModelObserver controller;
    /** Singleton instance of the MiniModel. */
    private final MiniModel mm = MiniModel.getInstance();
    /** Flag indicating if the countdown has started. */
    private boolean countDownStarted = false;
    /** Stores the result of the last dice roll as a string. */
    private String rollDice;

    /**
     * Enum representing the different scenes in the GUI.
     */
    private enum GuiScene {
        CONNECT("/fxml/screens/connect.fxml"),
        LOGIN("/fxml/screens/login.fxml"),
        MENU("/fxml/screens/menu.fxml"),
        LOBBY("/fxml/screens/lobby.fxml"),
        BUILDING("/fxml/screens/building.fxml"),
        VALIDATION("/fxml/screens/validation.fxml"),
        CREW("/fxml/screens/crew.fxml"),
        CARDS("/fxml/screens/cardsGame.fxml"),
        REWARD("/fxml/screens/reward.fxml");

        private final String fxml;

        GuiScene(String fxml) {
            this.fxml = fxml;
        }
    }

    private GuiScene currentScene;

    /**
     * The one GuiManager there is.
     * <p>
     * There used to be two: Client built one and passed it to the event handler, and
     * {@code Application.launch} reflectively built another to open the window. They disagreed
     * about which screen was showing, and a change of language ran the swap twice.
     */
    private static GuiManager instance;

    /**
     * Constructs a new GuiManager and initializes the root node as a StackPane.
     */
    public GuiManager() {
        root = new StackPane();
        // A layout resolves its %keys when it is loaded, so the way to change language without
        // restarting is to load the screen again. Every screen already rebuilds itself from the
        // MiniModel on react(), and the cross fade hides the seam.
        I18n.onChange(() -> {
            if (currentScene != null) {
                navigateTo(currentScene);
            }
        });
    }

    public static Scene getScene() {
        return scene;
    }

    /**
     * Wires the event handler to the instance JavaFX actually opened the window with.
     * <p>
     * JavaFX calls this before {@code start}, off the interface thread, which is the right moment:
     * the listeners have to be registered before anything can connect, or the server's answer
     * arrives with nobody listening for it.
     */
    @Override
    public void init() {
        instance = this;
        new EventHandlerClient(Client.transceiver, this);
    }

    /** Asks before closing a window that is holding a game open for other people. */
    private static void confirmQuit(StackPane pane) {
        Label title = new Label(I18n.get("host.quitTitle"));
        title.getStyleClass().add("gt-title-small");

        Label warning = new Label(I18n.get("host.quitWarning"));
        warning.getStyleClass().add("gt-label");
        warning.setWrapText(true);
        warning.setMaxWidth(400);

        Button quit = new Button(I18n.get("host.quitConfirm"));
        quit.getStyleClass().add("gt-button-danger");

        Button stay = new Button(I18n.get("common.cancel"));
        stay.getStyleClass().addAll("gt-outline", "gt-button-compact");

        HBox buttons = new HBox(12, stay, quit);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(pane, Dialogs.panel(460, title, warning, buttons), false);
        stay.setOnAction(_ -> Dialogs.dismiss(pane, overlay));
        quit.setOnAction(_ -> {
            Platform.exit();
            System.exit(0);
        });
    }

    /**
     * Leaves the connect screen once a server has answered.
     */
    public static void showLogin() {
        if (instance != null) {
            instance.navigateTo(GuiScene.LOGIN);
        }
    }

    /**
     * Starts the JavaFX application, sets up the initial login scene, and initializes the controller.
     *
     * @param stage the primary stage for this application
     */
    @Override
    public void start(Stage stage) {
        scene = new Scene(root);
        // The same face the card titles are drawn in, so the window and the artwork agree.
        Font.loadFont(Objects.requireNonNull(
                getClass().getResourceAsStream("/font/Anton-Regular.ttf")), 12);

        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/css/theme.css")).toExternalForm());

        // Open at the size the screens are drawn for, so the game does not start permanently
        // shrunk to two thirds — but never larger than the display it has to fit on.
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.min(Scaling.DESIGN_WIDTH, screen.getWidth()));
        stage.setHeight(Math.min(Scaling.DESIGN_HEIGHT, screen.getHeight()));
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.centerOnScreen();
        stage.setTitle("Galaxy Trucker");
        stage.getIcons().add(new Image(getClass().getResourceAsStream("/image/background/galaxyTruckerIcon.png")));
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            // A hosted game lives in this program: closing the window drops every player
            // connected to it, and there is no way to hand the game over. So it asks first.
            if (GameServer.running().isPresent() && root instanceof StackPane pane) {
                event.consume();
                confirmQuit(pane);
                return;
            }
            Platform.exit();
            System.exit(0);
        });
        stage.show();
        // Nothing is connected yet: the first screen is the one that asks where to play.
        navigateTo(GuiScene.CONNECT);
    }

    /**
     * Notifies that the nickname has been set and transitions to the menu scene.
     *
     * @param data the NicknameSet event data
     */
    @Override
    public void notifyNicknameSet(NicknameSet data) {
        this.navigateTo(GuiScene.MENU);
    }

    /**
     * Notifies that the connection has been lost and transitions to the menu scene.
     */
    @Override
    public void notifyConnectionLost() {
        Platform.runLater(() -> {
            if (root instanceof StackPane pane) {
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
            controller.react();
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
            this.navigateTo(GuiScene.LOBBY);
        }
        else {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.created", data.nickname())));
            // controller.setMessage("Lobby " + data.lobbyName() + " created by " + data.nickname());
            controller.react();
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
            this.navigateTo(GuiScene.LOBBY);
        }
        else {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.joined", data.nickname())));
            controller.react();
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
            this.navigateTo(GuiScene.MENU);
        }
        else {
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("lobby.left", data.nickname())));
            controller.react();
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
        if (currentScene == GuiScene.LOBBY) {
            this.navigateTo(GuiScene.MENU);
        }
        else {
            controller.react();
        }
    }

    /**
     * Notifies that a player is ready in the lobby.
     * Triggers a GUI update.
     */
    @Override
    public void notifyReadyPlayer() {
        controller.react();
    }

    /**
     * Notifies that the countdown has started.
     * Ensures the countdown is only started once and triggers a GUI update.
     */
    @Override
    public void notifyCountDown() {
        if (!countDownStarted) {
            countDownStarted = true;
            controller.react();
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
        controller.react();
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
        rollDice = I18n.get("game.diceRolled", data.nickname(), data.diceValue1(), data.diceValue2(), data.diceValue1() + data.diceValue2());
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.diceRolled", data.nickname(), data.diceValue1(), data.diceValue2(), data.diceValue1() + data.diceValue2())));
        controller.react();
    }

    /**
     * Notifies that there has been a battery loss.
     * Triggers a GUI update.
     *
     * @param data the BatteriesLoss event data
     */
    @Override
    public void notifyBatteriesLoss(BatteriesLoss data) {
        controller.react();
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
            message = data.message();
            CardsGameController.actionGiveUp();
        } else {
            message = I18n.get("game.forcedGiveUp", data.nickname());
            CardsGameController.waitingActionState();
        }
        Platform.runLater(() -> MessageController.showInfoMessage(message));
        controller.react();
    }

    /**
     * Notifies that a penalty must be managed by a player.
     * Shows a specific message depending on the penalty type and whether the current user is involved.
     *
     * @param data the ForcingPenalty event data containing the penalty type and the player nickname
     */
    @Override
    public void notifyForcingPenalty(ForcingPenalty data) {
        controller.react();

        String message = "";
        if (mm.getNickname().equals(data.nickname())) {
            switch (data.penaltyType()) {
                case 0:
                    message = I18n.get("penalty.crew");
                    CardsGameController.actionCabins();
                    break;
                case 1:
                    message = I18n.get("penalty.goods");
                    CardsGameController.actionDiscardGoods();
                    break;
                case 2:
                    message = I18n.get("penalty.batteries");
                    CardsGameController.actionDiscardBatteries();
                    break;
                case 3:
                    message = I18n.get("penalty.hit");
                    CardsGameController.actionRollDice();
                    break;
            }
        } else {
            CardsGameController.resetActionState();
            message = I18n.get("penalty.waiting", data.nickname());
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
            Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.goodsChanged", data.nickname())));
        }
        controller.react();

    }

    /**
     * Notifies that a tile has been picked from the board.
     * Triggers a GUI update.
     */
    @Override
    public void notifyPickedTileFromBoard() {
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
        controller.react();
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
            // The guns won it, and it saved the whole table, so the whole table hears them.
            Sounds.play(Sound.CANNON);
            if (mm.getNickname().equals(data.nickname())) {
                Platform.runLater(this::fireCannons);
            }
            message = I18n.get("combat.defeated", data.nickname());
        } else {
            if (mm.getNickname().equals(data.nickname())) {
                CardViewType cardViewType = mm.getShuffledDeckView().getDeck().peek().getCardViewType();
                if (Objects.requireNonNull(cardViewType) == CardViewType.SLAVERS) {
                    message = "";
                    CardsGameController.actionCabins();
                } else if (cardViewType == CardViewType.SMUGGLERS) {
                    message = "";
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

        controller.react();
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
        controller.react();

    }

    /**
     * Notifies that a marker has been moved by a player.
     * Updates the GUI and shows an informational message.
     *
     * @param data the MoveMarker event containing information about the movement
     */
    @Override
    public void notifyMoveMarker(MoveMarker data) {
        controller.react();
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
        Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.markerRemoved", data.nickname())));
    }

    /**
     * Notifies that a player has given up.
     * Updates the GUI and shows an informational message.
     *
     * @param data the PlayerGaveUp event containing information about the player who gave up
     */
    @Override
    public void notifyPlayerGaveUp(PlayerGaveUp data) {
        controller.react();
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
            Platform.runLater(() -> Animations.highlight(Nodes.of(mm.getClientPlayer().getShip()).getValue0()));
            message = I18n.get("turn.yours");
            CardView card = mm.getShuffledDeckView().getDeck().peek();
            switch (card.getCardViewType()) {
                case OPENSPACE:
                    CardsGameController.actionEngine();
                    message += " " + I18n.get("turn.engine");
                    break;
                case SLAVERS:
                case SMUGGLERS:
                case PIRATES:
                    CardsGameController.actionCannon();
                    message += " " + I18n.get("turn.cannon");
                    break;
                case STARDUST:
                    CardsGameController.resetActionState();
                    message += " " + I18n.get("turn.stardust");
                    break;
                case EPIDEMIC:
                    CardsGameController.resetActionState();
                    message += " " + I18n.get("turn.epidemic");
                    break;
                case PLANETS:
                case ABANDONEDSHIP:
                case ABANDONEDSTATION:
                    CardsGameController.actionAccept();
                    message += " " + I18n.get("turn.accept");
                    break;
                case METEORSSWARM:
                    CardsGameController.actionRollDice();
                    message += " " + I18n.get("turn.rollDice");
                    break;
                case COMBATZONE:
                    switch (mm.getCombatZonePhase()) {
                        case 0:
                            if (mm.getShuffledDeckView().getDeck().peek().getLevel() == 1) {
                                CardsGameController.resetActionState();
                                message += " " + I18n.get("turn.penaltyLowestCrew");
                            } else {
                                CardsGameController.actionCannon();
                                message += " " + I18n.get("turn.cannon");
                            }
                            break;
                        case 1:
                            CardsGameController.actionEngine();
                            message += " " + I18n.get("turn.engine");
                            break;
                        case 2:
                            if (mm.getShuffledDeckView().getDeck().peek().getLevel() == 1) {
                                CardsGameController.actionCannon();
                                message += " " + I18n.get("turn.cannon");
                            } else {
                                message = "";
                            }
                            break;
                    }
            }
        }

        controller.react();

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
        controller.react();
    }

    /**
     * Notifies that the coins have been updated for a player.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the UpdateCoins event data
     */
    @Override
    public void notifyUpdateCoins(UpdateCoins data) {
        controller.react();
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
        controller.react();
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
        controller.react();
        StringBuilder message = new StringBuilder();
        if (data.nicknames().size() == 1) {
            message.append(I18n.get("ship.bestSingle", data.nicknames().getFirst()));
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
        controller.react();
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
        controller.react();
        own(data.nickname(), Sound.HIT);
        if (mm.getNickname() != null && mm.getNickname().equals(data.nickname())) {
            // Tiles simply vanished before. The ship now takes the blow where it is felt, and
            // comes apart where it was hit.
            Platform.runLater(() -> {
                Pair<Node, SpaceShipController> ship = Nodes.of(mm.getClientPlayer().getShip());
                Particles.over(ship.getValue0()).ifPresent(layer -> {
                    for (Pair<Integer, Integer> cell : data.destroyedComponents()) {
                        Bounds where = layer.local(ship.getValue1().cellBounds(cell.getValue0(), cell.getValue1()));
                        layer.debris(new Point2D(where.getCenterX(), where.getCenterY()), where.getWidth() / 100);
                    }
                });
                Animations.shake(ship.getValue0());
            });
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
        controller.react();
    }

    /**
     * Notifies that invalid components have been detected.
     * Triggers a GUI update.
     *
     * @param data the InvalidComponents event data
     */
    @Override
    public void notifyInvalidComponents(InvalidComponents data) {
        controller.react();
    }

    /**
     * Notifies that the cannon strength has been set.
     * Triggers a GUI update.
     *
     * @param data the SetCannonStrength event data
     */
    @Override
    public void notifySetCannonStrength(SetCannonStrength data) {
        controller.react();

    }

    /**
     * Notifies that the engine strength has been set.
     * Triggers a GUI update.
     *
     * @param data the SetEngineStrength event data
     */
    @Override
    public void notifySetEngineStrength(SetEngineStrength data) {
        controller.react();

    }

    /**
     * Notifies that the crew members have been updated.
     * Triggers a GUI update and shows an informational message.
     *
     * @param data the UpdateCrewMembers event data
     */
    @Override
    public void notifyUpdateCrewMembers(UpdateCrewMembers data) {
        controller.react();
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
        controller.react();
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
        controller.react();

    }

    /**
     * Notifies that the last timer has been flipped.
     * Triggers a GUI update.
     */
    @Override
    public void notifyLastTimerFlipped() {
        controller.react();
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
                this.navigateTo(GuiScene.BUILDING);
                break;
            case VALIDATION:
                this.navigateTo(GuiScene.VALIDATION);
                break;
            case CREW:
                this.navigateTo(GuiScene.CREW);
                break;
            case CARDS:
                // Either way a card has just been turned face up: the first one on entering the
                // phase, and the next one on every state change that stays inside it.
                Sounds.play(Sound.CARD_REVEALED);
                if (currentScene != GuiScene.CARDS) {
                    this.navigateTo(GuiScene.CARDS);
                }
                break;
            case REWARD:
                Sounds.play(Sound.REWARD);
                this.navigateTo(GuiScene.REWARD);
                break;
            case FINISHED:
                this.navigateTo(GuiScene.MENU);
                countDownStarted = false;
                Platform.runLater(() -> MessageController.showInfoMessage(I18n.get("game.backToMenu")));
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
    /**
     * Every gun on this player's ship fires at the card it has just beaten, one after another.
     */
    private void fireCannons() {
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        if (card == null) {
            return;
        }
        Node target = Nodes.of(card).getValue0();
        Particles.over(target).ifPresent(layer -> {
            Point2D at = layer.centreOf(target);
            int shot = 0;
            for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
                for (ComponentView component : row) {
                    if (component instanceof CannonView && Nodes.of(component).getValue0().getScene() != null) {
                        Point2D from = layer.centreOf(Nodes.of(component).getValue0());
                        PauseTransition wait = new PauseTransition(Duration.millis(70 * shot++));
                        wait.setOnFinished(_ -> layer.trail(from, at, Color.web("#FF6BF0")));
                        wait.play();
                    }
                }
            }
        });
    }

    private void own(String nickname, Sound sound) {
        if (mm.getNickname() != null && mm.getNickname().equals(nickname)) {
            Sounds.play(sound);
        }
    }

    /**
     * Opens a screen, replacing whatever is showing.
     * <p>
     * There were seven of these, identical but for the file they loaded. They also ran straight
     * off whichever thread asked — usually the network one — while touching the scene graph,
     * which only the JavaFX thread may do.
     *
     * @param target the screen to open
     */
    private void navigateTo(GuiScene target) {
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(target.fxml), I18n.bundle());
                Parent next = loader.load();
                controller = loader.getController();
                controller.react();
                // Every screen gets the options cog here, so no layout file has to ask for it and
                // a screen added later cannot forget it.
                if (next instanceof StackPane pane) {
                    Options.attachTo(pane);
                }
                Animations.crossFade(scene, next);
                root = next;
                currentScene = target;
                Music.play(switch (target) {
                    case BUILDING, VALIDATION, CREW -> Music.Track.BUILDING;
                    case CARDS -> Music.Track.FLIGHT;
                    default -> Music.Track.MENU;
                });
            } catch (IOException e) {
                Logger.getInstance().logError("Could not open " + target + ": " + e, true);
            }
        });
    }
}
