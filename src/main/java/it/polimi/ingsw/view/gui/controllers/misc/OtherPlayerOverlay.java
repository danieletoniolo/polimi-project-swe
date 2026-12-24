package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.gui.Nodes;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * The panel that shows another player's ship, over whatever screen asked for it.
 * <p>
 * Four screens carried their own copy of this. Three were identical to the byte; the fourth had
 * drifted and opened the panel without the fade the others use, so the same panel appeared two
 * different ways depending on which screen you were on.
 *
 * @author Daniele Toniolo
 */
public final class OtherPlayerOverlay {
    /** How long the panel takes to fade in. */
    private static final Duration FADE = Duration.millis(300);

    private OtherPlayerOverlay() {
    }

    /**
     * Builds the panel, puts it over {@code parent} and fades it in.
     *
     * @param parent  the screen's root, which the panel covers
     * @param mainBox the screen's content, which the panel is sized against
     * @param player  the player whose ship to show
     * @param onClose what to run when the player asks to go back
     * @return the panel that was added, so the caller can dismiss it later
     */
    public static StackPane show(StackPane parent, Region mainBox, PlayerDataView player, Consumer<StackPane> onClose) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("gt-scrim");
        overlay.prefWidthProperty().bind(parent.widthProperty());
        overlay.prefHeightProperty().bind(parent.heightProperty());
        overlay.maxWidthProperty().bind(parent.widthProperty());
        overlay.maxHeightProperty().bind(parent.heightProperty());

        VBox content = new VBox(15);
        content.setAlignment(Pos.CENTER);
        content.prefWidthProperty().bind(mainBox.widthProperty().multiply(0.8));
        content.prefHeightProperty().bind(mainBox.heightProperty().multiply(0.95));
        content.maxWidthProperty().bind(mainBox.widthProperty().multiply(0.8));
        content.maxHeightProperty().bind(mainBox.heightProperty().multiply(0.95));
        content.getStyleClass().add("gt-transparent");

        Label title = new Label(I18n.get("overlay.shipOf", player.getUsername()));
        title.getStyleClass().add("gt-title");
        title.setEffect(new DropShadow());

        StackPane ship = new StackPane();
        ship.prefWidthProperty().bind(mainBox.widthProperty().multiply(0.8));
        ship.prefHeightProperty().bind(mainBox.heightProperty().multiply(0.72));
        ship.getStyleClass().add("gt-transparent");
        ship.getChildren().add(Nodes.of(player.getShip()).getValue0());

        Button back = new Button(I18n.get("common.back"));
        back.setPrefSize(200, 60);
        back.getStyleClass().add("gt-button-confirm");
        back.setOnAction(_ -> onClose.accept(overlay));

        content.getChildren().addAll(title, ship, back);
        overlay.getChildren().add(content);
        StackPane.setAlignment(content, Pos.CENTER);

        parent.getChildren().add(overlay);
        overlay.setVisible(false);

        Platform.runLater(() -> {
            overlay.setVisible(true);
            overlay.toFront();
            parent.layout();
            overlay.setOpacity(0);

            FadeTransition fadeIn = new FadeTransition(FADE, overlay);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });

        return overlay;
    }
}
