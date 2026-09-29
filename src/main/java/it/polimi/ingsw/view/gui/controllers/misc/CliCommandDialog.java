package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.CliCommand;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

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
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("gt-scrim");

        VBox panel = new VBox(18);
        panel.getStyleClass().add("gt-dialog");
        panel.setAlignment(Pos.CENTER);
        panel.setMaxWidth(WIDTH);
        panel.setMaxHeight(VBox.USE_PREF_SIZE);

        Label title = new Label(I18n.get("cli.firstRun.title"));
        title.getStyleClass().add("gt-title-small");

        Label body = new Label(I18n.get("cli.firstRun.body"));
        body.getStyleClass().add("gt-label");
        body.setWrapText(true);
        body.setMaxWidth(WIDTH - 60);

        Button install = new Button(I18n.get("cli.install"));
        install.getStyleClass().add("gt-button-confirm");
        install.setOnAction(_ -> {
            CliCommand.rememberAsked();
            dismiss(parent, overlay);
            CliCommandRow.report(CliCommand.install());
        });

        Button later = new Button(I18n.get("cli.later"));
        later.getStyleClass().addAll("gt-outline", "gt-button-compact");
        later.setOnAction(_ -> {
            CliCommand.rememberAsked();
            dismiss(parent, overlay);
        });

        HBox buttons = new HBox(12, later, install);
        buttons.setAlignment(Pos.CENTER);

        panel.getChildren().addAll(title, body, buttons);
        overlay.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);

        // Clicking away is an answer too, and it counts as having been asked.
        overlay.setOnMouseClicked(event -> {
            if (event.getTarget() == overlay) {
                CliCommand.rememberAsked();
                dismiss(parent, overlay);
            }
        });

        parent.getChildren().add(overlay);
        overlay.toFront();
        overlay.setOpacity(0);

        FadeTransition in = new FadeTransition(Animations.OVERLAY, overlay);
        in.setFromValue(0);
        in.setToValue(1);
        in.play();
    }

    private static void dismiss(StackPane parent, StackPane overlay) {
        FadeTransition out = new FadeTransition(Animations.OVERLAY, overlay);
        out.setFromValue(overlay.getOpacity());
        out.setToValue(0);
        out.setOnFinished(_ -> parent.getChildren().remove(overlay));
        out.play();
    }
}
