package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.Players;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

/**
 * The end of the flight: everybody on a podium as high as their purse is heavy.
 */
public class RewardController implements MiniModelObserver, Initializable {
    /** How much each place stands above the one after it. */
    private static final double STEP = 62;
    private static final double LOWEST = 182;

    /** What the purses hold at each phase of the count, and what is counted after it. */
    private static final List<String> COUNTED = List.of("reward.counted.0", "reward.counted.1", "reward.counted.2",
            "reward.counted.3", "reward.counted.4");
    private static final List<String> NEXT = List.of("reward.next.0", "reward.next.1", "reward.next.2",
            "reward.next.3", "reward.next.4");

    @FXML private StackPane parent;
    @FXML private Group resizeGroup;
    @FXML private HBox podium;
    @FXML private HBox lowerHBox;
    @FXML private Label counted;

    private final MiniModel mm = MiniModel.getInstance();

    /**
     * What the ranking has been told to go on from, and in which game: until the others have too,
     * there is nothing to press. It outlives the screen, which is made again when the language changes.
     */
    private record Agreed(SpaceShipView game, int phase) { }

    private static Agreed agreed;

    /** Who was where the last time this was drawn, so that the podium rises only when it changes. */
    private List<PlayerDataView> before = List.of();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.FLIGHT);
        Scaling.attach(parent, resizeGroup);

        showCount();
    }

    /** Says what the purses hold so far, and offers what is to be counted next. */
    private void showCount() {
        int phase = mm.getRewardPhase();
        Agreed going = new Agreed(mm.getClientPlayer().getShip(), phase);
        boolean waiting = going.equals(agreed);
        counted.setText(I18n.get(COUNTED.get(phase)));

        Button next = new Button(I18n.get(waiting ? "turn.others" : NEXT.get(phase)));
        next.getStyleClass().add("gt-button");
        next.setDisable(waiting);
        next.setOnAction(_ -> {
            agreed = going;
            showCount();
            Requests.send(() -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                    () -> { },
                    status -> {
                        agreed = null;
                        showCount();
                        MessageController.showErrorMessage(((Pota) status).errorMessage());
                    });
        });
        ActionBar.fill(lowerHBox, List.of(next));
    }

    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            try {
                List<PlayerDataView> ranking = new ArrayList<>(mm.getOtherPlayers());
                ranking.add(mm.getClientPlayer());
                ranking.sort(Comparator.comparingInt(PlayerDataView::getCoins).reversed());

                showCount();
                podium.getChildren().clear();
                boolean changed = !ranking.equals(before);
                before = ranking;
                for (int place = 0; place < ranking.size(); place++) {
                    VBox column = column(ranking.get(place), place, ranking.size());
                    // Second to the left of the winner, everybody else to the right.
                    podium.getChildren().add(place == 1 ? 0 : podium.getChildren().size(), column);
                    if (changed) {
                        // From the last place up: the winner is the one worth waiting for.
                        Animations.rise(column, ranking.size() - 1 - place);
                    }
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("RewardController.react() failed: " + e, true);
            }
        });
    }

    private static VBox column(PlayerDataView player, int place, int players) {
        boolean first = place == 0;
        Label name = new Label(player.getUsername());
        name.getStyleClass().add("gt-title-small");

        ImageView coin = new ImageView(Assets.image("/image/misc/coin.png"));
        coin.setFitWidth(40);
        coin.setPreserveRatio(true);
        Label coins = new Label(String.valueOf(player.getCoins()));
        coins.getStyleClass().add("gt-title-small");
        HBox purse = new HBox(8, coin, coins);
        purse.setAlignment(Pos.CENTER);

        Label number = new Label(I18n.get("reward.place", place + 1));
        number.getStyleClass().add("gt-title");
        VBox block = new VBox(6, number, purse);
        block.setAlignment(Pos.TOP_CENTER);
        double height = LOWEST + STEP * (players - 1 - place);
        block.setMinSize(280, height);
        block.setMaxSize(280, height);
        block.getStyleClass().add(first ? "gt-podium-first" : "gt-podium");

        VBox column = new VBox(16);
        if (player.getMarkerView() != null) {
            ImageView ship = Players.face(player.getMarkerView(), first ? 190 : 140);
            ship.getStyleClass().add("gt-lit");
            column.getChildren().add(ship);
        }
        column.getChildren().addAll(name, block);
        column.setAlignment(Pos.BOTTOM_CENTER);
        return column;
    }
}
