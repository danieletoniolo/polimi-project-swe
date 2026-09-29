package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;

import java.util.Locale;
import java.util.Optional;

/**
 * The settings panel, and the cog that opens it.
 * <p>
 * The game had nowhere to change anything: no options, no way to turn the sound off, nothing.
 * It is a panel over the current screen rather than a screen of its own, because it has to be
 * reachable in the middle of a flight — navigating away would abandon the game.
 * <p>
 * The cog is attached to each screen as it opens, which is why no layout file mentions it: a
 * screen added later gets it without being asked.
 *
 * @author Daniele Toniolo
 */
public final class Options {
    /** How wide the panel is, at the size the screens are drawn for. */
    private static final double PANEL_WIDTH = 420;

    /** The width every setting's name gets, so the controls beside them line up. */
    private static final double LABEL_WIDTH = 90;

    /** Set when the language changes, so the panel survives the screen being loaded again. */
    private static boolean reopen;

    private Options() {
    }

    /**
     * Puts the cog in the top right corner of a screen.
     *
     * @param root the screen's root
     */
    public static void attachTo(StackPane root) {
        Button cog = new Button();
        cog.setGraphic(gear(11, Color.web("#E8EAF6")));
        cog.getStyleClass().add("gt-gear");
        cog.setFocusTraversable(false);
        cog.setOnAction(_ -> show(root));

        root.getChildren().add(cog);
        if (reopen) {
            // The language changed a moment ago and the screen was rebuilt underneath the panel.
            reopen = false;
            show(root);
        }
        StackPane.setAlignment(cog, Pos.TOP_RIGHT);
        StackPane.setMargin(cog, new javafx.geometry.Insets(10, 14, 0, 0));
        cog.toFront();
    }

    /**
     * Opens the panel over a screen.
     *
     * @param parent the screen's root, which the panel covers
     */
    public static void show(StackPane parent) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("gt-scrim");

        VBox panel = new VBox(18);
        panel.getStyleClass().add("gt-dialog");
        panel.setAlignment(Pos.CENTER);
        panel.setMaxWidth(PANEL_WIDTH);
        panel.setMaxHeight(VBox.USE_PREF_SIZE);

        Label title = new Label(I18n.get("options.title"));
        title.getStyleClass().add("gt-title-small");

        CheckBox sound = new CheckBox();
        sound.getStyleClass().add("gt-toggle");
        sound.setSelected(Sounds.isEnabled());
        HBox soundRow = new HBox(12, name(I18n.get("options.sound")), sound);
        soundRow.setAlignment(Pos.CENTER_LEFT);

        Slider volume = new Slider(0, 1, Sounds.getVolume());
        volume.getStyleClass().add("gt-slider");
        HBox.setHgrow(volume, Priority.ALWAYS);

        Label reading = new Label(percent(Sounds.getVolume()));
        reading.getStyleClass().add("gt-label-dim");
        reading.setMinWidth(50);

        HBox volumeRow = new HBox(12, name(I18n.get("options.volume")), volume, reading);
        volumeRow.setAlignment(Pos.CENTER_LEFT);

        volume.valueProperty().addListener((_, _, value) -> {
            Sounds.setVolume(value.doubleValue());
            reading.setText(percent(value.doubleValue()));
        });
        // Dragging the slider says nothing on its own, so let go of it and hear where you left it.
        volume.setOnMouseReleased(_ -> Sounds.play(Sound.TILE_PICKED));

        sound.selectedProperty().addListener((_, _, on) -> {
            Sounds.setEnabled(on);
            volumeRow.setDisable(!on);
            if (on) {
                Sounds.play(Sound.TILE_PICKED);
            }
        });
        volumeRow.setDisable(!Sounds.isEnabled());

        HBox languageRow = new HBox(8, name(I18n.get("options.language")));
        languageRow.setAlignment(Pos.CENTER_LEFT);
        for (Locale choice : I18n.supported()) {
            Button pick = new Button(displayName(choice));
            pick.getStyleClass().addAll(choice.equals(I18n.getLocale()) ? "gt-button" : "gt-outline",
                    "gt-button-compact");
            pick.setOnAction(_ -> {
                // The panel is put away first: the screen underneath is about to be loaded again
                // in the new language, and it takes the old panel with it.
                reopen = true;
                dismiss(parent, overlay);
                I18n.chooseLocale(choice);
            });
            languageRow.getChildren().add(pick);
        }

        // Only on an installed game: without an app image there is nothing to point a command at.
        Optional<HBox> terminalRow = CliCommandRow.build(Options::name);

        Button close = new Button(I18n.get("common.close"));
        close.setPrefWidth(160);
        close.getStyleClass().add("gt-button-confirm");
        close.setOnAction(_ -> dismiss(parent, overlay));

        panel.getChildren().addAll(title, soundRow, volumeRow, languageRow);
        terminalRow.ifPresent(panel.getChildren()::add);
        panel.getChildren().add(close);
        overlay.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);

        // Anywhere outside the panel, or escape, puts it away.
        overlay.setOnMouseClicked(event -> {
            if (event.getTarget() == overlay) {
                dismiss(parent, overlay);
            }
        });
        overlay.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                dismiss(parent, overlay);
            }
        });

        parent.getChildren().add(overlay);
        overlay.toFront();
        overlay.setOpacity(0);
        overlay.requestFocus();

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

    /** A language under its own name, so someone looking for Italian reads "Italiano". */
    private static String displayName(Locale locale) {
        String name = locale.getDisplayLanguage(locale);
        return name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    /** A setting's name, at the width they all share so the controls beside them line up. */
    static Label name(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("gt-label");
        label.setMinWidth(LABEL_WIDTH);
        return label;
    }

    private static String percent(double value) {
        return Math.round(value * 100) + "%";
    }

    /**
     * Draws a cog.
     * <p>
     * The obvious way is the ⚙ character, but whether that renders at all depends on the fonts
     * the machine happens to have. A path always draws, and stays sharp at any size.
     *
     * @param radius how big across the teeth
     * @param colour what to fill it with
     * @return the cog
     */
    private static SVGPath gear(double radius, Color colour) {
        int teeth = 8;
        double step = 360.0 / teeth;
        double inner = radius * 0.72;
        double toothHalf = step * 0.31;
        double gapHalf = step * 0.5 - toothHalf;

        StringBuilder path = new StringBuilder();
        for (int i = 0; i < teeth; i++) {
            double centre = i * step;
            point(path, i == 0 ? 'M' : 'L', inner, centre - toothHalf - gapHalf, radius);
            point(path, 'L', radius, centre - toothHalf, radius);
            point(path, 'L', radius, centre + toothHalf, radius);
            point(path, 'L', inner, centre + toothHalf + gapHalf, radius);
        }
        path.append('Z');

        // The hole, as two half circles. Even-odd fill makes it a hole rather than a second disc.
        double hole = radius * 0.34;
        // Locale.ROOT, or an Italian machine writes "18,32" and the path parser gives up silently.
        path.append(String.format(Locale.ROOT,
                "M %.2f %.2f A %.2f %.2f 0 1 0 %.2f %.2f A %.2f %.2f 0 1 0 %.2f %.2f Z",
                radius - hole, radius, hole, hole, radius + hole, radius, hole, hole, radius - hole, radius));

        SVGPath cog = new SVGPath();
        cog.setContent(path.toString());
        cog.setFillRule(FillRule.EVEN_ODD);
        cog.setFill(colour);
        return cog;
    }

    private static void point(StringBuilder path, char command, double distance, double degrees, double centre) {
        double radians = Math.toRadians(degrees);
        path.append(String.format(Locale.ROOT, "%c %.2f %.2f ",
                command, centre + distance * Math.cos(radians), centre + distance * Math.sin(radians)));
    }
}
