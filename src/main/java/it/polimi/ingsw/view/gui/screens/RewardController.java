package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.URL;
import java.util.ArrayList;
import java.util.ResourceBundle;

/**
 * Controller for the reward screen in the GUI.
 * Handles the display of player rankings and manages UI interactions
 * such as resizing and navigation between rankings.
 * Implements MiniModelObserver to react to model updates and Initializable
 * for JavaFX component initialization.
 */
public class RewardController implements MiniModelObserver, Initializable{

    /**
     * The root pane of the screen, used for resizing and positioning elements.
     */
    @FXML private StackPane parent;

    /**
     * The group that contains the resize handles for the screen.
     */
    @FXML private Group resizeGroup;

    /**
     * The main box that contains the player data boxes.
     */
    @FXML private StackPane mainBox;

    /**
     * The VBox that contains the player data boxes.
     */
    @FXML private VBox rankVBox;

    /**
     * The label that displays the title of the screen.
     */
    @FXML private Label titleLabel;

    /**
     * The button that allows the user to go to the next rank.
     */
    @FXML private Button nextRankButton;

    /**
     * The button that allows the user to go back to the previous rank.
     */
    private final ArrayList<PlayerDataView> allPlayers = new ArrayList<>();

    /**
     * The original width of the main VBox, used for scaling.
     */

    /**
     * The original height of the main box, used for scaling.
     */


    /**
     * Initializes the reward screen components, sets up background, resizing listeners,
     * and prepares the player ranking list and button actions.
     *
     * @param url the location used to resolve relative paths for the root object, or null if not known
     * @param resourceBundle the resources used to localize the root object, or null if not localized
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.FLIGHT);

        StackPane.setAlignment(mainBox, Pos.CENTER);

        Scaling.attach(parent, resizeGroup);


        allPlayers.add(MiniModel.getInstance().getClientPlayer());
        allPlayers.addAll(MiniModel.getInstance().getOtherPlayers());
        allPlayers.sort((p1, p2) -> Integer.compare(p2.getCoins(), p1.getCoins()));

        nextRankButton.setOnAction(_ -> {
            Requests.send(() -> EndTurn.requester(Client.transceiver, new Object())
                    .request(new EndTurn(MiniModel.getInstance().getUserID())));
        });
    }


    /**
     * Reacts to updates in the MiniModel.
     * Populates the ranking VBox with player information and their positions.
     * Called when the model notifies observers of changes.
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            int i = 0;
            rankVBox.getChildren().clear();
            allPlayers.sort((p1, p2) -> Integer.compare(p2.getCoins(), p1.getCoins()));
            //allPlayers.addAll(MiniModel.getInstance().getOtherPlayers());
            for (PlayerDataView player : allPlayers) {
                MarkerView mv = player.getMarkerView();

                // Place, marker, name, coins — read left to right, on the same dark ground as
                // the rest. It used to be one English sentence built by hand: "1st Place: Daniele
                // with 7 coins", which no dictionary pass could reach.
                HBox playerBox = new HBox(14);
                playerBox.setAlignment(Pos.CENTER_LEFT);
                playerBox.setPadding(new javafx.geometry.Insets(10, 18, 10, 18));
                playerBox.getStyleClass().add("gt-chip");

                Label place = new Label(I18n.get("reward.place", i + 1));
                place.getStyleClass().add("gt-count");
                place.setMinWidth(46);

                Label playerNameLabel = new Label(player.getUsername());
                playerNameLabel.getStyleClass().add("gt-heading");

                javafx.scene.layout.Region gap = new javafx.scene.layout.Region();
                HBox.setHgrow(gap, javafx.scene.layout.Priority.ALWAYS);

                Label coins = new Label(I18n.get("reward.coins", player.getCoins()));
                coins.getStyleClass().add("gt-label-dim");

                playerBox.getChildren().add(place);
                if (mv != null) {
                    playerBox.getChildren().add(Nodes.of(mv));
                }
                playerBox.getChildren().addAll(playerNameLabel, gap, coins);

                playerBox.prefWidthProperty().bind(rankVBox.widthProperty().subtract(20));
                rankVBox.getChildren().add(playerBox);
                i++;
            }
        });
    }
}
