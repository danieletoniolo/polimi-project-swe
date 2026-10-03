package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.utils.Scaling;
import javafx.scene.Group;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.lobby.clientToServer.CreateLobby;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller for the main menu screen in the GUI.
 * <p>
 * This class manages the layout, resizing, and user interactions
 * for the lobby menu, including creating and joining lobbies.
 * It observes changes in the MiniModel to update the lobby view dynamically.
 * </p>
 */
public class MenuController implements MiniModelObserver, Initializable {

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
     * The Button that allows players to create a new lobby.
     * This is used to initiate the creation of a new game lobby.
     */
    @FXML private Button createLobbyButton;

    /**
     * The StackPane that it is used as an overlay when the create new lobby options are displayed.
     */
    private StackPane newLobbyOptionsPane;

    /**
     * The VBox that contains the new lobby options.
     * This is used to lay out the controls for creating a new lobby.
     */
    private VBox newLobbyOptionsVBox;

    /** The create-a-game dialog, at the size it is drawn against the design canvas. */
    private static final double DIALOG_WIDTH = 460;
    private static final double CONTROL_WIDTH = 300;

    /** Everything drawn against the design canvas, scaled as one piece. */
    @FXML private Group resizeGroup;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.MENU);
        // One way of scaling, the same as every other screen: the layout is drawn against a fixed
        // canvas and scaled whole. The sixty lines this replaces computed a size for each piece
        // from a ratio of the window, and then a font size from that — which is why this screen
        // carried five setStyle calls that the stylesheet already had an answer for.
        Scaling.attach(parent, resizeGroup);

        createLobbyButton.setOnAction(_ -> showNewLobbyOptions());
    }


    /**
     * Reacts to changes in the MiniModel, specifically updates the lobby boxes.
     * This method is called whenever the MiniModel notifies observers of changes,
     * such as when a new lobby is created or an existing lobby is updated.
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                MiniModel mm = MiniModel.getInstance();

                // Update the lobbies in the lobby box VBox
                lobbyBoxVBox.getChildren().clear();
                for (LobbyView lv : mm.getLobbiesView()) {
                    Node lobbyBoxNode = Nodes.of(lv);
                    // Bind the width of the lobby box to the VBox width minus some padding
                    if (lobbyBoxNode instanceof StackPane sp) {
                        sp.prefHeightProperty().bind(lobbyBoxVBox.heightProperty().multiply(0.15));
                        sp.prefWidthProperty().bind(lobbyBoxVBox.widthProperty().subtract(20));
                    }
                    lobbyBoxVBox.getChildren().add(lobbyBoxNode);
                    lobbyBoxNode.setOnMouseClicked(
                            _ -> {
                                Requests.send(() -> JoinLobby.requester(Client.transceiver, new Object())
                                        .request(new JoinLobby(MiniModel.getInstance().getUserID(), lv.getLobbyName())));
                            }
                    );
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("MenuController.react() failed: " + e, true);
            }
        });
    }

    /**
     * Shows the options for creating a new lobby.
     * This method creates and displays a pane with options for creating a new lobby,
     * including level selection and number of players.
     */
    private void showNewLobbyOptions() {
        if (newLobbyOptionsPane == null) {
            createNewLobbyOptionsPane();
        }

        Platform.runLater(() -> {
            newLobbyOptionsPane.setVisible(true);
            newLobbyOptionsPane.toFront();
            parent.layout();

            newLobbyOptionsPane.setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(300), newLobbyOptionsPane);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
    }

    /**
     * Creates the pane for new lobby options.
     * This method initializes the pane with controls for creating a new lobby,
     * including level selection, number of players, and buttons for confirmation and cancellation.
     */
    private void createNewLobbyOptionsPane() {
        newLobbyOptionsPane = new StackPane();
        newLobbyOptionsPane.getStyleClass().add("gt-scrim");

        StackPane.setAlignment(newLobbyOptionsPane, Pos.CENTER);

        newLobbyOptionsPane.setPrefSize(Double.MAX_VALUE, Double.MAX_VALUE);
        newLobbyOptionsPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // A fixed size against the design canvas, like everything else on this screen. It used to
        // be bound to a fraction of the window, which is what made the font sizes a calculation.
        newLobbyOptionsVBox = Dialogs.panel(DIALOG_WIDTH);

        // Create a title label with a drop shadow effect
        Label titleLabel = new Label(I18n.get("menu.createLobby"));
        titleLabel.getStyleClass().add("gt-heading");
        titleLabel.setEffect(new DropShadow());


        // ComboBox for level selection
        ComboBox<String> levelCombo = new ComboBox<>();
        levelCombo.getItems().addAll("Learning", "Second");
        levelCombo.setValue("Learning");
        levelCombo.setPromptText(I18n.get("menu.selectLevel"));
        levelCombo.getStyleClass().add("gt-combo");
        levelCombo.setPrefWidth(CONTROL_WIDTH);

        // ComboBox for number of players
        ComboBox<Integer> playersCombo = new ComboBox<>();
        playersCombo.getItems().addAll(2, 3, 4);
        playersCombo.setValue(4);
        playersCombo.setPromptText(I18n.get("menu.numberOfPlayers"));
        playersCombo.getStyleClass().add("gt-combo");
        playersCombo.setPrefWidth(CONTROL_WIDTH);

        // Buttons box to hold the confirm and cancel buttons
        HBox buttonsBox = new HBox(15);
        buttonsBox.setAlignment(Pos.CENTER);

        // Create confirm button
        Button confirmButton = new Button(I18n.get("common.create"));
        confirmButton.getStyleClass().add("gt-button-confirm");
        confirmButton.setOnAction(_ -> {
            String selectedLevel = levelCombo.getValue();
            int level = selectedLevel.equals("Learning") ? 1 : 2;
            Integer selectedPlayers = playersCombo.getValue();
            Requests.send(() -> CreateLobby.requester(Client.transceiver, new Object()).request(new CreateLobby(MiniModel.getInstance().getUserID(), selectedPlayers, level)));
        });

        // Create cancel button
        Button cancelButton = new Button(I18n.get("common.cancel"));
        cancelButton.getStyleClass().add("gt-button-danger");
        cancelButton.setOnAction(_ -> hideNewLobbyOptions());

        buttonsBox.getChildren().addAll(confirmButton, cancelButton);

        // Add all components to the VBox
        newLobbyOptionsVBox.getChildren().addAll(titleLabel,
                label(I18n.get("menu.levelLabel")),
                levelCombo,
                label(I18n.get("common.numberOfPlayers")),
                playersCombo,
                buttonsBox);

        newLobbyOptionsPane.getChildren().add(newLobbyOptionsVBox);
        StackPane.setAlignment(newLobbyOptionsVBox, Pos.CENTER);

        // Add the new lobby options pane to the parent StackPane
        parent.getChildren().add(newLobbyOptionsPane);
        newLobbyOptionsPane.setVisible(false);

        // Force the layout to update and bring the new pane to the front
        Platform.runLater(() -> {
            newLobbyOptionsPane.toFront();
            parent.layout();
        });

    }

    /** A label on the dialog, dressed by the stylesheet rather than by a computed font size. */
    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("gt-label");
        return label;
    }


    /**
     * Hides the new lobby options pane with a fade-out transition.
     * This method is called when the user cancels the creation of a new lobby.
     */
    private void hideNewLobbyOptions() {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), newLobbyOptionsPane);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(_ -> newLobbyOptionsPane.setVisible(false));
        fadeOut.play();
    }
}
