package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * "The server is gone", said before the window closes.
 * <p>
 * The window used to switch to the menu and exit in the same instant: the player saw the game
 * vanish and never learnt why. Nothing can go on without the server, so the only way out is still
 * to close; but now the player is told, over whatever was on screen, and closes it themselves.
 *
 * @author Daniele Toniolo
 */
public final class ConnectionLostDialog {
    private ConnectionLostDialog() {
    }

    /**
     * Covers the screen with the news and a way out.
     *
     * @param parent the screen being shown when the connection went
     */
    public static void show(StackPane parent) {
        Label title = new Label(I18n.get("connect.lostTitle"));
        title.getStyleClass().add("gt-title-small");

        Label text = new Label(I18n.get("connect.lost"));
        text.getStyleClass().add("gt-label");
        text.setWrapText(true);
        text.setMaxWidth(400);

        Button close = new Button(I18n.get("connect.closeGame"));
        close.getStyleClass().add("gt-button-danger");
        close.setDefaultButton(true);
        close.setOnAction(_ -> {
            Platform.exit();
            System.exit(1);
        });

        Dialogs.show(parent, Dialogs.panel(460, title, text, close), false);
    }
}
