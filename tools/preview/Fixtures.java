import it.polimi.ingsw.view.miniModel.GamePhases;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CombatZoneView;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import it.polimi.ingsw.view.miniModel.cards.SlaversView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.ConnectorsView;
import it.polimi.ingsw.view.miniModel.components.EngineView;
import it.polimi.ingsw.view.miniModel.components.ShieldView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;

import java.util.List;

/**
 * A game in progress, built from nothing, so the screens have something to draw.
 *
 * Every screen rebuilds itself from the MiniModel, and the preview had none — so it photographed
 * titles and backdrops over empty panes, and the building screen did not load at all. A screen
 * shot with no ship, no board and no cards in it says nothing about whether the screen works.
 *
 * None of this is a game anybody could play. It only has to be the shape of one.
 */
final class Fixtures {
    /** Where a tile may sit on a second-level hull, give or take. */
    private static final int[][] HULL = {
            {5, 5}, {5, 6}, {5, 7}, {6, 4}, {6, 5}, {6, 6}, {6, 7}, {6, 8},
            {7, 4}, {7, 5}, {7, 6}, {7, 7}, {8, 4}, {8, 8}
    };

    /** Four open sides, which is the connector every tile here pretends to have. */
    private static final int[] OPEN = {1, 1, 1, 1};

    private Fixtures() {
    }

    /**
     * Fills the shared model with a flight already under way.
     */
    static void populate() {
        MiniModel mm = MiniModel.getInstance();

        mm.setUserID("preview");
        mm.setNickname("Daniele");
        mm.setGamePhase(GamePhases.CARDS.getValue());
        mm.setNumberHiddenComponents(37);
        mm.setDice(new org.javatuples.Pair<>(3, 4));

        BoardView board = new BoardView(LevelView.SECOND, 4);
        mm.setBoardView(board);

        PlayerDataView client = player("Daniele", MarkerView.RED, 7);
        mm.setClientPlayer(client);
        mm.setCurrentPlayer(client);

        mm.getOtherPlayers().add(player("Vittorio", MarkerView.BLUE, 5));
        mm.getOtherPlayers().add(player("Matteo", MarkerView.GREEN, 3));
        mm.getOtherPlayers().add(player("Lorenzo", MarkerView.YELLOW, 1));

        board.movePlayer(MarkerView.RED, 9);
        board.movePlayer(MarkerView.BLUE, 6);
        board.movePlayer(MarkerView.GREEN, 4);
        board.movePlayer(MarkerView.YELLOW, 2);

        board.getTimerView().setTotalFlips(3);
        board.getTimerView().setNumberOfFlips(2);
        board.getTimerView().setSecondsRemaining(47);
        board.getTimerView().setRunning(true);

        // Cards first: uncovering the top of an empty deck has nothing to uncover.
        for (CardView card : deck()) {
            mm.getShuffledDeckView().addCard(card);
        }
        mm.getShuffledDeckView().setOnlyLast(true);

        // The three little decks a second-level board lets you look at while you build. Cards of
        // their own: a card drawn in two places would be one node in two parents.
        for (int i = 0; i < 3; i++) {
            DeckView little = new DeckView();
            for (CardView card : deck()) {
                little.addCard(card);
            }
            little.setCovered(true);
            board.getDecksView().getValue0()[i] = little;
            board.getDecksView().getValue1()[i] = true;
        }

        // Tiles to pick from, and one in hand. Spread across the artwork, or the shot shows
        // fourteen copies of the same picture and says nothing about the screen.
        for (int i = 0; i < 14; i++) {
            mm.getViewablePile().addComponent(tile(11 * i + 3));
        }
        client.setHand(tile(142));

        mm.getLobbiesView().add(new LobbyView("Primo giro", 2, 4, LevelView.LEARNING));
        mm.getLobbiesView().add(new LobbyView("La seconda rotta", 0, 4, LevelView.SECOND));
        mm.getLobbiesView().add(new LobbyView("Partita di Vittorio", 1, 2, LevelView.SECOND));
        LobbyView current = mm.getLobbiesView().get(1);
        current.addPlayer("Daniele");
        current.addPlayer("Vittorio");
        current.addPlayer("Matteo");
        current.setPlayerStatus("Daniele", true);
        current.setPlayerStatus("Vittorio", true);
        mm.setCurrentLobby(current);
    }

    /** A player with a ship that has something on it. */
    private static PlayerDataView player(String name, MarkerView colour, int coins) {
        SpaceShipView ship = new SpaceShipView(LevelView.SECOND);
        build(ship);
        PlayerDataView player = new PlayerDataView(name, colour, ship);
        player.setCoins(coins);
        player.setCannonsStrength(4);
        player.setMaxPotentialCannonsStrength(6);
        player.setEnginesStrength(3);
        player.setMaxPotentialEnginesStrength(5);
        return player;
    }

    /** Puts a plausible spread of tiles on a hull: cabins, engines, guns, storage, batteries. */
    private static void build(SpaceShipView ship) {
        for (int i = 0; i < HULL.length; i++) {
            int row = HULL[i][0];
            int col = HULL[i][1];
            // The id picks the artwork, so they are spread out for the same reason.
            int artwork = 7 * i + 5;
            ComponentView component = switch (i % 6) {
                case 0 -> cabin(artwork);
                case 1 -> battery(artwork);
                case 2 -> storage(artwork);
                // The second of each is double: those are the ones the flight lets you choose.
                case 3 -> new CannonView(artwork, OPEN, 0, i < 6 ? 1 : 2);
                case 4 -> new EngineView(artwork, OPEN, 0, i < 6 ? 1 : 2);
                default -> new ShieldView(artwork, OPEN, 0, new boolean[]{true, true, false, false});
            };
            ship.placeComponent(component, row, col);
        }
    }

    /** A battery with two of its three charges left. */
    private static BatteryView battery(int id) {
        BatteryView battery = new BatteryView(id, OPEN, 0, 3);
        battery.setNumberOfBatteries(2);
        return battery;
    }

    private static CabinView cabin(int id) {
        CabinView cabin = new CabinView(id, OPEN, 0);
        cabin.setCrewNumber(2);
        return cabin;
    }

    private static StorageView storage(int id) {
        StorageView storage = new StorageView(id, OPEN, 0, false, 3);
        storage.addGood(GoodView.RED);
        storage.addGood(GoodView.GREEN);
        return storage;
    }

    /** A tile for the pile. Any id from 0 to 155 has artwork behind it. */
    private static ComponentView tile(int id) {
        ComponentView component = new ConnectorsView(id, OPEN, 0);
        component.setCovered(false);
        return component;
    }

    /** One card face up and two behind it. */
    private static List<CardView> deck() {
        List<HitView> hits = List.of(
                new HitView(HitTypeView.SMALLMETEOR, HitDirectionView.NORTH),
                new HitView(HitTypeView.HEAVYFIRE, HitDirectionView.WEST),
                new HitView(HitTypeView.LIGHTFIRE, HitDirectionView.SOUTH));
        return List.of(
                new CombatZoneView(15, false, 2, 3, 4, hits),
                new PlanetsView(11, false, 2, 3,
                        List.of(List.of(GoodView.RED, GoodView.YELLOW), List.of(GoodView.GREEN))),
                new SlaversView(0, false, 2, 6, 5, 3, 2));
    }
}
