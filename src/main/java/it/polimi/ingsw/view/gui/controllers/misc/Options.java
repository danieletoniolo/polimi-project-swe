package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Music;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Scaling;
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

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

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

    /** How large the cog is, at the same size. */
    private static final double COG = 44;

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

        // Laid out with everything else, level with the title and the names, whatever the size of the window.
        cog.setPrefSize(COG, COG);
        cog.relocate(Scaling.DESIGN_WIDTH - 38 - COG, 48 - COG / 2);
        Scaling.canvas(root).getChildren().add(cog);
        if (reopen) {
            // The language changed a moment ago and the screen was rebuilt underneath the panel.
            reopen = false;
            show(root);
        }
    }

    /**
     * Opens the panel over a screen.
     *
     * @param parent the screen's root, which the panel covers
     */
    public static void show(StackPane parent) {
        VBox panel = Dialogs.panel(PANEL_WIDTH);

        Label title = new Label(I18n.get("options.title"));
        title.getStyleClass().add("gt-title-small");

        // Effects and music each on a row of their own: plenty of players want one without the other.
        HBox soundRow = channel(I18n.get("options.sound"), Sounds.isEnabled(), Sounds::setEnabled,
                Sounds.getVolume(), Sounds::setVolume, () -> Sounds.play(Sound.TILE_PICKED));
        HBox musicRow = channel(I18n.get("options.music"), Music.isEnabled(), Music::setEnabled,
                Music.getVolume(), Music::setVolume, () -> { });

        HBox languageRow = new HBox(8, name(I18n.get("options.language")));
        languageRow.setAlignment(Pos.CENTER_LEFT);
        Map<Button, Locale> languages = new LinkedHashMap<>();
        for (Locale choice : I18n.supported()) {
            Button pick = new Button(displayName(choice));
            pick.getStyleClass().addAll(choice.equals(I18n.getLocale()) ? "gt-button" : "gt-outline",
                    "gt-button-compact");
            languages.put(pick, choice);
            languageRow.getChildren().add(pick);
        }

        // While hosting, the address other players need is worth having to hand mid-game.
        Optional<HBox> hostingRow = GameServer.running().map(server -> {
            // On a row of its own: next to a name there was room for half of the address.
            Label where = new Label(I18n.get("host.hostingAt", server.advertisedAddress()));
            where.getStyleClass().add("gt-label");
            where.setWrapText(true);
            HBox row = new HBox(where);
            row.setAlignment(Pos.CENTER_LEFT);
            return row;
        });

        // Only on an installed game: without an app image there is nothing to point a command at.
        Optional<HBox> terminalRow = CliCommandRow.build(Options::name);

        Button close = new Button(I18n.get("common.close"));
        close.setPrefWidth(160);
        close.getStyleClass().add("gt-button-confirm");

        panel.getChildren().addAll(title, soundRow, musicRow, languageRow);
        hostingRow.ifPresent(panel.getChildren()::add);
        terminalRow.ifPresent(panel.getChildren()::add);
        panel.getChildren().add(close);

        StackPane overlay = Dialogs.show(parent, panel, true);
        close.setOnAction(_ -> Dialogs.dismiss(parent, overlay));
        languages.forEach((pick, choice) -> pick.setOnAction(_ -> {
            // The panel is put away first: the screen underneath is about to be loaded again in
            // the new language, and it takes the old panel with it.
            reopen = true;
            Dialogs.dismiss(parent, overlay);
            I18n.chooseLocale(choice);
        }));
        overlay.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                Dialogs.dismiss(parent, overlay);
            }
        });
        overlay.requestFocus();
    }


    /**
     * One audio channel on one row: its name, its switch and its volume. The slider rests while
     * the switch is off, and letting go of it plays a sample, since dragging one makes no sound.
     */
    private static HBox channel(String label, boolean on, Consumer<Boolean> switchTo,
                                double level, DoubleConsumer setLevel, Runnable sample) {
        CheckBox toggle = new CheckBox();
        toggle.getStyleClass().add("gt-toggle");
        toggle.setSelected(on);

        Slider volume = new Slider(0, 1, level);
        volume.getStyleClass().add("gt-slider");
        HBox.setHgrow(volume, Priority.ALWAYS);

        Label reading = new Label(percent(level));
        reading.getStyleClass().add("gt-label-dim");
        reading.setMinWidth(50);

        volume.valueProperty().addListener((_, _, value) -> {
            setLevel.accept(value.doubleValue());
            reading.setText(percent(value.doubleValue()));
        });
        volume.setOnMouseReleased(_ -> sample.run());
        toggle.selectedProperty().addListener((_, _, now) -> {
            switchTo.accept(now);
            volume.setDisable(!now);
            reading.setDisable(!now);
            if (now) {
                sample.run();
            }
        });
        volume.setDisable(!on);
        reading.setDisable(!on);

        HBox row = new HBox(12, name(label), toggle, volume, reading);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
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
