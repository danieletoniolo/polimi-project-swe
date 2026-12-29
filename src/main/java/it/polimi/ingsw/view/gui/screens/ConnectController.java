package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.LocalAddress;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.CliCommandDialog;
import it.polimi.ingsw.view.gui.controllers.misc.JoinDialog;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * The first screen: start a game, or come into a friend's.
 * <p>
 * It used to ask where to play, with an address, two ways of getting there and a word for running
 * a server, and whoever opened the game for the first time could not tell what it wanted. Those are
 * still here, folded away: a game with friends needs none of them.
 *
 * @author Daniele Toniolo
 */
public class ConnectController implements MiniModelObserver, Initializable {
    /** Dialling blocks; the interface thread must not. One at a time, and never on the FX thread. */
    private static final ExecutorService DIALLER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gui-connect");
        thread.setDaemon(true);
        return thread;
    });

    @FXML private StackPane parent;

    /** Everything drawn against the design canvas, scaled as one piece. */
    @FXML private Group resizeGroup;
    @FXML private ImageView titleImage;
    @FXML private HBox choices;
    @FXML private Button createButton;
    @FXML private Button invitedButton;
    @FXML private ToggleButton advancedButton;
    @FXML private SVGPath advancedArrow;
    @FXML private VBox advanced;
    @FXML private TextField addressField;
    @FXML private ToggleButton tcpButton;
    @FXML private ToggleButton rmiButton;
    @FXML private Button joinButton;
    @FXML private ComboBox<String> announced;
    @FXML private Label status;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.TITLE);

        // One way of scaling, the same as every other screen.
        Scaling.attach(parent, resizeGroup);

        createButton.setOnAction(_ -> {
            String typed = announced.getEditor().getText().trim();
            String address = typed.isEmpty() ? LocalAddress.best() : typed;
            enter(() -> ClientBoot.host(address));
        });

        // From a friend on another network, whose machine has no address this one could dial.
        invitedButton.setOnAction(_ -> JoinDialog.show(parent, GuiManager::showLogin));

        advanced.visibleProperty().bind(advancedButton.selectedProperty());
        advanced.managedProperty().bind(advancedButton.selectedProperty());
        advancedArrow.rotateProperty().bind(Bindings.when(advancedButton.selectedProperty()).then(90).otherwise(0));
        // Both do not fit: the name of the game makes room.
        titleImage.fitWidthProperty().bind(Bindings.when(advancedButton.selectedProperty()).then(400).otherwise(610));
        status.managedProperty().bind(status.textProperty().isNotEmpty());

        // What worked last time is the best guess for this time.
        addressField.setText(ClientBoot.lastAddress());
        boolean rmi = ClientBoot.lastTransport() == ClientBoot.Transport.RMI;
        rmiButton.setSelected(rmi);
        tcpButton.setSelected(!rmi);
        // A toggle group lets everything be deselected by clicking the selected one; here that
        // would leave no transport at all.
        tcpButton.setOnAction(_ -> tcpButton.setSelected(true));
        rmiButton.setOnAction(_ -> rmiButton.setSelected(true));
        joinButton.setOnAction(_ -> join());
        addressField.setOnAction(_ -> join());

        // Editable because only the host knows whether the others are on this network, on a
        // tunnel, or somewhere that needs a public address. Once it has been given out it stays.
        announced.getItems().addAll(LocalAddress.candidates());
        announced.setValue(ClientBoot.hostedAt().orElseGet(LocalAddress::best));
        announced.setDisable(ClientBoot.hostedAt().isPresent());

        // Asked once, on the first launch of an installed game, and never again.
        Platform.runLater(() -> CliCommandDialog.showIfDue(parent));
    }

    private void join() {
        String address = addressField.getText().trim();
        ClientBoot.Transport transport = rmiButton.isSelected() ? ClientBoot.Transport.RMI : ClientBoot.Transport.TCP;
        if (address.isEmpty()) {
            status.setText(I18n.get("connect.noAddress"));
            return;
        }
        enter(() -> {
            String failure = ClientBoot.dial(transport, address);
            if (failure == null) {
                ClientBoot.remember(address, transport);
            }
            return failure;
        });
    }

    /** @param way what gets there, off the interface thread: it answers why not, or nothing */
    private void enter(Supplier<String> way) {
        busy(true);
        status.setText(I18n.get("connect.connecting"));
        DIALLER.execute(() -> {
            String failure = way.get();
            Platform.runLater(() -> {
                if (failure == null) {
                    GuiManager.showLogin();
                } else {
                    busy(false);
                    status.setText(failure);
                }
            });
        });
    }

    private void busy(boolean dialling) {
        choices.setDisable(dialling);
        advanced.setDisable(dialling);
    }

    @Override
    public void react() {
    }
}
