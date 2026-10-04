package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.utils.Scaling;
import javafx.scene.Group;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.lobby.clientToServer.LeaveLobby;
import it.polimi.ingsw.event.lobby.clientToServer.PlayerReady;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.net.URL;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Controller for the lobby screen in the GUI.
 * <p>
 * This class manages the layout, resizing, and user interactions within the lobby,
 * including displaying player information, handling ready/not ready and leave lobby actions,
 * and responding to updates from the mini model.
 * Implements {@link MiniModelObserver} to react to model changes and {@link Initializable}
 * for JavaFX FXML initialization.
 */
public class LobbyController implements MiniModelObserver, Initializable {

    /**
     * The parent StackPane that contains the lobby elements.
     * This is used to manage the layout and display of the lobby screen.
     */
    @FXML private StackPane parent;

    /**
     * The SplitPane that contains the main layout of the lobby.
     * This is used to separate the lobby title and the lobby boxes.
     */
    @FXML private HBox mainHBox;

    /** Everything drawn against the design canvas, scaled as one piece. */
    @FXML private Group resizeGroup;

    /**
     * The ImageView that displays the title image of the lobby.
     * This is used to show the lobby title visually.
     */
    @FXML private ImageView titleImage;

    /**
     * The VBox that contains the right side of the lobby.
     * This is used to display the lobby name and other information.
     */
    @FXML private VBox rightVBox;

    /**
     * The Label that displays the name of the lobby.
     * This is used to show the current lobby name to the players.
     */
    @FXML private Label lobbyNameLabel;

    /**
     * The ScrollPane that contains the lobby boxes.
     * This is used to allow scrolling through the list of players in the lobby.
     */
    @FXML private ScrollPane lobbyBoxScrollPane;

    /**
     * The VBox that contains the lobby boxes.
     * This is used to lay out the individual player boxes in the lobby.
     */
    @FXML private VBox lobbyBoxVBox;

    /**
     * The HBox that contains the buttons for the lobby.
     * This is used to manage the layout of the buttons in the lobby screen.
     */
    @FXML private HBox buttonsHBox;

    /**
     * The Button that allows players to leave the lobby.
     * This is used to exit the current lobby and return to the main menu or previous screen.
     */
    @FXML private Button leaveLobbyButton;

    /**
     * The Button that allows players to create a new lobby.
     * This is used to initiate the creation of a new game lobby.
     */
    @FXML private Button readyOrNotButton;

    /**
     * Whether this player has said they are ready.
     * <p>
     * It used to be worked out by comparing the button's own label with the literal "READY" —
     * which stopped being true the moment the label came from the dictionary, so in Italian the
     * button read PRONTO, the comparison was always false, and pressing it sent the opposite of
     * what it said.
     */
    private boolean ready;



    /**
     * The original width of the main HBox when it was first loaded.
     * This is used to maintain the aspect ratio during resizing.
     */

    /**
     * The original height of the main HBox when it was first loaded.
     * This is used to maintain the aspect ratio during resizing.
     */





    /**
     * Initializes the lobby screen and its components.
     * <p>
     * This method is called automatically after the FXML fields are injected.
     * It performs the following actions:
     * <ul>
     *     <li>Sets the background image for the parent {@link StackPane}.</li>
     *     <li>Loads default values for layout ratios and dimensions from the FXML layout.</li>
     *     <li>Centers the main {@link HBox} in the parent {@link StackPane}.</li>
     *     <li>Adds listeners to the parent {@link StackPane} for dynamic resizing of the layout.</li>
     *     <li>Sets up a listener to handle scene and window changes for proper resizing.</li>
     *     <li>Configures the "Ready/Not Ready" button to send the appropriate event and update its label.</li>
     *     <li>Schedules delayed initialization to ensure correct initial sizing.</li>
     * </ul>
     *
     * @param url            The location used to resolve relative paths for the root object, or {@code null} if not known.
     * @param resourceBundle The resources used to localize the root object, or {@code null} if not localized.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.MENU);

        // Load default values for ratios and dimensions from the FXML layout
        // One way of scaling, the same as every other screen.
        Scaling.attach(parent, resizeGroup);

        readyOrNotButton.setOnAction(_ -> {
            boolean wanted = !ready;
            Requests.send(
                    () -> PlayerReady.requester(Client.transceiver, new Object()).request(new PlayerReady(MiniModel.getInstance().getUserID(), wanted)),
                    () -> {
                        ready = wanted;
                        readyOrNotButton.setText(I18n.get(ready ? "lobby.notReady" : "lobby.ready"));
                    });
        });

        leaveLobbyButton.setOnAction(_ -> {
            Requests.send(() -> LeaveLobby.requester(Client.transceiver, new Object()).request(new LeaveLobby(MiniModel.getInstance().getUserID(), MiniModel.getInstance().getCurrentLobby().getLobbyName())));
        });

    }



    /**
     * Displays a countdown overlay when the game is about to start.
     * <p>
     * This method creates a semi-transparent overlay with a countdown label,
     * which counts down from 10 seconds to I18n.get("lobby.go"). The overlay covers the entire
     * parent StackPane and dynamically adjusts its font size based on the main HBox height.
     * After the countdown, the overlay is removed and the resize listener is detached
     * to prevent memory leaks.
     */
    private void gameStarting() {
        // Show a countdown overlay when the game is starting
        Label countdownLabel = new Label(I18n.get("lobby.startingIn") + "\n10");
        countdownLabel.setAlignment(Pos.CENTER);
        countdownLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        countdownLabel.getStyleClass().add("gt-title-small");

        // Create a semi-transparent overlay that covers the entire parent
        StackPane overlay = new StackPane();
        overlay.prefWidthProperty().bind(parent.widthProperty());
        overlay.prefHeightProperty().bind(parent.heightProperty());
        overlay.getStyleClass().add("gt-scrim");
        overlay.getChildren().add(countdownLabel);

        // Add the overlay to the scene
        parent.getChildren().add(overlay);

        // Create the countdown
        Timeline timeline = new javafx.animation.Timeline();
        Duration duration = javafx.util.Duration.seconds(1);

        // Atomic integer for seconds left
        java.util.concurrent.atomic.AtomicInteger secondsLeft = new java.util.concurrent.atomic.AtomicInteger(10);

        timeline.getKeyFrames().add(
                new javafx.animation.KeyFrame(duration, _ -> {
                    secondsLeft.decrementAndGet();
                    if (secondsLeft.get() > 0) {
                        countdownLabel.setText(I18n.get("lobby.startingIn") + "\n" + secondsLeft.get());
                    } else {
                        countdownLabel.setText(I18n.get("lobby.go"));
                    }
                })
        );

        timeline.setCycleCount(10);
        timeline.setOnFinished(_ -> {
            // Wait an extra second to show I18n.get("lobby.go") before removing
            PauseTransition pause = new PauseTransition(Duration.seconds(1));
            pause.setOnFinished(_ -> {
                parent.getChildren().remove(overlay);
            });
            pause.play();
        });

        timeline.play();
    }


    /**
     * Reacts to updates in the mini model and refreshes the lobby screen accordingly.
     * <p>
     * This method is called when the mini model notifies its observers of a change.
     * It updates the lobby name, clears and repopulates the player list, and adjusts the player box sizes.
     * If the lobby is full (all players are present), it triggers a countdown overlay indicating the game is about to start.
     * All UI updates are performed on the JavaFX Application Thread.
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                MiniModel mm = MiniModel.getInstance();

                LobbyView lobbyView = mm.getCurrentLobby();
                if (lobbyView == null) return;

                // If the game is starting, show the countdown
                if (lobbyView.getPlayers().entrySet().stream().filter(Map.Entry::getValue).count() == lobbyView.getMaxPlayer()) {
                    gameStarting();
                }

                lobbyNameLabel.setText(lobbyView.getLobbyName());
                lobbyBoxVBox.getChildren().clear();
                Map<String, Boolean> players = lobbyView.getPlayers();

                for (Map.Entry<String, Boolean> entry : players.entrySet()) {
                    try {
                        MarkerView mv;
                        if (entry.getKey().equals(mm.getNickname())) {
                            mv = mm.getClientPlayer().getMarkerView();
                        } else {
                            mv = mm.getOtherPlayers().stream()
                                    .filter(player -> player.getUsername().equals(entry.getKey()))
                                    .findFirst()
                                    .map(PlayerDataView::getMarkerView)
                                    .orElse(null);
                        }

                        // A row on the same dark ground as everything else, with the state read
                        // as a colour rather than only as a word at the end of a sentence.
                        HBox playerBox = new HBox(12);
                        playerBox.setAlignment(Pos.CENTER_LEFT);
                        playerBox.setPadding(new javafx.geometry.Insets(10, 18, 10, 18));
                        playerBox.getStyleClass().add("gt-chip");

                        Label playerNameLabel = new Label(entry.getKey());
                        playerNameLabel.getStyleClass().add("gt-heading");

                        javafx.scene.layout.Region gap = new javafx.scene.layout.Region();
                        HBox.setHgrow(gap, javafx.scene.layout.Priority.ALWAYS);

                        Label status = new Label(I18n.get(
                                entry.getValue() ? "lobby.statusReady" : "lobby.statusNotReady"));
                        status.getStyleClass().add(entry.getValue() ? "gt-ready" : "gt-label-dim");
                        
                        // Add the player's marker view and name label to the player box
                        if (mv != null) {
                            playerBox.getChildren().add(Nodes.of(mv));
                        }
                        playerBox.getChildren().addAll(playerNameLabel, gap, status);

                        // Bind the width of the player box to the lobby box VBox width
                        playerBox.prefWidthProperty().bind(lobbyBoxVBox.widthProperty().subtract(20));

                        lobbyBoxVBox.getChildren().add(playerBox);

                    } catch (Exception e) {
                        // TODO: Decide whether to log this error or handle it differently
                        System.err.println("Error while loading data of player: " + entry.getKey() + ": " + e.getMessage());
                    }
                }

                    } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("LobbyController.react() failed: " + e, true);
            }
        });
    }
}
