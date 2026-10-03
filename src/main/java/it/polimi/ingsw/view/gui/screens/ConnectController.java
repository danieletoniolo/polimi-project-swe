package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.network.exceptions.BadHostException;
import it.polimi.ingsw.network.exceptions.BadPortException;
import it.polimi.ingsw.network.exceptions.SocketCreationException;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.CliCommandDialog;
import it.polimi.ingsw.view.gui.controllers.misc.HostDialog;
import it.polimi.ingsw.view.gui.utils.Backdrop;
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
import java.util.prefs.Preferences;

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

    private static final Preferences PREFS = Preferences.userNodeForPackage(ConnectController.class);
    private static final String ADDRESS_KEY = "connect.address";
    private static final String TRANSPORT_KEY = "connect.transport";

    /** Dialling blocks; the interface thread must not. One at a time, and never on the FX thread. */
    private static final ExecutorService DIALLER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gui-connect");
        thread.setDaemon(true);
        return thread;
    });

    @FXML private StackPane parent;
    @FXML private VBox connectBox;
    @FXML private VBox panel;
    @FXML private ImageView titleImage;
    @FXML private TextField addressField;
    @FXML private HBox transportRow;
    @FXML private ToggleButton tcpButton;
    @FXML private ToggleButton rmiButton;
    @FXML private HBox actions;
    @FXML private Button joinButton;
    @FXML private Button hostButton;
    @FXML private Label status;

    private double boxWidthRatio;
    private double boxHeightRatio;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.MENU);

        boxWidthRatio = connectBox.getPrefWidth() / parent.getPrefWidth();
        boxHeightRatio = connectBox.getPrefHeight() / parent.getPrefHeight();
        connectBox.prefWidthProperty().bind(parent.widthProperty().multiply(boxWidthRatio));
        connectBox.prefHeightProperty().bind(parent.heightProperty().multiply(boxHeightRatio));
        titleImage.fitWidthProperty().bind(connectBox.widthProperty().multiply(0.8));

        // What worked last time is the best guess for this time.
        addressField.setText(PREFS.get(ADDRESS_KEY, "127.0.0.1"));
        boolean rmi = ClientBoot.Transport.RMI.name().equals(PREFS.get(TRANSPORT_KEY, null));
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
            String failure = null;
            try {
                ClientBoot.connect(transport, address);
                if (!ClientBoot.awaitUserId(HANDSHAKE)) {
                    failure = I18n.get("connect.noHandshake");
                }
            } catch (BadHostException e) {
                failure = I18n.get("connect.badHost", address);
            } catch (SocketCreationException e) {
                failure = I18n.get("connect.refused", address);
            } catch (BadPortException | IllegalStateException e) {
                failure = I18n.get("connect.rmiFailed");
            } catch (Exception e) {
                failure = I18n.get("connect.failed", String.valueOf(e.getMessage()));
            }

            String reason = failure;
            Platform.runLater(() -> {
                if (reason == null) {
                    PREFS.put(ADDRESS_KEY, address);
                    PREFS.put(TRANSPORT_KEY, transport.name());
                    GuiManager.showLogin();
                } else {
                    busy(false);
                    status.setText(reason);
                }
            });
        });
    }

    private void busy(boolean dialling) {
        addressField.setDisable(dialling);
        transportRow.setDisable(dialling);
        actions.setDisable(dialling);
    }

    @Override
    public void react() {
    }
}
