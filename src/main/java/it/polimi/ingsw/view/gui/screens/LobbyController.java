package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.event.lobby.clientToServer.LeaveLobby;
import it.polimi.ingsw.event.lobby.clientToServer.PlayerReady;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.controllers.misc.InviteDialog;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.Players;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Stream;

/**
 * The room before the game: who is here, who is ready, and how many seats are still empty.
 */
public class LobbyController implements MiniModelObserver, Initializable {
    /** How long the server waits before it starts, once everybody is ready. */
    private static final int COUNTDOWN = 10;

    @FXML private StackPane parent;
    @FXML private Group resizeGroup;
    @FXML private Label lobbyNameLabel;
    @FXML private Label about;
    @FXML private HBox seats;
    @FXML private Label sameNetwork;
    @FXML private HBox lowerHBox;

    private final MiniModel mm = MiniModel.getInstance();
    private final Button ready = new Button();

    /** Whether the countdown is on: the screen is told of every change, and it starts only once. */
    private boolean starting;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.DOCK);
        Scaling.attach(parent, resizeGroup);

        Button leave = new Button(I18n.get("lobby.leave"));
        leave.getStyleClass().add("gt-button-danger");
        leave.setOnAction(_ -> Requests.send(() -> LeaveLobby.requester(Client.transceiver, new Object())
                .request(new LeaveLobby(mm.getUserID(), mm.getCurrentLobby().getLobbyName()))));

        ready.setOnAction(_ -> {
            boolean wanted = !amReady();
            Requests.send(() -> PlayerReady.requester(Client.transceiver, new Object()).request(new PlayerReady(mm.getUserID(), wanted)));
        });
        ActionBar.fill(lowerHBox, List.of(leave, ready));
        sameNetwork.visibleProperty().bind(sameNetwork.textProperty().isNotEmpty());
    }

    private boolean amReady() {
        LobbyView lobby = mm.getCurrentLobby();
        return lobby != null && Boolean.TRUE.equals(lobby.getPlayers().get(mm.getNickname()));
    }

    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            try {
                LobbyView lobby = mm.getCurrentLobby();
                if (lobby == null) {
                    return;
                }
                lobbyNameLabel.setText(lobby.title());
                about.setText(I18n.get("lobby.about", lobby.getLevel().displayName(), lobby.getNumberOfPlayers(), lobby.getMaxPlayer()));

                ready.setText(I18n.get(amReady() ? "lobby.notReady" : "lobby.ready"));
                ready.getStyleClass().setAll("button", amReady() ? "gt-outline" : "gt-button-confirm");

                boolean room = ClientBoot.isAtHome() && lobby.getNumberOfPlayers() < lobby.getMaxPlayer();
                sameNetwork.setText(room ? ClientBoot.hostedAt().filter(address -> !address.startsWith("127.")).map(address -> I18n.get("lobby.sameNetwork", address)).orElse("") : "");

                seats.getChildren().clear();
                for (Map.Entry<String, Boolean> player : lobby.getPlayers().entrySet()) {
                    seats.getChildren().add(seat(player.getKey(), player.getValue()));
                }
                while (seats.getChildren().size() < lobby.getMaxPlayer()) {
                    seats.getChildren().add(emptySeat());
                }

                if (!starting && lobby.getPlayers().values().stream().filter(is -> is).count() == lobby.getMaxPlayer()) {
                    starting = true;
                    countDown();
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("LobbyController.react() failed: " + e, true);
            }
        });
    }

    private Region seat(String name, boolean isReady) {
        VBox seat = new VBox(20);
        MarkerView marker = Stream.concat(Stream.of(mm.getClientPlayer()), mm.getOtherPlayers().stream())
                .filter(player -> player != null && name.equals(player.getUsername()))
                .map(PlayerDataView::getMarkerView).findFirst().orElse(null);
        if (marker != null) {
            Node ship = Players.face(marker, 190);
            ship.getStyleClass().add(isReady ? "gt-lit" : "gt-unlit");
            seat.getChildren().add(ship);
        }
        Label who = new Label(name);
        who.getStyleClass().add("gt-title-small");
        Label state = new Label(I18n.get(isReady ? "lobby.statusReady" : "lobby.statusNotReady"));
        state.getStyleClass().add(isReady ? "gt-ready" : "gt-label-dim");
        seat.getChildren().addAll(who, state);
        return dress(seat, isReady ? "gt-seat-ready" : "gt-seat");
    }

    private Region emptySeat() {
        Label waiting = new Label(I18n.get("lobby.emptySeat"));
        waiting.getStyleClass().add("gt-label-dim");
        VBox seat = new VBox(24, waiting);
        // Only from the machine the game is on: it is the one a friend has to reach.
        if (ClientBoot.isAtHome()) {
            Button invite = new Button(I18n.get("online.inviteButton"));
            invite.getStyleClass().add("gt-button");
            invite.setOnAction(_ -> InviteDialog.show(parent));
            seat.getChildren().add(invite);
        }
        // The place is faint, not what can be pressed in it.
        Region place = new Region();
        place.getStyleClass().add("gt-seat-empty");
        seat.setAlignment(Pos.CENTER);
        return sized(new StackPane(place, seat));
    }

    private static Region dress(VBox seat, String style) {
        seat.setAlignment(Pos.CENTER);
        seat.getStyleClass().add(style);
        return sized(seat);
    }

    private static Region sized(Region seat) {
        seat.setMinSize(300, 390);
        seat.setMaxSize(300, 390);
        return seat;
    }

    /** Everybody is ready: the last ten seconds, counted where nobody can miss them. */
    private void countDown() {
        Label caption = new Label(I18n.get("lobby.startingIn"));
        caption.getStyleClass().add("gt-title-small");
        Label number = new Label(String.valueOf(COUNTDOWN));
        number.getStyleClass().add("gt-launch");

        VBox middle = new VBox(caption, number);
        middle.setAlignment(Pos.CENTER);
        StackPane overlay = new StackPane(middle);
        overlay.getStyleClass().add("gt-scrim");
        parent.getChildren().add(overlay);

        Timeline seconds = new Timeline();
        for (int i = 1; i <= COUNTDOWN; i++) {
            int left = COUNTDOWN - i;
            seconds.getKeyFrames().add(new KeyFrame(Duration.seconds(i), _ -> {
                if (mm.getCurrentLobby() == null) {
                    // The connection went while it was counting, and with it what for.
                    seconds.stop();
                    return;
                }
                caption.setVisible(left > 0);
                number.setText(left > 0 ? String.valueOf(left) : I18n.get("lobby.go"));
                Animations.settle(number);
                Sounds.play(left > 0 ? Sound.COUNTDOWN : Sound.HORN);
            }));
        }
        seconds.play();
    }
}
