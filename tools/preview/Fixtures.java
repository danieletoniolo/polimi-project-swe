import it.polimi.ingsw.view.miniModel.GamePhases;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CombatZoneView;
import it.polimi.ingsw.view.miniModel.cards.MeteorSwarmView;
import it.polimi.ingsw.view.miniModel.cards.OpenSpaceView;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import it.polimi.ingsw.view.miniModel.cards.SlaversView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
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
 * The ships are legal and the tiles are real; the rest only has to be the shape of a game.
 */
final class Fixtures {
    /** Everything on the table comes out of one box, so no tile is in two places. */
    private static final Shipyard YARD = new Shipyard();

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

        // Tiles to pick from, and one in hand.
        for (int i = 0; i < 14; i++) {
            mm.getViewablePile().addComponent(YARD.draw());
        }
        client.setHand(YARD.draw());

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
        YARD.build(ship, 152 + colour.getValue(), colour.getValue() + 3);
        PlayerDataView player = new PlayerDataView(name, colour, ship);
        player.setCoins(coins);
        player.setCannonsStrength(4);
        player.setMaxPotentialCannonsStrength(6);
        player.setEnginesStrength(3);
        player.setMaxPotentialEnginesStrength(5);
        return player;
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
                slavers());
    }

    static CardView space() {
        return new OpenSpaceView(25, false, 2);
    }

    static CardView slavers() {
        return new SlaversView(0, false, 2, 6, 5, 3, 2);
    }

    static CardView swarm() {
        return new MeteorSwarmView(28, false, 2, List.of(
                new HitView(HitTypeView.SMALLMETEOR, HitDirectionView.NORTH),
                new HitView(HitTypeView.SMALLMETEOR, HitDirectionView.NORTH),
                new HitView(HitTypeView.LARGEMETEOR, HitDirectionView.WEST),
                new HitView(HitTypeView.SMALLMETEOR, HitDirectionView.WEST),
                new HitView(HitTypeView.SMALLMETEOR, HitDirectionView.WEST)));
    }

    /** Puts a card on the table, in the place of the last one put there this way. */
    static void play(CardView card) {
        DeckView deck = MiniModel.getInstance().getShuffledDeckView();
        while (deck.getDeck().size() > deck().size()) {
            deck.popCard();
        }
        deck.addCard(card);
        deck.setOnlyLast(true);
    }
}
