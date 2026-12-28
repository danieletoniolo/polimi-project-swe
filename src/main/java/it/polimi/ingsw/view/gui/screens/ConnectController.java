package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.CliCommandDialog;
import it.polimi.ingsw.view.gui.controllers.misc.HostDialog;
import it.polimi.ingsw.view.gui.controllers.misc.JoinDialog;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.time.Duration;
import java.util.ResourceBundle;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/**
 * The first screen: where do you want to play.
 * <p>
 * This question used to be asked in a terminal before the window existed, which is why a packaged
 * app could not be opened by double-clicking it at all. It belongs here, where a game asks it.
 *
 * @author Daniele Toniolo
 */
public class ConnectController implements MiniModelObserver, Initializable {
    /** Long enough for a server across a slow link, short enough not to look like a hang. */
    private static final Duration HANDSHAKE = Duration.ofSeconds(10);

    /** Dialling blocks; the interface thread must not. One at a time, and never on the FX thread. */
    private static final ExecutorService DIALLER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gui-connect");
        thread.setDaemon(true);
        return thread;
    });

    @FXML private StackPane parent;
    @FXML private VBox connectBox;

    /** Everything drawn against the design canvas, scaled as one piece. */
    @FXML private javafx.scene.Group resizeGroup;
    @FXML private VBox panel;
    @FXML private ImageView titleImage;
    @FXML private TextField addressField;
    @FXML private HBox transportRow;
    @FXML private ToggleButton tcpButton;
    @FXML private ToggleButton rmiButton;
    @FXML private HBox actions;
    @FXML private Button joinButton;
    @FXML private HBox friends;
    @FXML private Button hostButton;
    @FXML private Button invitedButton;
    @FXML private Label status;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.TITLE);

        // One way of scaling, the same as every other screen.
        Scaling.attach(parent, resizeGroup);

        // What worked last time is the best guess for this time.
        addressField.setText(ClientBoot.lastAddress());
        boolean rmi = ClientBoot.lastTransport() == ClientBoot.Transport.RMI;
        rmiButton.setSelected(rmi);
        tcpButton.setSelected(!rmi);
        // A toggle group lets everything be deselected by clicking the selected one; here that
        // would leave no transport at all.
        tcpButton.setOnAction(_ -> tcpButton.setSelected(true));
        rmiButton.setOnAction(_ -> rmiButton.setSelected(true));

        joinButton.setOnAction(_ -> dial(addressField.getText().trim(), chosenTransport()));
        addressField.setOnAction(_ -> dial(addressField.getText().trim(), chosenTransport()));

        // Hosting is once per run and there is no way to stop a server, so once this game is
        // holding one the offer is taken away rather than left there to fail.
        hostButton.setOnAction(_ -> HostDialog.show(parent, advertised -> {
            hostButton.setVisible(false);
            hostButton.setManaged(false);
            addressField.setText(advertised);
            // The host dials the address it advertised, not loopback: that string is baked into
            // the stubs RMI hands out, this client's included.
            dial(advertised, chosenTransport());
        }));

        // From a friend on another network, whose machine has no address this one could dial.
        invitedButton.setOnAction(_ -> JoinDialog.show(parent, GuiManager::showLogin));

        // Asked once, on the first launch of an installed game, and never again.
        Platform.runLater(() -> CliCommandDialog.showIfDue(parent));
    }

    private ClientBoot.Transport chosenTransport() {
        return rmiButton.isSelected() ? ClientBoot.Transport.RMI : ClientBoot.Transport.TCP;
    }

    private void dial(String address, ClientBoot.Transport transport) {
        if (address.isEmpty()) {
            status.setText(I18n.get("connect.noAddress"));
            return;
        }
        busy(true);
        status.setText(I18n.get("connect.connecting"));
        DIALLER.execute(() -> {
            String failure = ClientBoot.dial(transport, address, HANDSHAKE);
            Platform.runLater(() -> {
                if (failure == null) {
                    ClientBoot.remember(address, transport);
                    GuiManager.showLogin();
                } else {
                    busy(false);
                    status.setText(failure);
                }
            });
        });
    }

    private void busy(boolean dialling) {
        friends.setDisable(dialling);
        addressField.setDisable(dialling);
        transportRow.setDisable(dialling);
        actions.setDisable(dialling);
    }

    @Override
    public void react() {
    }
}
