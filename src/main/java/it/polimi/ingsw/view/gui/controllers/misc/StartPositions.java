package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.javatuples.Pair;

import java.util.Optional;
import java.util.function.IntConsumer;

/**
 * Choosing where on the grid to start from.
 * <p>
 * Building and checking both end with it. Each had its own copy, and neither said which places
 * were already gone: a player found out from the refusal.
 */
public final class StartPositions {
    private static final double WIDTH = 620;

    /** The steps the four starting places are on, first place first. */
    private static final int[] LEARNING = {4, 2, 1, 0};
    private static final int[] SECOND = {6, 3, 1, 0};

    private StartPositions() {
    }

    /**
     * @param parent the screen to ask over
     * @param onPick what to do with the answer, counted from zero
     */
    public static void ask(StackPane parent, IntConsumer onPick) {
        Label title = new Label(I18n.get("validation.selectMarkerPosition"));
        title.getStyleClass().add("gt-title-small");

        HBox places = new HBox(18);
        places.setAlignment(Pos.CENTER);
        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().add("gt-outline");

        StackPane overlay = Dialogs.show(parent, Dialogs.panel(WIDTH, title, places, cancel), true);
        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));

        for (int i = 0; i < 4; i++) {
            int place = i;
            Button button = new Button(String.valueOf(i + 1));
            button.getStyleClass().addAll("gt-button", "gt-button-large");
            button.setPrefSize(108, 108);
            Optional<MarkerView> taken = at(place);
            if (taken.isPresent()) {
                button.setText(null);
                button.setGraphic(PlayerPlate.marker(taken.get(), 56));
                button.setDisable(true);
            }
            button.setOnAction(_ -> {
                Dialogs.dismiss(parent, overlay);
                onPick.accept(place);
            });
            places.getChildren().add(button);
        }
    }

    /** Whose marker is on that starting place, if anybody's. */
    private static Optional<MarkerView> at(int place) {
        var board = MiniModel.getInstance().getBoardView();
        int step = (board.getLevel() == LevelView.SECOND ? SECOND : LEARNING)[place];
        return board.getPlayerPositions().stream().filter(p -> p.getValue1() == step).map(Pair::getValue0).findFirst();
    }
}
