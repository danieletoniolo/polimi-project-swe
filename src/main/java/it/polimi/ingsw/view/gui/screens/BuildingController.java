package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.cheatCode.CheatCode;
import it.polimi.ingsw.event.game.clientToServer.deck.PickLeaveDeck;
import it.polimi.ingsw.event.game.clientToServer.pickTile.PickTileFromBoard;
import it.polimi.ingsw.event.game.clientToServer.pickTile.PickTileFromReserve;
import it.polimi.ingsw.event.game.clientToServer.pickTile.PickTileFromSpaceship;
import it.polimi.ingsw.event.game.clientToServer.placeTile.PlaceTileToBoard;
import it.polimi.ingsw.event.game.clientToServer.placeTile.PlaceTileToReserve;
import it.polimi.ingsw.event.game.clientToServer.placeTile.PlaceTileToSpaceship;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.player.PlaceMarker;
import it.polimi.ingsw.event.game.clientToServer.rotateTile.RotateTile;
import it.polimi.ingsw.event.game.clientToServer.timer.FlipTimer;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.components.ComponentController;
import it.polimi.ingsw.view.gui.controllers.misc.ViewablePileController;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.controllers.misc.OtherPlayerOverlay;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.controllers.misc.StartPositions;
import javafx.animation.FadeTransition;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.scene.layout.Pane;
import org.javatuples.Pair;

import it.polimi.ingsw.view.miniModel.timer.TimerView;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.GamePhases;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the main building screen in the GUI.
 * Handles initialization, user interactions, and updates for the building phase.
 * Implements MiniModelObserver to react to model changes and Initializable for JavaFX setup.
 */
public class BuildingController implements MiniModelObserver, Initializable {

    /** The root StackPane of the scene. */
    @FXML private StackPane parent;

    /** Everything on the screen but the sky, laid out for 1600 by 900. */
    @FXML private Pane hud;

    /** The other players, to go and look at. */
    @FXML private HBox players;

    @FXML private StackPane ship;
    @FXML private StackPane timer;
    @FXML private StackPane pile;
    @FXML private VBox hand;
    @FXML private StackPane handComponent;
    @FXML private Button rotateButton;
    @FXML private Button pickNewTile;
    @FXML private StackPane board;
    @FXML private HBox decks;

    /** Where the decks are, which is nowhere on the first flight. */
    @FXML private StackPane deckShelf;
    @FXML private HBox lowerHBox;

    /** Group used for resizing the main content. */
    @FXML private Group resizeGroup;

    /** Overlay pane for displaying another player's spaceship. */
    private StackPane newOtherPlayerPane;

    /**
     * Reference to the singleton instance of MiniModel.
     */
    private final MiniModel mm = MiniModel.getInstance();

    private final Button flipTimerButton = new Button(I18n.get("building.flipTimer"));
    private final Button placeMarkerButton = new Button(I18n.get("building.placeMarker"));

    /** Puts away the cards being looked at, when there are any. */
    private Runnable closeDeck = () -> { };

    /** Whether the player has been asked where to start from, time being up. */
    private boolean asked;

    /**
     * Tracks if the 'P' key has been pressed for cheat code activation.
     */
    private boolean pKeyPressed = false;

    /**
     * Initializes the building screen, sets up event listeners, and configures UI components.
     *
     * @param url            The location used to resolve relative paths for the root object, or null if not known.
     * @param resourceBundle The resources used to localize the root object, or null if not found.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.DOCK);

        Scaling.attach(parent, resizeGroup);

        // The window outlives this screen: what listens to it has to be taken off it again, or the
        // screen stays in memory for as long as the game is open, and goes on answering the keys.
        EventHandler<KeyEvent> keys = this::keyPressed;
        hud.sceneProperty().addListener((_, before, now) -> {
            if (before != null) {
                before.removeEventHandler(KeyEvent.KEY_PRESSED, keys);
            }
            if (now != null) {
                now.addEventHandler(KeyEvent.KEY_PRESSED, keys);
            }
        });

        for (PlayerDataView player : mm.getOtherPlayers()) {
            players.getChildren().add(PlayerPlate.small(player, () -> showOtherPlayer(player)));
        }

        placeMarkerButton.getStyleClass().add("gt-button-confirm");
        placeMarkerButton.setOnMouseClicked(_ -> StartPositions.ask(parent, this::placeMarkerAtPosition));
        List<Button> bar = new ArrayList<>(List.of(placeMarkerButton));

        // The first flight has no hourglass, and no cards to look at beforehand.
        if (mm.getBoardView().getTimerView() != null) {
            timer.getChildren().add(Nodes.of(mm.getBoardView().getTimerView()).getValue0());
            flipTimerButton.getStyleClass().add("gt-button");
            flipTimerButton.setOnMouseClicked(_ -> Requests.send(
                    () -> FlipTimer.requester(Client.transceiver, new Object()).request(new FlipTimer(mm.getUserID()))));
            bar.addFirst(flipTimerButton);
        }
        ActionBar.fill(lowerHBox, bar);

        rotateButton.setOnMouseClicked(_ -> rotate());
        pickNewTile.setOnAction(_ -> Requests.send(
                () -> PickTileFromBoard.requester(Client.transceiver, new Object()).request(new PickTileFromBoard(mm.getUserID(), -1))));
    }

    /** R turns the tile in hand; P and then a number builds a whole ship, for whoever is testing. */
    private void keyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.P) {
            pKeyPressed = true;
            return;
        }
        if (event.getCode() == KeyCode.R) {
            rotate();
        } else if (pKeyPressed) {
            int ships = mm.getBoardView().getLevel() == LevelView.SECOND ? 4 : 2;
            int ship = switch (event.getCode()) {
                case DIGIT1, NUMPAD1 -> 0;
                case DIGIT2, NUMPAD2 -> 1;
                case DIGIT3, NUMPAD3 -> 2;
                case DIGIT4, NUMPAD4 -> 3;
                default -> ships;
            };
            if (ship < ships) {
                Requests.send(CheatCode.requester(Client.transceiver, new Object()), new CheatCode(mm.getUserID(), ship));
            }
        }
        pKeyPressed = false;
    }

    private void rotate() {
        ComponentView held = mm.getClientPlayer().getHand();
        if (held.getType() != ComponentTypeView.GENERIC) {
            Requests.send(() -> RotateTile.requester(Client.transceiver, new Object()).request(new RotateTile(mm.getUserID(), held.getID())));
        }
    }

    /** The decks that may be looked at, side by side; one in somebody else's hands is a shadow. */
    private void showDecks() {
        decks.getChildren().clear();
        boolean any = mm.getBoardView().getLevel() == LevelView.SECOND;
        deckShelf.setVisible(any);
        deckShelf.setManaged(any);
        if (!any) {
            return;
        }
        DeckView[] all = mm.getDeckViews().getValue0();
        Boolean[] there = mm.getDeckViews().getValue1();
        for (int i = 0; i < all.length; i++) {
            if (all[i] == null) {
                continue;
            }
            int index = i;
            StackPane place = new StackPane(Nodes.of(all[i]).getValue0());
            place.setMinSize(83, 98);
            place.setMaxSize(83, 98);
            place.getStyleClass().add("gt-deck");
            place.setOpacity(there != null && Boolean.FALSE.equals(there[i]) ? 0.3 : 1);
            place.setOnMouseClicked(_ -> Requests.send(
                    () -> PickLeaveDeck.requester(Client.transceiver, new Object()).request(new PickLeaveDeck(mm.getUserID(), 0, index)),
                    () -> showDeckView(mm.getDeckViews().getValue0()[index], index)));
            decks.getChildren().add(place);
        }
    }

    /**
     * Displays an overlay with the cards of the specified deck.
     * Allows the user to view up to 3 cards and close the overlay.
     * On closing, sends a PickLeaveDeck event to the server.
     *
     * @param deck     the DeckView containing the cards to display
     * @param position the position of the deck in the list
     */
    private void showDeckView(DeckView deck, int position) {
        Label title = new Label(I18n.get("building.deckCards"));
        title.getStyleClass().add("gt-title-small");

        HBox cards = new HBox(26);
        cards.setAlignment(Pos.CENTER);
        for (CardView card : deck.getDeck().stream().limit(3).toList()) {
            StackPane place = new StackPane(Nodes.of(card).getValue0());
            place.setMinSize(250, 384);
            place.setMaxSize(250, 384);
            cards.getChildren().add(place);
        }

        Button close = new Button(I18n.get("common.close"));
        close.getStyleClass().add("gt-button");
        StackPane overlay = Dialogs.show(parent, Dialogs.panel(900, title, cards, close), false);
        closeDeck = () -> {
            closeDeck = () -> { };
            Dialogs.dismiss(parent, overlay);
            // The cards were taken out of the deck to be shown, so it has to take them back.
            Nodes.of(deck).getValue1().react();
            Requests.send(() -> PickLeaveDeck.requester(Client.transceiver, new Object()).request(new PickLeaveDeck(mm.getUserID(), 1, position)));
        };
        close.setOnAction(_ -> closeDeck.run());
    }

    /**
     * Sends a request to place a marker at the specified position.
     * If successful, sends an EndTurn event. If an error occurs, displays an error message.
     *
     * @param position the position where the marker should be placed (0-based index)
     */
    private void placeMarkerAtPosition(int position) {
        // Two requests in a row: the turn only ends once the marker is down, so the second
        // waits for the first to be agreed rather than for it to return.
        Requests.send(
                () -> PlaceMarker.requester(Client.transceiver, new Object())
                        .request(new PlaceMarker(MiniModel.getInstance().getUserID(), position)),
                () -> Requests.send(() -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                        () -> MessageController.showInfoMessage(I18n.get("building.waitingOthers"))));
    }

    /**
     * Displays an overlay showing the selected other player's spaceship.
     * The overlay includes the player's ship, a title, and a back button to close the overlay.
     *
     * @param player the PlayerDataView representing the other player whose spaceship is to be displayed
     */
    private void showOtherPlayer(PlayerDataView player) {
        newOtherPlayerPane = OtherPlayerOverlay.show(parent, hud, player, this::hideOverlay);
    }

    /**
     * Hides the specified overlay pane with a fade-out animation and removes it from the parent StackPane.
     *
     * @param paneToHide the StackPane overlay to hide and remove
     */
    private void hideOverlay(StackPane paneToHide) {
        FadeTransition fadeOutContent = new FadeTransition(Duration.millis(300), paneToHide);
        fadeOutContent.setFromValue(1);
        fadeOutContent.setToValue(0);

        fadeOutContent.setOnFinished(_ -> {
            paneToHide.setVisible(false);
            parent.getChildren().remove(paneToHide); // Rimuovi dal parent, non dal resizeGroup
        });

        fadeOutContent.play();
    }

    /**
     * Sets up the interaction logic for the spaceship components.
     * Allows placing tiles on the spaceship or picking tiles from it based on the current hand component type.
     */
    private void setupSpaceShipInteraction() {
        Pair<Node, SpaceShipController> spaceShipPair = Nodes.of(mm.getClientPlayer().getShip());
        SpaceShipController spaceShipController = spaceShipPair.getValue1();

        for (ComponentController component : spaceShipController.getShipComponentControllers()) {
            if (component.getComponentView().getType() == ComponentTypeView.GENERIC) {
                component.getParent().setOnMouseClicked(_ -> {
                    Requests.send(() -> PlaceTileToSpaceship.requester(Client.transceiver, new Object()).request(new PlaceTileToSpaceship(mm.getUserID(), component.getComponentView().getRow() - 1, component.getComponentView().getCol() - 1)));
                });
            } else if (component.getComponentView().getID() == mm.getClientPlayer().getShip().peekLast().getID()) {
                component.getParent().setOnMouseClicked(_ -> {
                    Requests.send(() -> PickTileFromSpaceship.requester(Client.transceiver, new Object())
                            .request(new PickTileFromSpaceship(mm.getUserID())));
                });
            } else {
                component.getParent().setOnMouseClicked(null);
            }
        }

        if (mm.getClientPlayer().getHand().getType() == ComponentTypeView.GENERIC) {
            spaceShipController.getReserveLostGrid().setOnMouseClicked(null);
            for (ComponentController component : spaceShipController.getReservedComponentControllers()) {
                component.getParent().setOnMouseClicked(_ -> {
                    Requests.send(() -> PickTileFromReserve.requester(Client.transceiver, new Object()).request(new PickTileFromReserve(mm.getUserID(), component.getComponentView().getID())));
                });
            }
        } else {
            for (ComponentController component : spaceShipController.getReservedComponentControllers()) {
                component.getParent().setOnMouseClicked(null);
            }
            spaceShipController.getReserveLostGrid().setOnMouseClicked(_ -> {
                Requests.send(() -> PlaceTileToReserve.requester(Client.transceiver, new Object()).request(new PlaceTileToReserve(mm.getUserID())));
            });
        }
    }


    /**
     * Sets up the interaction logic for the viewable pile based on the current hand component type.
     * If the hand contains a GENERIC component, allows picking tiles from the pile.
     * Otherwise, allows placing the current hand component to the board.
     */
    private void setupPileInteraction() {
        Pair<Node, ViewablePileController> viewablePile = Nodes.of(mm.getViewablePile());
        ViewablePileController viewablePileCtrl = viewablePile.getValue1();

        if (mm.getClientPlayer().getHand().getType() == ComponentTypeView.GENERIC) {
            pile.setOnMouseClicked(null);

            for (int i = 0; i < viewablePileCtrl.getComponentControllers().size(); i++) {
                int finalI = i;

                viewablePileCtrl.getComponentControllers().get(i).getParent().setOnMouseClicked(_ -> {
                    int ID = mm.getViewablePile().getViewableComponents().stream()
                            .skip(finalI)
                            .map(ComponentView::getID)
                            .findFirst()
                            .orElse(-1);

                    Requests.send(() -> PickTileFromBoard.requester(Client.transceiver, new Object())
                            .request(new PickTileFromBoard(mm.getUserID(), ID)));
                });
            }
        } else {
            for (ComponentController component : viewablePileCtrl.getComponentControllers()) {
                component.getParent().setOnMouseClicked(null);
            }

            pile.setOnMouseClicked(_ -> {
                Requests.send(() -> PlaceTileToBoard.requester(Client.transceiver, new Object())
                        .request(new PlaceTileToBoard(mm.getUserID())));
            });
        }
    }

    /** A button that could only be refused is off, and when time is up there is one thing left to do. */
    private void showWhatIsLeftToDo() {
        TimerView hourglass = mm.getBoardView().getTimerView();
        boolean lastTurn = hourglass != null && hourglass.getTotalFlips() > 0 && hourglass.getNumberOfFlips() == hourglass.getTotalFlips();
        boolean timeUp = lastTurn && !hourglass.isRunning();
        boolean launched = mm.getBoardView().getPlayerPositions().stream().anyMatch(place -> place.getValue0() == mm.getClientPlayer().getMarkerView());
        boolean holding = mm.getClientPlayer().getHand().getType() != ComponentTypeView.GENERIC;

        rotateButton.setDisable(!holding || launched || timeUp);
        pickNewTile.setDisable(holding || launched || timeUp);
        flipTimerButton.setDisable(lastTurn || hourglass != null && hourglass.isRunning());
        placeMarkerButton.setDisable(launched);
        if (timeUp && !launched && !asked && mm.getGamePhase() == GamePhases.BUILDING) {
            asked = true;
            closeDeck.run();
            MessageController.showInfoMessage(I18n.get("building.timeUp"));
            StartPositions.ask(parent, this::placeMarkerAtPosition);
        }
    }

    /**
     * Reacts to changes in the MiniModel.
     * Updates the GUI components to reflect the current state of the model.
     * This method is called on the JavaFX Application Thread.
     */
    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            // The game may have ended between being told and getting here: somebody has left.
            if (mm.getClientPlayer() == null || mm.getBoardView() == null) {
                return;
            }

            setupSpaceShipInteraction();

            setupPileInteraction();

            try {
                Pair<Node, SpaceShipController> mine = Nodes.of(mm.getClientPlayer().getShip());
                ship.getChildren().setAll(mine.getValue0());
                handComponent.getChildren().setAll(Nodes.of(mm.getClientPlayer().getHand()).getValue0());
                pile.getChildren().setAll(Nodes.of(mm.getViewablePile()).getValue0());
                board.getChildren().setAll(Nodes.of(mm.getBoardView()).getValue0());
                showDecks();

                showWhatIsLeftToDo();
            } catch (Exception e) {
                Logger.getInstance().logError("BuildingController.react() failed: " + e, true);
            }
        });
    }
}
