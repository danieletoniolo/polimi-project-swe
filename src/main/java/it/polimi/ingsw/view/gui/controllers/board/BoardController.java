package it.polimi.ingsw.view.gui.controllers.board;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.javatuples.Pair;

import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * The route: the board's art, and a marker for each ship on it.
 * <p>
 * It used to carry the hourglass and the little decks as well, as the cardboard does. On a table
 * that is where there is room for them; on a screen it left the timer the size of a coin and the
 * route surrounded by empty space in every phase that has neither. The building screen, the only
 * one that needs them, lays them out itself.
 */
public class BoardController implements MiniModelObserver, Initializable {
    @FXML private StackPane parent;

    @FXML private Group boardGroup;

    @FXML private ImageView backgroundImage;

    /** One place for each step of the lap, then one for each ship still waiting to start. */
    private List<StackPane> steps;

    private BoardView boardView;

    /** Where each marker was last drawn, so a move can be animated from there. */
    private final Map<MarkerView, Integer> markerSteps = new EnumMap<>(MarkerView.class);

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        parent.setMinSize(0, 0);
        parent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        steps = new ArrayList<>(boardGroup.getChildren().stream()
                .filter(node -> node instanceof StackPane && node.getId() != null && node.getId().matches("\\d+"))
                .map(node -> (StackPane) node)
                .sorted(Comparator.comparingInt(node -> Integer.parseInt(node.getId())))
                .toList());

        // The art is what has to fit; the places are given in its coordinates and follow it.
        double width = backgroundImage.getFitWidth(), height = backgroundImage.getFitHeight();
        double left = backgroundImage.getLayoutX(), top = backgroundImage.getLayoutY();
        DoubleBinding scale = Bindings.createDoubleBinding(() -> {
            if (parent.getWidth() <= 0 || parent.getHeight() <= 0) return 1.0;
            return Math.min(parent.getWidth() / width, parent.getHeight() / height);
        }, parent.widthProperty(), parent.heightProperty());

        boardGroup.setManaged(false);
        boardGroup.translateXProperty().bind(parent.widthProperty().subtract(scale.multiply(width)).divide(2));
        boardGroup.translateYProperty().bind(parent.heightProperty().subtract(scale.multiply(height)).divide(2));

        backgroundImage.setLayoutX(0);
        backgroundImage.setLayoutY(0);
        backgroundImage.fitWidthProperty().bind(scale.multiply(width));
        backgroundImage.fitHeightProperty().bind(scale.multiply(height));

        for (StackPane step : steps) {
            double x = step.getLayoutX() - left, y = step.getLayoutY() - top;
            double w = step.getPrefWidth(), h = step.getPrefHeight();
            step.layoutXProperty().bind(scale.multiply(x));
            step.layoutYProperty().bind(scale.multiply(y));
            step.prefWidthProperty().bind(scale.multiply(w));
            step.prefHeightProperty().bind(scale.multiply(h));
        }
    }

    /**
     * Sets the board to draw, and draws it.
     *
     * @param boardView the board
     */
    public void setModel(BoardView boardView) {
        this.boardView = boardView;
        this.boardView.registerObserver(this);
        this.react();
    }

    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                steps.forEach(step -> step.getChildren().clear());

                // Everybody waits by the yard until they are somewhere on the route.
                for (int i = 0; i < boardView.getNumberOfPlayers(); i++) {
                    waiting(i).getChildren().add(Nodes.of(MarkerView.fromValue(i)));
                }

                for (Pair<MarkerView, Integer> position : boardView.getPlayerPositions()) {
                    MarkerView marker = position.getValue0();
                    int step = position.getValue1();
                    Node node = Nodes.of(marker);
                    waiting(marker.getValue()).getChildren().clear();
                    steps.get(step).getChildren().add(node);

                    // A marker is taken out of one step and added to another, so it used to
                    // appear at its destination with nothing in between.
                    Integer was = markerSteps.put(marker, step);
                    if (was != null && was != step) {
                        Animations.slideBetween(node, steps.get(was), steps.get(step));
                    }
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("BoardController.react() failed: " + e, true);
            }
        });
    }

    private StackPane waiting(int player) {
        return steps.get(steps.size() - 1 - player);
    }
}
