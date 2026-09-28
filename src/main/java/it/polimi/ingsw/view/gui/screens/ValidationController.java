package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.player.PlaceMarker;
import it.polimi.ingsw.event.game.clientToServer.spaceship.ChooseFragment;
import it.polimi.ingsw.event.game.clientToServer.spaceship.DestroyComponents;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.gui.controllers.misc.OtherPlayerOverlay;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Glow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.javatuples.Pair;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for the validation screen in the GUI.
 * Handles user interactions, UI updates, and communication with the MiniModel.
 * Implements MiniModelObserver to react to model changes and Initializable for JavaFX initialization.
 */
public class ValidationController implements MiniModelObserver, Initializable {

    /** The root StackPane of the scene, used for layout and overlays. */
    @FXML private StackPane parent;

    /** Group used for resizing the main content proportionally. */
    @FXML private Group resizeGroup;

    /** Main vertical box containing the primary UI elements. */
    @FXML private VBox mainVBox;

    /** Label displaying the title of the screen. */
    @FXML private Label titleLabel;

    /** HBox containing the central UI elements. */
    @FXML private HBox centerHBox;

    /** StackPane representing the game board. */
    @FXML private StackPane board;

    /** StackPane representing the client's spaceship. */
    @FXML private StackPane clientShip;

    /** HBox containing the lower action buttons. */
    @FXML private HBox lowerHBox;

    /** Overlay pane for validation options. */
    private StackPane newValidationOptionsPane;

    /** Overlay pane for viewing another player's spaceship. */
    private StackPane newOtherPlayerPane;

    /**
     * Reference to the singleton instance of MiniModel, used to access and observe the game state.
     */
    private final MiniModel mm = MiniModel.getInstance();

    /**
     * List of pairs representing the coordinates of components selected for destruction.
     */
    private final List<Pair<Integer, Integer>> componentsToDestroy = new ArrayList<>();

    /**
     * Indicates whether the player has placed the marker during their turn.
     */
    private boolean placedMarker;
    boolean found;

    private final double ORIGINAL_MAIN_VBOX_WIDTH = 1600.0;
    private final double ORIGINAL_MAIN_VBOX_HEIGHT = 900.0;

    private final ArrayList<Button> onScreenButtons = new ArrayList<>();

    /**
     * Initializes the validation screen controller.
     * Sets up the background, layout bindings, button actions, and initial UI state.
     * Called automatically by the JavaFX framework after FXML loading.
     *
     * @param url The location used to resolve relative paths for the root object, or null if not known.
     * @param resourceBundle The resources used to localize the root object, or null if not localized.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.GAME);

        StackPane.setAlignment(mainVBox, Pos.CENTER);

        ChangeListener<Number> resizeListener = createResizeListener();
        parent.widthProperty().addListener(resizeListener);
        parent.heightProperty().addListener(resizeListener);

        mainVBox.sceneProperty().addListener((_, _, newScene) -> {
            if (newScene != null) {
                Platform.runLater(() -> {
                    resizeListener.changed(null, null, null);
                    newScene.windowProperty().addListener((_, _, newWin) -> {
                        if (newWin != null) {
                            Platform.runLater(() -> resizeListener.changed(null, null, null));
                        }
                    });
                });
            }
        });

        placedMarker = true;

        react();
    }

    /**
     * Creates a ChangeListener that handles resizing of the main content.
     * Scales the resizeGroup proportionally based on the parent StackPane's width and height,
     * maintaining the aspect ratio defined by ORIGINAL_MAIN_VBOX_WIDTH and ORIGINAL_MAIN_VBOX_HEIGHT.
     *
     * @return a ChangeListener for Number properties to handle resizing logic
     */
    private ChangeListener<Number> createResizeListener() {
        return Scaling.fitToParent(parent, resizeGroup);
    }

    /**
     * Reacts to changes in the MiniModel and updates the GUI accordingly.
     * This method is called on the JavaFX Application Thread and handles:
     * - Marker placement logic
     * - Button event handlers
     * - Component highlighting and selection
     * - Board and spaceship UI updates
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            onScreenButtons.clear();

            for (ComponentView component : mm.getClientPlayer().getShip().getDiscardReservedPile().getReserved()) {
                Node node = Nodes.of(component).getValue0();

                node.setOnMouseClicked(null);
                node.setEffect(null);
                node.setOpacity(1.0);
            }

            if (mm.getClientPlayer().getShip().getFragments() != null && mm.getClientPlayer().getShip().getFragments().size() > 1) {
                Button chooseFragments = new Button(I18n.get("cards.chooseFragments"));

                chooseFragments.setOnMouseClicked(_ -> {
                    List<Color> colors = new ArrayList<>();
                    colors.add(Color.RED);
                    colors.add(Color.GREEN);
                    colors.add(Color.BLUE);
                    colors.add(Color.YELLOW);
                    colors.add(Color.ORANGE);
                    colors.add(Color.PURPLE);
                    colors.add(Color.PINK);
                    colors.add(Color.BROWN);
                    colors.add(Color.GRAY);
                    colors.add(Color.BLACK);
                    colors.add(Color.WHITE);
                    colors.add(Color.CYAN);
                    colors.add(Color.MAGENTA);
                    colors.add(Color.LIME);
                    colors.add(Color.OLIVE);
                    colors.add(Color.NAVY);
                    colors.add(Color.TEAL);
                    colors.add(Color.MAROON);
                    colors.add(Color.AQUA);
                    colors.add(Color.GOLD);
                    colors.add(Color.SILVER);
                    colors.add(Color.CORAL);
                    colors.add(Color.INDIGO);
                    colors.add(Color.VIOLET);
                    colors.add(Color.KHAKI);
                    colors.add(Color.TURQUOISE);
                    colors.add(Color.SALMON);
                    int i = 0;
                    for (List<Pair<Integer, Integer>> group : mm.getClientPlayer().getShip().getFragments()) {
                        for (Pair<Integer, Integer> pair : group) {
                            Node node = Nodes.of(mm.getClientPlayer().getShip().getComponent(pair.getValue0(), pair.getValue1())).getValue0();

                            DropShadow redGlow = new DropShadow();
                            redGlow.setColor(colors.get(i));
                            redGlow.setRadius(20);
                            redGlow.setSpread(0.6);

                            Glow glow = new Glow(0.7);
                            glow.setInput(redGlow);

                            node.setEffect(glow);

                            int finalI = i;
                            node.setOnMouseClicked(_ -> {
                                Requests.send(
                                        () -> ChooseFragment.requester(Client.transceiver, new Object()).request(new ChooseFragment(mm.getUserID(), finalI)),
                                        this::resetHandlers,
                                        status -> {
                                            error(status);
                                            resetHandlers();
                                        });
                            });
                        }
                        i++;
                    }
                });
                onScreenButtons.add(chooseFragments);
            }
            else {
                found = false;
                if (mm.getBoardView().getLevel() == LevelView.LEARNING) {
                    for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
                        for (ComponentView component : row) {
                            if (component != null && component.getIsWrong()) {
                                placedMarker = false;
                                found = true;
                                break;
                            }
                        }
                    }
                }

                Button destroyComponentsButton = new Button(I18n.get("validation.destroy"));
                Button cancelSelectionButton = new Button(I18n.get("common.cancel"));
                Button placeMarkerButton = new Button(I18n.get("validation.placeMarker"));

                onScreenButtons.add(destroyComponentsButton);
                onScreenButtons.add(cancelSelectionButton);
                onScreenButtons.add(placeMarkerButton);

                placeMarkerButton.setOnMouseClicked(_ -> showMarkerPositionSelector());

                destroyComponentsButton.setOnMouseClicked(_ -> {
                    // The event keeps a reference to this list, and the next line empties it:
                    // sending it as it was needs a copy now that the reply is awaited elsewhere.
                    List<Pair<Integer, Integer>> chosen = new ArrayList<>(componentsToDestroy);
                    componentsToDestroy.clear();
                    Requests.send(
                            () -> DestroyComponents.requester(Client.transceiver, new Object()).request(new DestroyComponents(mm.getUserID(), chosen)),
                            () -> {
                                resetHandlers();
                                react();
                            },
                            this::error);
                });

                cancelSelectionButton.setOnMouseClicked(_ -> {
                    for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
                        for (ComponentView component : row) {
                            if (component != null) {
                                Node node = Nodes.of(component).getValue0();

                                node.setDisable(false);
                                node.setOpacity(1.0);
                            }
                        }
                    }
                    componentsToDestroy.clear();
                });

                for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
                    for (ComponentView component : row) {
                        if (component != null) {
                            Node node = Nodes.of(component).getValue0();

                            if (component.getIsWrong()) {
                                DropShadow redGlow = new DropShadow();
                                redGlow.setColor(Color.RED);
                                redGlow.setRadius(20);
                                redGlow.setSpread(0.6);

                                Glow glow = new Glow(0.7);
                                glow.setInput(redGlow);

                                node.setEffect(glow);
                            } else {
                                node.setEffect(null);
                            }

                            node.setOnMouseClicked(_ -> {
                                node.setDisable(true); // disable clicks on the component

                                node.setOpacity(0.5); // Set opacity to indicate selection

                                componentsToDestroy.add(new Pair<>(component.getRow() - 1, component.getCol() - 1));
                            });
                        }
                    }
                }
            }

            Button endTurnButton = new Button(I18n.get("validation.confirmChanges"));

            endTurnButton.setOnMouseClicked(_ -> {
                if (!placedMarker && !found) {
                    MessageController.showErrorMessage(I18n.get("validation.needMarker"));
                } else {
                    Requests.send(
                            () -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                            () -> MessageController.showInfoMessage(I18n.get("validation.confirmed")),
                            this::error);
                }
            });

            onScreenButtons.add(endTurnButton);


            for (PlayerDataView player : mm.getOtherPlayers()) {
                Button otherButtonPlayer = new Button(I18n.get("common.viewShip", player.getUsername()));
                otherButtonPlayer.setOnMouseClicked(_ -> showOtherPlayer(player));
                onScreenButtons.add(otherButtonPlayer);
            }

            showButtons();

            board.getChildren().clear();
            board.getChildren().add(Nodes.of(mm.getBoardView()).getValue0());

            clientShip.getChildren().clear();
            clientShip.getChildren().add(Nodes.of(mm.getClientPlayer().getShip()).getValue0());
        });
    }

    /**
     * Displays an overlay allowing the user to select a marker position.
     * Creates a modal pane with position buttons and a cancel option.
     * When a position is selected, calls placeMarkerAtPosition and hides the overlay.
     */
    private void showMarkerPositionSelector() {
        StackPane markerSelectorPane = new StackPane();
        markerSelectorPane.getStyleClass().add("gt-scrim");

        markerSelectorPane.prefWidthProperty().bind(parent.widthProperty());
        markerSelectorPane.prefHeightProperty().bind(parent.heightProperty());
        markerSelectorPane.maxWidthProperty().bind(parent.widthProperty());
        markerSelectorPane.maxHeightProperty().bind(parent.heightProperty());

        VBox selectorVBox = new VBox(20);
        selectorVBox.setAlignment(Pos.CENTER);

        selectorVBox.prefWidthProperty().bind(mainVBox.widthProperty().multiply(0.5));
        selectorVBox.prefHeightProperty().bind(mainVBox.heightProperty().multiply(0.6));

        Label titleLabel = new Label(I18n.get("validation.selectMarkerPosition"));
        titleLabel.getStyleClass().add("gt-title-small");
        titleLabel.setEffect(new DropShadow());

        VBox buttonsVBox = new VBox(15);
        buttonsVBox.setAlignment(Pos.CENTER);

        for (int i = 1; i <= 4; i++) {
            Button positionButton = new Button(I18n.get("common.position", i));
            positionButton.setPrefSize(300, 60);
            positionButton.getStyleClass().add("gt-button");

            int position = i - 1;
            positionButton.setOnAction(_ -> {
                placeMarkerAtPosition(position);
                hideOverlay(markerSelectorPane);
            });

            buttonsVBox.getChildren().add(positionButton);
        }

        Button cancelButton = new Button(I18n.get("common.cancel"));
        cancelButton.setPrefSize(300, 60);
        cancelButton.getStyleClass().add("gt-button-danger");
        cancelButton.setOnAction(_ -> hideOverlay(markerSelectorPane));

        selectorVBox.getChildren().addAll(titleLabel, buttonsVBox, cancelButton);
        markerSelectorPane.getChildren().add(selectorVBox);
        StackPane.setAlignment(selectorVBox, Pos.CENTER);

        // Aggiungi al parent
        parent.getChildren().add(markerSelectorPane);
        markerSelectorPane.setVisible(false);

        Platform.runLater(() -> {
            markerSelectorPane.setVisible(true);
            markerSelectorPane.toFront();
            parent.layout();

            markerSelectorPane.setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(300), markerSelectorPane);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
    }

    /**
     * Sends a request to place the marker at the specified position.
     * Updates the placedMarker flag if successful, or shows an error message if the request fails.
     *
     * @param position the position index (0-based) where the marker should be placed
     */
    private void placeMarkerAtPosition(int position) {
        Requests.send(
                () -> PlaceMarker.requester(Client.transceiver, new Object())
                        .request(new PlaceMarker(MiniModel.getInstance().getUserID(), position)),
                () -> placedMarker = true,
                this::error);
    }

    /**
     * Displays an overlay showing the selected player's spaceship.
     * Creates a modal pane with the player's ship and a back button to close the overlay.
     *
     * @param player the PlayerDataView representing the player whose spaceship is to be displayed
     */
    private void showOtherPlayer(PlayerDataView player) {
        newOtherPlayerPane = OtherPlayerOverlay.show(parent, mainVBox, player, this::hideOverlay);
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
     * Hides the validation options overlay with a fade-out animation and sets its visibility to false.
     * This method does not remove the pane from the parent StackPane.
     *
     * @param pane the StackPane overlay representing the validation options to hide
     */
    private void hideValidationOptions(StackPane pane) {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), pane);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(_ -> pane.setVisible(false));
        fadeOut.play();
    }

    /**
     * Resets all mouse click handlers and visual effects on the components
     * of the client's spaceship. This is typically used to clear any
     * selection or highlighting state after an error or when reinitializing
     * the UI.
     */
    private void resetHandlers() {
        for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView component : row) {
                if (component != null) {
                    Node node = Nodes.of(component).getValue0();
                    node.setEffect(null);
                    node.setDisable(false);
                    node.setOnMouseClicked(null);
                    node.setOpacity(1.0);
                }
            }
        }
    }

    /**
     * Handles error events by displaying an error message to the user and resetting UI handlers.
     *
     * @param status the StatusEvent containing error information to be displayed
     */
    private void error(StatusEvent status) {
        MessageController.showErrorMessage(((Pota) status).errorMessage());
        resetHandlers();
        react();
    }

    private void showButtons() {
        lowerHBox.getChildren().clear();
        for (Button button : onScreenButtons) {
            button.getStyleClass().add("gt-button");
            button.prefWidthProperty().bind(lowerHBox.widthProperty().divide(onScreenButtons.size()));
            lowerHBox.getChildren().add(button);
        }
    }
}
