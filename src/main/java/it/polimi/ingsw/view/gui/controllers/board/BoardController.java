package it.polimi.ingsw.view.gui.controllers.board;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.layout.StackPane;
import javafx.scene.transform.Scale;

/**
 * The route: a lap with a place for each step, the ships on it, and in the middle whatever the
 * moment calls for.
 * <p>
 * It was the printed board, scanned. On a table that is a map, a rule sheet and a place to put the
 * hourglass; on a screen it was a picture that had to be enlarged to be read, of which one corner
 * mattered at a time. The screens say what goes in the middle with {@link #brief}.
 */
public class BoardController implements MiniModelObserver {
    @FXML private StackPane parent;

    private final StackPane middle = new StackPane();
    private final Scale fit = new Scale(1, 1);
    private Route route;
    private Briefing briefing;

    /**
     * Sets the board to draw, and draws it.
     *
     * @param boardView the board
     */
    public void setModel(BoardView boardView) {
        parent.setMinSize(0, 0);
        parent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        route = new Route(boardView);
        middle.setManaged(false);
        middle.setMouseTransparent(true);
        middle.getTransforms().add(fit);
        parent.getChildren().setAll(route, middle);
        parent.widthProperty().addListener((_, _, _) -> place());
        parent.heightProperty().addListener((_, _, _) -> place());

        boardView.registerObserver(this);
        brief(Briefing.launch(boardView.getLevel()));
        react();
    }

    private void place() {
        route.relocate(-Route.BLEED, -Route.BLEED);
        route.setWidth(parent.getWidth() + 2 * Route.BLEED);
        route.setHeight(parent.getHeight() + 2 * Route.BLEED);
        if (parent.getWidth() <= 0 || parent.getHeight() <= 0) {
            return;
        }
        Rectangle2D inside = route.track().inside();
        double by = Math.min(inside.getWidth() / Briefing.WIDTH, inside.getHeight() / Briefing.HEIGHT);
        fit.setX(by);
        fit.setY(by);
        middle.resizeRelocate(inside.getMinX() + (inside.getWidth() - Briefing.WIDTH * by) / 2,
                inside.getMinY() + (inside.getHeight() - Briefing.HEIGHT * by) / 2, Briefing.WIDTH, Briefing.HEIGHT);
    }

    /**
     * Says what the middle is about. The same subject with other numbers takes its place at once; a
     * new one fades in.
     *
     * @param next what to show
     */
    public void brief(Briefing next) {
        boolean fresh = briefing == null || !briefing.key().equals(next.key());
        briefing = next;
        route.brief(next);
        middle.getChildren().setAll(next.content());
        if (fresh) {
            FadeTransition in = new FadeTransition(Animations.OVERLAY, middle);
            in.setFromValue(0);
            in.setToValue(1);
            in.play();
        }
    }

    /** The route as it is that many seconds in, for the preview. */
    public void drawAt(double seconds) {
        route.drawAt(seconds);
    }

    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                PlayerDataView me = MiniModel.getInstance().getClientPlayer();
                route.follow(me == null ? null : me.getMarkerView());
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("BoardController.react() failed: " + e, true);
            }
        });
    }
}
