package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.CliCommand;
import it.polimi.ingsw.utils.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.nio.file.Path;
import java.util.Optional;

/**
 * The settings row that installs, or removes, the command that opens the game in a terminal.
 * <p>
 * On a game that is not installed the row is absent rather than disabled: a control nobody can
 * ever act on is noise, and it would also change the settings panel that the preview photographs.
 *
 * @author Daniele Toniolo
 */
public final class CliCommandRow {
    private CliCommandRow() {
    }

    /**
     * Builds the row, when there is anything for it to do.
     *
     * @param name  how the settings panel labels a setting, so this one is labelled like the rest
     * @return the row, or empty when the game is not running from an app image
     */
    public static Optional<HBox> build(java.util.function.Function<String, Label> name) {
        if (!CliCommand.isSupported()) {
            return Optional.empty();
        }
        HBox row = new HBox(12, name.apply(I18n.get("cli.label")));
        row.setAlignment(Pos.CENTER_LEFT);
        fill(row);
        return Optional.of(row);
    }

    /** Puts the right control in the row for what is currently on disk. */
    private static void fill(HBox row) {
        while (row.getChildren().size() > 1) {
            row.getChildren().remove(1);
        }
        Optional<Path> installed = CliCommand.installedAt();
        if (installed.isPresent()) {
            Label where = new Label(I18n.get("cli.installedAt", installed.get().getParent()));
            where.getStyleClass().add("gt-label-dim");
            Button remove = new Button(I18n.get("cli.uninstall"));
            remove.getStyleClass().addAll("gt-outline", "gt-button-compact");
            remove.setOnAction(_ -> {
                report(CliCommand.uninstall());
                fill(row);
            });
            row.getChildren().addAll(where, remove);
        } else {
            Button install = new Button(I18n.get("cli.install"));
            install.getStyleClass().addAll("gt-button", "gt-button-compact");
            install.setOnAction(_ -> {
                CliCommand.rememberAsked();
                report(CliCommand.install());
                fill(row);
            });
            row.getChildren().add(install);
        }
    }

    /**
     * Turns what happened into a sentence on screen.
     *
     * @param result what {@link CliCommand} came back with
     */
    public static void report(CliCommand.Result result) {
        switch (result) {
            case CliCommand.Result.Installed installed -> {
                MessageController.showInfoMessage(I18n.get("cli.installed", installed.file().getFileName()));
                if (!installed.profileHint().isEmpty()) {
                    MessageController.showInfoMessage(I18n.get("cli.pathHint",
                            installed.file().getParent(), installed.profileHint()));
                }
            }
            case CliCommand.Result.Repointed repointed ->
                    MessageController.showInfoMessage(I18n.get("cli.repointed", repointed.file().getFileName()));
            case CliCommand.Result.Removed removed ->
                    MessageController.showInfoMessage(I18n.get("cli.removed", removed.file().getFileName()));
            case CliCommand.Result.Failed failed ->
                    MessageController.showErrorMessage(I18n.get(failed.messageKey(), failed.detail()));
        }
    }
}
