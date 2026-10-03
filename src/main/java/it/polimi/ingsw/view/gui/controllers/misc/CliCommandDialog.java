package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.CliCommand;
import it.polimi.ingsw.utils.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

/**
 * The offer, made once, to install the command that opens the game in a terminal.
 * <p>
 * It is asked at the first launch of an installed game and never again, however it was answered —
 * including by being dismissed. The same thing is always available in the settings, so saying no
 * here costs nothing.
 *
 * @author Daniele Toniolo
 */
public final class CliCommandDialog {
    private static final double WIDTH = 460;

    private CliCommandDialog() {
    }

    /**
     * Shows the offer, if there is anything to offer and it has not been made before.
     *
     * @param parent the screen to put it over
     */
    public static void showIfDue(StackPane parent) {
        if (!CliCommand.isSupported() || CliCommand.alreadyAsked()) {
            return;
        }
        show(parent);
    }

    /**
     * Shows the offer.
     *
     * @param parent the screen to put it over
     */
    public static void show(StackPane parent) {
        Label title = new Label(I18n.get("cli.firstRun.title"));
        title.getStyleClass().add("gt-title-small");

        Label body = new Label(I18n.get("cli.firstRun.body"));
        body.getStyleClass().add("gt-label");
        body.setWrapText(true);
        body.setMaxWidth(WIDTH - 60);

        Button install = new Button(I18n.get("cli.install"));
        install.getStyleClass().add("gt-button-confirm");

        Button later = new Button(I18n.get("cli.later"));
        later.getStyleClass().addAll("gt-outline", "gt-button-compact");

        HBox buttons = new HBox(12, later, install);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(parent, Dialogs.panel(WIDTH, title, body, buttons), true);

        install.setOnAction(_ -> {
            CliCommand.rememberAsked();
            Dialogs.dismiss(parent, overlay);
            CliCommandRow.report(CliCommand.install());
        });
        // Saying no, and clicking away, both count as having been asked.
        later.setOnAction(_ -> {
            CliCommand.rememberAsked();
            Dialogs.dismiss(parent, overlay);
        });
        overlay.setOnMouseClicked(event -> {
            if (event.getTarget() == overlay) {
                CliCommand.rememberAsked();
                Dialogs.dismiss(parent, overlay);
            }
        });
    }
}
