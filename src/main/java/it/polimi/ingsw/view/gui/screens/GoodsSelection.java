package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.goods.ExchangeGoods;
import it.polimi.ingsw.event.game.clientToServer.goods.SwapGoods;
import it.polimi.ingsw.event.game.clientToServer.spaceship.SetPenaltyLoss;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.util.Duration;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.javatuples.Triplet;

import java.util.ArrayList;
import java.util.List;

/**
 * Choosing which goods to take, leave or give up, on the cards screen.
 * <p>
 * This was three methods and eleven fields inside a controller of more than eighteen hundred
 * lines. The fields are all one thing — what the player has picked so far — so they and the panel
 * that edits them belong together.
 *
 * @author Daniele Toniolo
 */
class GoodsSelection {
    /** The screen this panel belongs to, for the parts of it that stay there. */
    private final CardsGameController screen;

    /** Pane for selecting goods in the UI. */
    private StackPane newSelectGoodsPane;

    /** List of goods selected as penalty. */
    private final List<Integer> penaltyGoods = new ArrayList<>();

    /** List of exchanges, each as a triplet: goods to get, goods to leave, and storage ID. */
    private final List<Triplet<List<Integer>, List<Integer>, Integer>> exchanges = new ArrayList<>();

    /** List of goods to get during an exchange. */
    private final List<Integer> goodsToGet = new ArrayList<>();

    /** List of goods to leave during an exchange. */
    private final List<Integer> goodsToLeave = new ArrayList<>();

    /** ID of the storage currently being used for exchange. */
    private int storageID;

    /** List of goods currently on the card. */
    private final List<GoodView> cardGoods = new ArrayList<>();

    /** ID of the storage to swap from. */
    private int fromStorage = -1;

    /** List of goods to swap from the first storage. */
    private final ArrayList<Integer> fromList = new ArrayList<>();

    /** ID of the storage to swap with. */
    private int withStorage = -1;

    /** List of goods to swap from the second storage. */
    private final ArrayList<Integer> withList = new ArrayList<>();

    GoodsSelection(CardsGameController screen) {
        this.screen = screen;
    }

    /**
     * The goods the current card is offering.
     *
     * @return the list, which the screen fills in as cards are drawn
     */
    List<GoodView> cardGoods() {
        return cardGoods;
    }


    /**
     * Displays the UI for selecting goods from a given storage, based on the specified mode.
     * This method creates and shows the options pane for the user to interact with goods selection.
     *
     * @param storage the StorageView from which goods can be selected
     * @param mode the selection mode (determines the type of selection UI to display)
     */
    void showGoodsToSelect(StorageView storage, int mode) {
        open(storage, mode);

        Platform.runLater(() -> {
            newSelectGoodsPane.setVisible(true);
            newSelectGoodsPane.toFront();
            screen.parent.layout();

            newSelectGoodsPane.setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(300), newSelectGoodsPane);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
    }


    /**
     * Creates the options pane for selecting goods from a given storage.
     * The UI and behavior depend on the specified mode.
     *
     * @param storage the StorageView from which goods can be selected
     * @param mode the selection mode (determines the type of selection UI to display)
     */
    void open(StorageView storage, int mode) {
        newSelectGoodsPane = new StackPane();
        newSelectGoodsPane.setStyle("-fx-background-color: rgba(0, 0, 0, 0.6);");

        StackPane.setAlignment(newSelectGoodsPane, Pos.CENTER);

        newSelectGoodsPane.setPrefSize(Double.MAX_VALUE, Double.MAX_VALUE);
        newSelectGoodsPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Create a VBox to hold the new lobby options
        VBox newSelectGoodsVBox = new VBox(15);
        newSelectGoodsVBox.setAlignment(Pos.CENTER);
        newSelectGoodsVBox.setStyle("-fx-background-color: rgba(251,197,9, 0.8); " +
                "-fx-background-radius: 10; " +
                "-fx-border-color: rgb(251,197,9); " +
                "-fx-border-width: 3; " +
                "-fx-border-radius: 10; " +
                "-fx-padding: 20;");

        // Bind the size of the VBox to the main HBox
        newSelectGoodsVBox.prefWidthProperty().bind(screen.mainVBox.widthProperty().multiply(0.3));
        newSelectGoodsVBox.prefHeightProperty().bind(screen.mainVBox.heightProperty().multiply(0.5));
        newSelectGoodsVBox.minWidthProperty().bind(newSelectGoodsVBox.prefWidthProperty());
        newSelectGoodsVBox.minHeightProperty().bind(newSelectGoodsVBox.prefHeightProperty());
        newSelectGoodsVBox.maxWidthProperty().bind(newSelectGoodsVBox.prefWidthProperty());
        newSelectGoodsVBox.maxHeightProperty().bind(newSelectGoodsVBox.prefHeightProperty());


        if (mode == 0 || mode == 1) {
            // Create a title label with a drop shadow effect
            Label titleLabel = new Label("Select goods from " + (mode == 0 ? "first" : "second") + " cabin:");
            titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
            titleLabel.setEffect(new DropShadow());

            VBox goods = new VBox(15);
            for (GoodView good : storage.getGoods()) {
                if (good != null) {
                    CheckBox goodCheck = new CheckBox(good.toString());
                    goods.getChildren().add(goodCheck);
                }
            }

            goods.setMaxWidth(newSelectGoodsVBox.getMaxWidth() * 0.8);

            // Buttons box to hold the confirm and cancel buttons
            HBox buttonsBox = new HBox(15);
            buttonsBox.setAlignment(Pos.CENTER);

            // Create confirm button
            Button confirmButton = new Button("Confirm");
            confirmButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
            confirmButton.setOnMouseClicked(_ -> {
                if (mode == 0) {
                    fromStorage = storage.getID();
                    int i = 0;
                    for (Node node : goods.getChildren()) {
                        if (node instanceof CheckBox check && check.isSelected()) {
                            fromList.add(storage.getGoods()[i].getValue());
                        }
                        i++;
                    }
                    screen.setEffectStorages(1);
                } else {
                    withStorage = storage.getID();
                    int i = 0;
                    for (Node node : goods.getChildren()) {
                        if (node instanceof CheckBox check && check.isSelected()) {
                            withList.add(storage.getGoods()[i].getValue());
                        }
                        i++;
                    }

                    // The event holds these lists, and the two lines below empty them: the
                    // send has to carry its own copies now that the reply is awaited elsewhere.
                    List<Integer> from = new ArrayList<>(fromList);
                    List<Integer> with = new ArrayList<>(withList);
                    int fromId = fromStorage;
                    int withId = withStorage;
                    fromList.clear();
                    withList.clear();
                    Requests.send(
                            () -> SwapGoods.requester(Client.transceiver, new Object()).request(new SwapGoods(screen.mm.getUserID(), fromId, withId, from, with)),
                            () -> {
                                screen.resetEffects();
                                screen.resetEffects();
                            },
                            screen::error);

                }
                screen.hideOptions(newSelectGoodsPane);
            });
            // Create cancel button
            Button cancelButton = new Button("Cancel");
            cancelButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
            cancelButton.setOnAction(_ -> screen.hideOptions(newSelectGoodsPane));

            buttonsBox.getChildren().addAll(confirmButton, cancelButton);

            // Add all components to the VBox
            newSelectGoodsVBox.getChildren().addAll(titleLabel,
                    goods,
                    buttonsBox);
        }

        if (mode == 2) {
            // Create a title label with a drop shadow effect
            Label titleLabel = new Label("Select goods to DROP:");
            titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
            titleLabel.setEffect(new DropShadow());

            VBox goods = new VBox(15);
            for (GoodView good : storage.getGoods()) {
                if (good != null) {
                    CheckBox goodCheck = new CheckBox(good.toString());
                    goods.getChildren().add(goodCheck);
                }
            }

            goods.setMaxWidth(newSelectGoodsVBox.getMaxWidth() * 0.8);

            // Buttons box to hold the confirm and cancel buttons
            HBox buttonsBox = new HBox(15);
            buttonsBox.setAlignment(Pos.CENTER);

            // Create confirm button
            Button confirmButton = new Button("Drop");
            confirmButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
            confirmButton.setOnMouseClicked(_ -> {
                storageID = storage.getID();
                int i = 0;
                for (Node node : goods.getChildren()) {
                    if (node instanceof CheckBox check) {
                        if (check.isSelected()) {
                            goodsToLeave.add(i);
                        }
                        i++;
                    }
                }
            });
            confirmButton.setOnAction(_ -> {
                screen.hideOptions(newSelectGoodsPane);
                showGoodsToSelect(null, 3);
            });

            buttonsBox.getChildren().addAll(confirmButton);

            // Add all components to the VBox
            newSelectGoodsVBox.getChildren().addAll(titleLabel,
                    goods,
                    buttonsBox);
        }

        if (mode == 3) {
            // Create a title label with a drop shadow effect
            Label titleLabel = new Label("Select goods to GET:");
            titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
            titleLabel.setEffect(new DropShadow());

            VBox goods = new VBox(15);
            for (GoodView good : cardGoods) {
                if (good != null) {
                    CheckBox goodCheck = new CheckBox(good.toString());
                    goods.getChildren().add(goodCheck);
                }
            }

            goods.setMaxWidth(newSelectGoodsVBox.getMaxWidth() * 0.8);

            // Buttons box to hold the confirm and cancel buttons
            HBox buttonsBox = new HBox(15);
            buttonsBox.setAlignment(Pos.CENTER);

            // Create confirm button
            Button confirmButton = new Button("Pick");
            confirmButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
            confirmButton.setOnMouseClicked(_ -> {
                int i = 0;
                for (Node node : goods.getChildren()) {
                    if (node instanceof CheckBox check) {
                        if (check.isSelected()) {
                            goodsToGet.add(cardGoods.get(i).getValue());
                        }
                        i++;
                    }
                }

                // The triplet used to hold the live lists, which the three lines below empty.
                // It carries copies now, so what is sent is what was chosen.
                exchanges.add(new Triplet<>(new ArrayList<>(goodsToGet), new ArrayList<>(goodsToLeave), storageID));
                List<Triplet<List<Integer>, List<Integer>, Integer>> toSend = new ArrayList<>(exchanges);
                List<Integer> taken = new ArrayList<>(goodsToGet);
                exchanges.clear();
                goodsToLeave.clear();
                goodsToGet.clear();
                Requests.send(
                        () -> ExchangeGoods.requester(Client.transceiver, new Object()).request(new ExchangeGoods(screen.mm.getUserID(), toSend)),
                        () -> {
                            screen.resetEffects();
                            screen.resetHandlers();
                            List<GoodView> toRemove = new ArrayList<>();
                            for (Integer good : taken) {
                                toRemove.add(GoodView.fromValue(good));
                            }
                            cardGoods.removeAll(toRemove);
                        },
                        screen::error);
            });
            confirmButton.setOnAction(_ -> screen.hideOptions(newSelectGoodsPane));

            buttonsBox.getChildren().addAll(confirmButton);

            // Add all components to the VBox
            newSelectGoodsVBox.getChildren().addAll(titleLabel,
                    goods,
                    buttonsBox);
        }

        if (mode == 4) {
            // Create a title label with a drop shadow effect
            Label titleLabel = new Label("Select goods to GET:");
            titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
            titleLabel.setEffect(new DropShadow());

            VBox goods = new VBox(15);
            for (GoodView good : storage.getGoods()) {
                if (good != null) {
                    CheckBox goodCheck = new CheckBox(good.toString());
                    goods.getChildren().add(goodCheck);
                }
            }

            goods.setMaxWidth(newSelectGoodsVBox.getMaxWidth() * 0.8);

            // Buttons box to hold the confirm and cancel buttons
            HBox buttonsBox = new HBox(15);
            buttonsBox.setAlignment(Pos.CENTER);

            // Create confirm button
            Button confirmButton = new Button("Pick");
            confirmButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
            confirmButton.setOnMouseClicked(_ -> {
                for (Node node : goods.getChildren()) {
                    if (node instanceof CheckBox check && check.isSelected()) {
                        penaltyGoods.add(storage.getID());
                    }
                }
            });
            confirmButton.setOnAction(_ -> screen.hideOptions(newSelectGoodsPane));

            buttonsBox.getChildren().addAll(confirmButton);

            // Add all components to the VBox
            newSelectGoodsVBox.getChildren().addAll(titleLabel,
                    goods,
                    buttonsBox);
        }

        newSelectGoodsPane.getChildren().add(newSelectGoodsVBox);
        StackPane.setAlignment(newSelectGoodsVBox, Pos.CENTER);

        // Add the new lobby options pane to the screen.parent StackPane
        screen.parent.getChildren().add(newSelectGoodsPane);
        newSelectGoodsPane.setVisible(false);

        // Force the layout to update and bring the new pane to the front
        Platform.runLater(() -> {
            newSelectGoodsPane.toFront();
            screen.parent.layout();
        });

        // Update the sizes of the new lobby options controls
        Platform.runLater(() -> {
            newSelectGoodsPane.toFront();
            screen.parent.layout();
            //updateNewLobbyOptionsSizes();
        });
    }


    /**
     * Activates the button for selecting penalty goods.
     * Creates and displays the UI element that allows the user to choose goods to be penalized.
     */
    void activePenaltyGoods() {
        Button choosePenaltyGoods = new Button("Choose penalty goods");
        Button sendGoodsPenalty = new Button("Send penalty goods");

        sendGoodsPenalty.setOnMouseClicked(_ -> {
            Requests.send(
                    () -> SetPenaltyLoss.requester(Client.transceiver, new Object()).request(new SetPenaltyLoss(screen.mm.getUserID(), 0, penaltyGoods)),
                    screen.thenEndTurn(() -> {
                        screen.resetHandlers();
                        screen.resetEffects();
                    }),
                    screen::error);
        });

        choosePenaltyGoods.setOnMouseClicked(_ -> screen.setEffectStorages(4));

        screen.onScreenButtons.add(choosePenaltyGoods);
        screen.onScreenButtons.add(sendGoodsPenalty);
    }
}
