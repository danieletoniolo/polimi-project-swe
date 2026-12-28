package it.polimi.ingsw.model.state;

import it.polimi.ingsw.controller.EventCallback;
import it.polimi.ingsw.controller.StateTransitionHandler;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.good.Good;
import it.polimi.ingsw.model.good.GoodType;
import it.polimi.ingsw.model.player.PlayerColor;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.spaceship.Battery;
import it.polimi.ingsw.model.spaceship.Cabin;
import it.polimi.ingsw.model.spaceship.Component;
import it.polimi.ingsw.model.spaceship.ComponentType;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import it.polimi.ingsw.model.spaceship.Storage;
import it.polimi.ingsw.model.state.exception.SynchronousStateException;
import it.polimi.ingsw.utils.GameException;
import it.polimi.ingsw.utils.Rng;
import org.javatuples.Triplet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Whole games, from the inspection of the ships to the ranking, played by people who press whatever
 * comes under their hand. Whatever they do, the game says no in words of its own or goes on: it does
 * not break, it does not stop with nobody able to move, and the ship knows what is aboard.
 */
class RandomGamesTest {
    /** Refusals in a row after which nobody is ever going to be able to move again. */
    private static final int STUCK = 60_000;
    private static final int ENDLESS = 9_000;

    private Random random;
    private State state;
    private boolean over;
    private final List<PlayerData> players = new ArrayList<>();
    /** The last things that went through, for when something has to be explained. */
    private final Deque<String> moves = new ArrayDeque<>();

    @ParameterizedTest
    @ValueSource(longs = {1, 101, 201, 301})
    @DisplayName("However it is played, a game gets to its end and its counts are right")
    void gamesEnd(long first) throws Exception {
        for (long seed = first; seed < first + 60; seed++) {
            playGame(seed);
        }
    }

    private void playGame(long seed) throws Exception {
        random = new Random(seed);
        Rng.seed(seed);
        over = false;
        players.clear();
        moves.clear();

        Level level = random.nextInt(3) == 0 ? Level.LEARNING : Level.SECOND;
        Board board = new Board(level);
        board.clearInGamePlayers();
        int howMany = 2 + random.nextInt(3);
        for (int i = 0; i < howMany; i++) {
            PlayerColor color = PlayerColor.values()[i];
            PlayerData player = new PlayerData("p" + i, new UUID(7, i).toString(), color, new SpaceShip(level, color));
            // The last of the ready made ships has the same tile twice, which no real ship can.
            Handler.cheatShip(player, random.nextInt(level == Level.LEARNING ? 2 : 3), level);
            board.setPlayer(player, i);
            players.add(player);
        }
        board.refreshInGamePlayers();

        EventCallback nobody = new EventCallback() {
            @Override
            public void trigger(Event event) {
            }

            @Override
            public void trigger(Event event, UUID targetUser) {
            }

            @Override
            public void triggerEndGame() {
                over = true;
            }
        };
        StateTransitionHandler next = new StateTransitionHandler() {
            @Override
            public void changeState(State newState) {
                state = newState;
                newState.entry();
            }
        };
        next.changeState(new ValidationState(board, nobody, next));

        int refused = 0;
        for (int done = 0; !over; ) {
            if (move(players.get(random.nextInt(howMany)), seed)) {
                refused = 0;
                done++;
            } else {
                refused++;
            }
            if (refused > STUCK || done > ENDLESS) {
                fail("game " + seed + " has stopped in " + state.getClass().getSimpleName() + " after " + moves);
            }
        }
    }

    /** One player tries one thing. */
    private boolean move(PlayerData player, long seed) {
        if (!state.players.contains(player)) {
            return false;
        }
        try {
            if (state.getCurrentPlayer() != player) {
                return false;
            }
        } catch (SynchronousStateException e) {
            // Everybody at once.
        } catch (IllegalStateException e) {
            return false;
        }
        String where = state.getClass().getSimpleName();
        String what;
        try {
            what = tryOut(player, player.getSpaceShip());
        } catch (GameException e) {
            return false;
        } catch (RuntimeException e) {
            // Only what is refused in words reaches the player; the server does not answer the rest.
            return fail("game " + seed + " broke in " + where + " after " + moves, e);
        }
        if (what == null) {
            return false;
        }
        moves.addLast(player.getUsername() + " " + what + " in " + where);
        if (moves.size() > 12) {
            moves.removeFirst();
        }

        SpaceShip ship = player.getSpaceShip();
        String after = "game " + seed + " after " + moves;
        assertEquals(total(ship, Battery.class, Battery::getEnergyNumber), ship.getEnergyNumber(), after);
        assertEquals(total(ship, Cabin.class, Cabin::getCrewNumber), ship.getCrewNumber(), after);
        assertEquals(total(ship, Storage.class, Storage::getGoodsValue), ship.getGoodsValue(), after);
        assertEquals(parts(ship, Cabin.class).stream().anyMatch(Cabin::hasBrownAlien), ship.hasBrownAlien(), after);
        assertEquals(parts(ship, Cabin.class).stream().anyMatch(Cabin::hasPurpleAlien), ship.hasPurpleAlien(), after);
        return true;
    }

    /** @return what was done, or null if there was nothing to try it on */
    private String tryOut(PlayerData player, SpaceShip ship) {
        switch (random.nextInt(18)) {
            case 0, 1, 2, 3 -> {
                state.execute(player);
                return "ends the turn";
            }
            case 4 -> {
                state.play(player);
                return "plays";
            }
            case 5 -> {
                // By choice only now and then, or no flight would last.
                if (random.nextInt(4) != 0) {
                    return null;
                }
                state.giveUp(state.givingUp(player.getUUID()));
                return "gives up";
            }
            case 6 -> {
                state.selectPlanet(player, random.nextInt(5));
                return "lands";
            }
            case 7 -> {
                state.rollDice(player);
                return "rolls the dice";
            }
            case 8 -> {
                state.setFragmentChoice(player, random.nextInt(3));
                return "keeps a fragment";
            }
            case 9 -> {
                List<Integer> battery = some(charges(ship), 1);
                state.setProtect(player, battery.isEmpty() || random.nextBoolean() ? List.of(-1) : battery);
                return "answers a hit";
            }
            case 10 -> {
                List<Integer> goods = new ArrayList<>();
                parts(ship, Storage.class).forEach(storage -> goods.addAll(Collections.nCopies(3, storage.getID())));
                state.setPenaltyLoss(player, 0, some(goods, random.nextInt(4)));
                return "gives goods up";
            }
            case 11 -> {
                state.setPenaltyLoss(player, 1, some(charges(ship), random.nextInt(5)));
                return "gives batteries up";
            }
            case 12 -> {
                List<Integer> crew = new ArrayList<>();
                parts(ship, Cabin.class).forEach(cabin -> crew.addAll(Collections.nCopies(cabin.getCrewNumber(), cabin.getID())));
                state.setPenaltyLoss(player, 2, some(crew, random.nextInt(7)));
                return "gives crew up";
            }
            case 13 -> {
                int type = random.nextInt(2);
                List<Integer> doubles = new ArrayList<>(parts(ship, Component.class).stream()
                        .filter(part -> part.getComponentType() == (type == 0 ? ComponentType.DOUBLE_ENGINE : ComponentType.DOUBLE_CANNON))
                        .map(Component::getID).toList());
                int howMany = random.nextInt(4);
                state.useExtraStrength(player, type, some(doubles, howMany), some(charges(ship), howMany));
                return "uses batteries";
            }
            case 14 -> {
                List<Triplet<List<Good>, List<Good>, Integer>> loads = new ArrayList<>();
                for (Storage storage : some(parts(ship, Storage.class), 1)) {
                    loads.add(new Triplet<>(List.of(new Good(GoodType.values()[random.nextInt(4)])), new ArrayList<>(), storage.getID()));
                }
                state.setGoodsToExchange(player, loads);
                return "loads goods";
            }
            case 15 -> {
                if (random.nextInt(6) == 0) {
                    state.manageCrewMember(player, 2, 0, -1);
                    return "fills the empty cabins";
                }
                for (Cabin cabin : some(parts(ship, Cabin.class), 1)) {
                    int who = random.nextInt(5) == 0 ? random.nextInt(3) : 0;
                    state.manageCrewMember(player, random.nextInt(6) == 0 ? 1 : 0, who, cabin.getID());
                }
                return "moves the crew";
            }
            case 16 -> {
                state.placeMarker(player, random.nextInt(4));
                return "launches";
            }
            default -> {
                state.setComponentToDestroy(player, new ArrayList<>(ship.getInvalidComponents()));
                return "takes parts off";
            }
        }
    }

    private <T> List<T> some(List<T> from, int howMany) {
        List<T> mixed = new ArrayList<>(from);
        Collections.shuffle(mixed, random);
        return new ArrayList<>(mixed.subList(0, Math.min(howMany, mixed.size())));
    }

    /** Each battery as many times as it can still be used. */
    private static List<Integer> charges(SpaceShip ship) {
        List<Integer> charges = new ArrayList<>();
        parts(ship, Battery.class).forEach(battery -> charges.addAll(Collections.nCopies(battery.getEnergyNumber(), battery.getID())));
        return charges;
    }

    private static <T extends Component> int total(SpaceShip ship, Class<T> kind, ToIntFunction<T> count) {
        return parts(ship, kind).stream().mapToInt(count).sum();
    }

    private static <T extends Component> List<T> parts(SpaceShip ship, Class<T> kind) {
        List<T> parts = new ArrayList<>();
        for (int row = 0; row < SpaceShip.getRows(); row++) {
            for (int column = 0; column < SpaceShip.getCols(); column++) {
                if (kind.isInstance(ship.getComponent(row, column))) {
                    parts.add(kind.cast(ship.getComponent(row, column)));
                }
            }
        }
        return parts;
    }
}
