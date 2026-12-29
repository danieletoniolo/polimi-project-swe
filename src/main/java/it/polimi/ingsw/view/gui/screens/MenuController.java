package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.lobby.clientToServer.CreateLobby;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;

/**
 * The games that can be joined, and starting one of your own.
 */
public class MenuController implements MiniModelObserver, Initializable {
    private static final double DIALOG_WIDTH = 600;

    @FXML private StackPane parent;
    @FXML private Group resizeGroup;
    @FXML private Button createLobbyButton;
    @FXML private Button backButton;
    @FXML private ScrollPane lobbyBoxScrollPane;
    @FXML private VBox lobbyBoxVBox;
    @FXML private Label nobody;

    private final MiniModel mm = MiniModel.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.DOCK);
        Scaling.attach(parent, resizeGroup);
        createLobbyButton.setOnAction(_ -> askForGame());
        backButton.setOnAction(_ -> {
            backButton.setDisable(true);
            GuiManager.backToStart();
        });
    }

    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            try {
                lobbyBoxVBox.getChildren().clear();
                for (LobbyView lobby : mm.getLobbiesView()) {
                    Node row = Nodes.of(lobby);
                    row.setOnMouseClicked(_ -> Requests.send(() -> JoinLobby.requester(Client.transceiver, new Object())
                            .request(new JoinLobby(mm.getUserID(), lobby.getLobbyName()))));
                    lobbyBoxVBox.getChildren().add(row);
                }
                boolean empty = lobbyBoxVBox.getChildren().isEmpty();
                nobody.setVisible(empty);
                lobbyBoxScrollPane.setVisible(!empty);
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("MenuController.react() failed: " + e, true);
            }
        });
    }

    /** What a new game is made of: two questions with a handful of answers, all of them in sight. */
    private void askForGame() {
        Label title = new Label(I18n.get("menu.createLobby"));
        title.getStyleClass().add("gt-title-small");
        ToggleGroup level = new ToggleGroup();
        ToggleGroup seats = new ToggleGroup();

        Button create = new Button(I18n.get("common.create"));
        create.getStyleClass().add("gt-button-confirm");
        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().add("gt-outline");
        HBox buttons = new HBox(16, cancel, create);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(parent, Dialogs.panel(DIALOG_WIDTH, title,
                label(I18n.get("menu.selectLevel")),
                choices(level, List.of(LevelView.LEARNING, LevelView.SECOND), LevelView.LEARNING, LevelView::displayName, 220),
                label(I18n.get("menu.numberOfPlayers")),
                choices(seats, List.of(2, 3, 4), 4, String::valueOf, 100),
                buttons), true);
        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));
        create.setOnAction(_ -> {
            int chosen = level.getSelectedToggle().getUserData() == LevelView.LEARNING ? 1 : 2;
            int players = (Integer) seats.getSelectedToggle().getUserData();
            Requests.send(() -> CreateLobby.requester(Client.transceiver, new Object())
                    .request(new CreateLobby(mm.getUserID(), players, chosen)));
        });
    }

    private static <T> HBox choices(ToggleGroup group, List<T> answers, T first, Function<T, String> name, double width) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER);
        for (T answer : answers) {
            ToggleButton button = new ToggleButton(name.apply(answer));
            button.setUserData(answer);
            button.setToggleGroup(group);
            button.setPrefWidth(width);
            button.setSelected(answer.equals(first));
            button.getStyleClass().add("gt-outline");
            // A toggle group lets everything be deselected by clicking the selected one, and
            // there is no such thing as a game for nobody.
            button.setOnAction(_ -> button.setSelected(true));
            row.getChildren().add(button);
        }
        return row;
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("gt-label");
        return label;
    }
}
