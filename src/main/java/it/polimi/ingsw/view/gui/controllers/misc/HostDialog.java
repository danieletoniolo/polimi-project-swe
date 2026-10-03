package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.LocalAddress;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

/**
 * Choosing the address to hold a game open at.
 * <p>
 * The address matters more than it looks. It is written into the stubs RMI hands every client, so
 * it has to be one the others can reach — and one this machine can reach as well, because the
 * host's own client dials the same string as everybody else.
 *
 * @author Daniele Toniolo
 */
public final class HostDialog {
    private static final double WIDTH = 520;

    /** Opening ports blocks. The interface thread must not. */
    private static final ExecutorService STARTER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gui-host");
        thread.setDaemon(true);
        return thread;
    });

    private HostDialog() {
    }

    /**
     * Asks for the address and starts a server.
     *
     * @param parent  the screen to put the dialog over
     * @param hosting run with the advertised address once the server is up, on the interface thread
     */
    public static void show(StackPane parent, Consumer<String> hosting) {
        Label title = new Label(I18n.get("host.title"));
        title.getStyleClass().add("gt-title-small");

        Label explain = new Label(I18n.get("host.addressExplain"));
        explain.getStyleClass().add("gt-label-dim");
        explain.setWrapText(true);
        explain.setMaxWidth(WIDTH - 60);

        ComboBox<String> address = new ComboBox<>();
        address.getItems().addAll(LocalAddress.candidates());
        address.setValue(LocalAddress.best());
        // Editable because only the host knows whether the others are on this network, on a
        // tunnel, or somewhere that needs a public address.
        address.setEditable(true);
        address.setPrefWidth(300);
        address.getStyleClass().add("gt-combo");
        // The drop-down is a popup outside this scene graph, so it is styled by its own class.
        address.getStylesheets().add("");
        address.setStyle("");

        HBox addressRow = new HBox(12, label(I18n.get("host.address")), address);
        addressRow.setAlignment(Pos.CENTER_LEFT);

        Label status = new Label();
        status.getStyleClass().add("gt-label-dim");
        status.setWrapText(true);
        status.setMaxWidth(WIDTH - 60);

        Button start = new Button(I18n.get("host.start"));
        start.getStyleClass().add("gt-button-confirm");

        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().addAll("gt-outline", "gt-button-compact");


        HBox buttons = new HBox(12, cancel, start);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(parent,
                Dialogs.panel(WIDTH, title, explain, addressRow, buttons, status), true);
        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));
        start.setOnAction(_ -> begin(parent, overlay, address, addressRow, start, status, hosting));
    }

    private static void begin(StackPane parent, StackPane overlay, ComboBox<String> address,
                              HBox addressRow, Button start, Label status, Consumer<String> hosting) {
        String typed = address.getEditor().getText().trim();
        String advertised = typed.isEmpty() ? LocalAddress.best() : typed;

        start.setDisable(true);
        addressRow.setDisable(true);
        status.setText(I18n.get("connect.connecting"));

        STARTER.execute(() -> {
            String failure = null;
            try {
                GameServer.start(advertised);
            } catch (ConnectionException e) {
                failure = I18n.get("host.portInUse", String.valueOf(e.getMessage()));
            } catch (IllegalStateException e) {
                failure = I18n.get("host.alreadyHosting");
            } catch (Exception e) {
                failure = I18n.get("host.failed", String.valueOf(e.getMessage()));
            }
            String reason = failure;
            Platform.runLater(() -> {
                if (reason == null) {
                    Dialogs.dismiss(parent, overlay);
                    hosting.accept(advertised);
                } else {
                    // Nothing irreversible happened, so it is worth another go.
                    start.setDisable(false);
                    addressRow.setDisable(false);
                    status.setText(reason);
                }
            });
        });
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("gt-label");
        return label;
    }

}
