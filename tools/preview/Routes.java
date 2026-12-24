import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.board.BoardController;
import it.polimi.ingsw.view.gui.controllers.board.Briefing;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import org.javatuples.Pair;

import java.util.List;
import java.util.Map;

/**
 * The route with everything it can be about, side by side at the size it has in flight.
 */
final class Routes {
    private Routes() {
    }

    static Parent all() {
        List<HitTypeView> rocks = List.of(HitTypeView.SMALLMETEOR, HitTypeView.LARGEMETEOR, HitTypeView.SMALLMETEOR, HitTypeView.SMALLMETEOR, HitTypeView.LARGEMETEOR);
        List<HitTypeView> shots = List.of(HitTypeView.LIGHTFIRE, HitTypeView.HEAVYFIRE);
        Map<MarkerView, Float> counts = Map.of(MarkerView.RED, 4f, MarkerView.BLUE, 3f, MarkerView.GREEN, 5.5f, MarkerView.YELLOW, 7f);
        Region[] routes = {
                route(starting(LevelView.SECOND), Briefing.launch(LevelView.SECOND)),
                route(starting(LevelView.LEARNING), Briefing.launch(LevelView.LEARNING)),
                route(flying(), Briefing.thrust(MarkerView.RED, 5, 7)),
                route(flying(), Briefing.days(MarkerView.RED, 3)),
                route(flying(), Briefing.duel(4, 6)),
                route(flying(), Briefing.duel(6, 6)),
                route(flying(), Briefing.duel(7.5f, 6)),
                route(flying(), Briefing.hits(rocks, HitTypeView.LARGEMETEOR, 2)),
                route(flying(), Briefing.hits(shots, null, 0)),
                route(flying(), Briefing.least("firepower", counts, "chi ne ha meno perde 4 giorni")),
                route(flying(), Briefing.worth()),
                route(flying(), Briefing.arrival(LevelView.SECOND)),
        };
        GridPane grid = new GridPane(24, 24);
        grid.setPadding(new Insets(24));
        grid.setStyle("-fx-background-color: linear-gradient(to bottom right, #6B3FA0, #10133A 60%, #1B3A8C);");
        for (int i = 0; i < routes.length; i++) {
            grid.add(routes[i], i % 4, i / 4);
        }
        return grid;
    }

    private static Region route(BoardView board, Briefing briefing) {
        Pair<Node, BoardController> route = Nodes.of(board);
        route.getValue1().brief(briefing);
        Region node = (Region) route.getValue0();
        node.setPrefSize(356, 252);
        return node;
    }

    private static BoardView starting(LevelView level) {
        BoardView board = new BoardView(level, 4);
        board.movePlayer(MarkerView.BLUE, board.startingStep(1));
        board.movePlayer(MarkerView.RED, board.startingStep(3));
        return board;
    }

    private static BoardView flying() {
        BoardView board = new BoardView(LevelView.SECOND, 4);
        board.movePlayer(MarkerView.RED, 9);
        board.movePlayer(MarkerView.BLUE, 11);
        board.movePlayer(MarkerView.GREEN, 7);
        board.movePlayer(MarkerView.YELLOW, 21);
        return board;
    }
}
