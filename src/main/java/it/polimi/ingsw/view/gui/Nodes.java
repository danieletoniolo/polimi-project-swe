package it.polimi.ingsw.view.gui;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.controllers.board.BoardController;
import it.polimi.ingsw.view.gui.controllers.cards.CardController;
import it.polimi.ingsw.view.gui.controllers.components.ComponentController;
import it.polimi.ingsw.view.gui.controllers.deck.DeckController;
import it.polimi.ingsw.view.gui.controllers.misc.LobbyBoxController;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerMarkerController;
import it.polimi.ingsw.view.gui.controllers.misc.TimerCountdownController;
import it.polimi.ingsw.view.gui.controllers.misc.ViewablePileController;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.components.ViewablePileView;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.miniModel.timer.TimerView;
import it.polimi.ingsw.utils.I18n;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import org.javatuples.Pair;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The scene node that shows a piece of the mini model.
 * <p>
 * Each of these used to be a {@code getNode()} on the model object itself, which is why fourteen
 * of the forty-seven classes the terminal interface also compiles against imported JavaFX — and
 * several imported the window's own controllers. The terminal never called any of them.
 * <p>
 * A model object keeps the same node for its lifetime, as it did before: nodes are cached by
 * identity, not by equality, because two distinct tiles that happen to be equal are still two
 * tiles on the screen.
 *
 * @author Daniele Toniolo
 */
public final class Nodes {
    // Synchronised, unlike the per-object fields this replaces: those could never collide
    // with each other, whereas one shared map can.
    private static final Map<Object, Object> CACHE =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private Nodes() {
    }

    /** @param board the board to draw @return its node and controller */
    public static Pair<Node, BoardController> of(BoardView board) {
        return load(board, board.getLevel() == LevelView.LEARNING
                        ? "/fxml/board/learningBoard.fxml" : "/fxml/board/secondBoard.fxml",
                (BoardController controller) -> controller.setModel(board));
    }

    /** @param ship the ship to draw @return its node and controller */
    public static Pair<Node, SpaceShipController> of(SpaceShipView ship) {
        return load(ship, ship.getLevel() == LevelView.SECOND
                        ? "/fxml/ship/secondShip.fxml" : "/fxml/ship/learningShip.fxml",
                (SpaceShipController controller) -> controller.setModel(ship));
    }

    /** @param card the card to draw @return its node and controller */
    public static Pair<Node, CardController> of(CardView card) {
        return load(card, "/fxml/cards/card.fxml", (CardController c) -> c.setModel(card));
    }

    /** @param deck the deck to draw @return its node and controller */
    public static Pair<Node, DeckController> of(DeckView deck) {
        return load(deck, "/fxml/cards/deck.fxml", (DeckController c) -> c.setModel(deck));
    }

    /** @param battery the battery to draw @return its node and controller */
    public static Pair<Node, ComponentController> of(BatteryView battery) {
        return load(battery, "/fxml/components/battery.fxml", (ComponentController c) -> c.setModel(battery));
    }

    /** @param cabin the cabin to draw @return its node and controller */
    public static Pair<Node, ComponentController> of(CabinView cabin) {
        return load(cabin, "/fxml/components/cabin.fxml", (ComponentController c) -> c.setModel(cabin));
    }

    /** @param storage the storage to draw @return its node and controller */
    public static Pair<Node, ComponentController> of(StorageView storage) {
        return load(storage, "/fxml/components/storage.fxml", (ComponentController c) -> c.setModel(storage));
    }

    /**
     * A tile, drawn as what it is. The ship and anything that walks its grid only know they hold
     * a tile; a battery or a cabin drawn as a plain one has no charges or crew on it, and since
     * the first drawing is the one kept, that used to depend on who happened to ask first.
     *
     * @param component the tile to draw @return its node and controller
     */
    public static Pair<Node, ComponentController> of(ComponentView component) {
        return switch (component) {
            case BatteryView battery -> of(battery);
            case CabinView cabin -> of(cabin);
            case StorageView storage -> of(storage);
            default -> load(component, "/fxml/components/component.fxml", (ComponentController c) -> c.setModel(component));
        };
    }

    /** @param pile the pile to draw @return its node and controller */
    public static Pair<Node, ViewablePileController> of(ViewablePileView pile) {
        return load(pile, "/fxml/misc/viewablePile.fxml", (ViewablePileController c) -> c.setModel(pile));
    }

    /** @param timer the timer to draw @return its node and controller */
    public static Pair<Node, TimerCountdownController> of(TimerView timer) {
        return load(timer, "/fxml/misc/timerCountdown.fxml", (TimerCountdownController c) -> c.setModel(timer));
    }

    /** @param lobby the lobby row to draw @return its node */
    public static Node of(LobbyView lobby) {
        Pair<Node, LobbyBoxController> pair =
                load(lobby, "/fxml/misc/lobbyBox.fxml", (LobbyBoxController c) -> c.setModel(lobby));
        return pair == null ? null : pair.getValue0();
    }

    /** @param marker the marker to draw @return its node */
    public static Node of(MarkerView marker) {
        Pair<Node, PlayerMarkerController> pair =
                load(marker, "/fxml/misc/playerMarker.fxml", (PlayerMarkerController c) -> c.setModel(marker));
        return pair == null ? null : pair.getValue0();
    }

    @SuppressWarnings("unchecked")
    private static <C> Pair<Node, C> load(Object model, String fxml, Consumer<C> wire) {
        Object cached = CACHE.get(model);
        if (cached != null) {
            return (Pair<Node, C>) cached;
        }
        try {
            FXMLLoader loader = new FXMLLoader(Nodes.class.getResource(fxml), I18n.bundle());
            Parent root = loader.load();
            C controller = loader.getController();
            wire.accept(controller);
            Pair<Node, C> pair = new Pair<>(root, controller);
            CACHE.put(model, pair);
            return pair;
        } catch (Exception e) {
            Logger.getInstance().logError("Could not load " + fxml + ": " + e, true);
            return null;
        }
    }

    /**
     * Forgets every node built so far.
     * <p>
     * A node has one parent, and this hands the same one to whoever asks for a given model object
     * — which is right while a game shows one screen at a time, and wrong for the preview, where
     * eighteen screens are drawn in one run and would take the ship away from each other.
     */
    public static void clear() {
        CACHE.clear();
    }
}
