package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

/**
 * "The game is gone", and what to do about it.
 * <p>
 * The window used to exit in the same instant, and then it said why but still had nothing to offer
 * except closing. That game cannot go on, but another can start: on a bad line, with a friend at
 * the other end, trying again is all anybody wants to do.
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
        close.getStyleClass().add("gt-outline");
        close.setOnAction(_ -> {
            Platform.exit();
            System.exit(0);
        });

        Button again = new Button(I18n.get("connect.backToStart"));
        again.getStyleClass().add("gt-button-confirm");
        again.setDefaultButton(true);

        HBox buttons = new HBox(16, close, again);
        buttons.setAlignment(Pos.CENTER);
        again.setOnAction(_ -> {
            buttons.setDisable(true);
            GuiManager.backToStart();
        });

        Dialogs.show(parent, Dialogs.panel(520, title, text, buttons), false);
    }
}
