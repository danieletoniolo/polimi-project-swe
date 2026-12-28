package it.polimi.ingsw.model.state;

import it.polimi.ingsw.controller.EventCallback;
import it.polimi.ingsw.controller.StateTransitionHandler;
import it.polimi.ingsw.event.game.serverToClient.spaceship.CanProtect;
import it.polimi.ingsw.event.game.serverToClient.spaceship.ComponentDestroyed;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.model.cards.hits.*;
import it.polimi.ingsw.model.cards.MeteorSwarm;
import it.polimi.ingsw.model.game.board.*;
import it.polimi.ingsw.model.player.*;
import it.polimi.ingsw.model.spaceship.Battery;
import it.polimi.ingsw.model.spaceship.Cannon;
import it.polimi.ingsw.model.spaceship.ConnectorType;
import it.polimi.ingsw.model.spaceship.Connectors;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import com.fasterxml.jackson.core.JsonProcessingException;
import it.polimi.ingsw.model.state.exception.SynchronousStateException;
import it.polimi.ingsw.model.state.utils.MutablePair;
import org.javatuples.Pair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MeteorSwarmStateTest {
    Field fragmentsField = MeteorSwarmState.class.getDeclaredField("fragments");
    Field rolledField = MeteorSwarmState.class.getDeclaredField("diceRolled");
    MeteorSwarmState state;
    EventCallback ecb = new EventCallback() {;
        @Override
        public void trigger(Event event) {
        }

        @Override
        public void trigger(Event event, UUID targetUser) {

        }
        @Override
        public void triggerEndGame() {

        }
    };
    StateTransitionHandler th;

    MeteorSwarmStateTest() throws NoSuchFieldException {
    }

    @BeforeEach
    void setUp() throws JsonProcessingException {
        fragmentsField.setAccessible(true);
        rolledField.setAccessible(true);

        SpaceShip ship0 = new SpaceShip(Level.SECOND, PlayerColor.BLUE);
        SpaceShip ship1 = new SpaceShip(Level.SECOND, PlayerColor.RED);
        SpaceShip ship2 = new SpaceShip(Level.SECOND, PlayerColor.GREEN);
        SpaceShip ship3 = new SpaceShip(Level.SECOND, PlayerColor.YELLOW);
        PlayerData p0 = new PlayerData("p0", "123e4567-e89b-12d3-a456-426614174001", PlayerColor.BLUE, ship0);
        PlayerData p1 = new PlayerData("p1", "123e4567-e89b-12d3-a456-426614174002", PlayerColor.RED, ship1);
        PlayerData p2 = new PlayerData("p2", "123e4567-e89b-12d3-a456-426614174003", PlayerColor.GREEN, ship2);
        PlayerData p3 = new PlayerData("p3", "123e4567-e89b-12d3-a456-426614174004", PlayerColor.YELLOW, ship3);

        Board board = new Board(Level.SECOND);
        board.clearInGamePlayers();
        board.setPlayer(p0, 0);
        board.setPlayer(p1, 1);
        board.setPlayer(p2, 2);
        board.setPlayer(p3, 3);

        List<Hit> meteors = List.of((new Hit(HitType.LIGHTFIRE, Direction.NORTH)), (new Hit(HitType.SMALLMETEOR, Direction.SOUTH)), (new Hit(HitType.LARGEMETEOR, Direction.NORTH)), (new Hit(HitType.HEAVYFIRE, Direction.NORTH)));
        MeteorSwarm c1 = new MeteorSwarm(2, 1, meteors);

        state = new MeteorSwarmState(board, ecb, c1, th);
        assertNotNull(state);
    }

    @Test
    void getCurrentPlayer(){
        assertThrows(SynchronousStateException.class, () -> state.getCurrentPlayer());
    }

    @Test
    void setFragmentChoice_clearsFragmentsAfterValidChoice() throws IllegalAccessException {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 7);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 8);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 5);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 4);

        List<Pair<Integer, Integer>> fragment1 = new ArrayList<>(List.of(new Pair<>(6, 7), new Pair<>(6, 8)));
        List<Pair<Integer, Integer>> fragment2 = new ArrayList<>(List.of(new Pair<>(6, 5), new Pair<>(6, 4)));
        ((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).get(player).addAll(List.of(fragment1, fragment2));
        assertDoesNotThrow(() -> state.setFragmentChoice(player, 0));
        assertTrue(((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).get(player).isEmpty());
    }

    @Test
    void setFragmentChoice_whenNoFragmentsAvailable() throws IllegalAccessException {
        ((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).clear();
        PlayerData player = state.board.getInGamePlayers().getFirst();

        assertThrows(IllegalStateException.class, () -> state.setFragmentChoice(player, 0));
    }

    @Test
    void setProtect() throws IllegalAccessException {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        ConnectorType[] c = {ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE};
        player.getSpaceShip().placeComponent(new Battery(1, c, 3), 6, 7);
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 8);
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 5);
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 4);
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 9);
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 3);
        ((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).get(player).add(List.of(Pair.with(6, 7)));
        state.rollDice(player);
        state.execute(player);
        assertDoesNotThrow(() -> state.setProtect(player, List.of(-1)));
        assertFalse(((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).get(player).isEmpty());
    }

    @Test
    void setProtect_whenDiceNotRolled() {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        assertThrows(IllegalStateException.class, () -> state.setProtect(player, List.of(1)));
    }

    @Test
    void rollDice_triggersEventsForValidPlayer() throws IllegalAccessException {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 7);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 8);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 5);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 4);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 9);
        player.getSpaceShip().placeComponent(new Connectors(1, null), 6, 3);

        assertDoesNotThrow(() -> state.rollDice(player));
        assertTrue((boolean) rolledField.get(state));
    }

    @Test
    void rollDice_whenAlreadyRolled() {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        state.rollDice(player);
        assertThrows(IllegalStateException.class, () -> state.rollDice(player));
    }

    @Test
    void entry(){
        assertDoesNotThrow(() -> state.entry());
    }

    @Test
    void execute_withValidPlayer() throws IllegalAccessException {
        PlayerData p = state.board.getInGamePlayers().getFirst();
        state.rollDice(p);
        PlayerData player = state.board.getInGamePlayers().get(3);
        state.playersStatus.put(player.getColor(), State.PlayerStatus.WAITING);
        // Until whoever threw the dice has passed them on, nobody knows where the meteor lands.
        assertThrows(IllegalStateException.class, () -> state.execute(player));
        state.execute(p);
        assertDoesNotThrow(() -> state.execute(player));
        assertTrue((boolean) rolledField.get(state));
    }

    @Test
    void setProtect_askedTwiceIsOneHit() throws IllegalAccessException {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        ConnectorType[] c = {ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE};
        player.getSpaceShip().placeComponent(new Connectors(1, c), 6, 7);
        state.rollDice(player);
        state.execute(player);

        state.setProtect(player, List.of(-1));
        int lost = player.getSpaceShip().getLostComponents().size();
        state.setProtect(player, List.of(-1));
        assertEquals(lost, player.getSpaceShip().getLostComponents().size());
        assertTrue(((Map<PlayerData, List<List<Pair<Integer, Integer>>>>) fragmentsField.get(state)).get(player).size() <= 1);
    }

    @Test
    void givingUp_whoHasNobodyLeftCanLeave() {
        List<PlayerData> everybody = new ArrayList<>(state.players);
        PlayerData leader = everybody.getFirst();
        PlayerData alone = everybody.get(1);
        assertThrows(IllegalStateException.class, () -> state.givingUp(alone.getUUID()));

        // Nobody has any crew, so after the last meteor all of them have to go.
        for (int meteor = 0; meteor < 4; meteor++) {
            state.rollDice(leader);
            state.execute(leader);
            for (PlayerData player : everybody) {
                state.setProtect(player, List.of(-1));
                state.setFragmentChoice(player, 0);
                state.execute(player);
            }
        }
        assertEquals(alone, state.givingUp(alone.getUUID()));
        state.giveUp(alone);
        assertDoesNotThrow(() -> state.execute(alone));
        assertTrue(alone.hasGivenUp());
    }

    @Test
    void execute_withNotLastPlayer() {
        PlayerData player = state.board.getInGamePlayers().getFirst();
        state.rollDice(player);
        state.playersStatus.put(player.getColor(), State.PlayerStatus.WAITING);

        assertDoesNotThrow(() -> state.execute(player));
    }

    @Test
    void exit_withAllPlayersPlayed() {
        for (PlayerData player : state.board.getInGamePlayers()) {
            state.playersStatus.put(player.getColor(), State.PlayerStatus.PLAYED);
        }

        assertDoesNotThrow(() -> state.exit());
    }

    @Test
    void exit_withWaitingPlayer() {
        for (PlayerData player : state.board.getInGamePlayers()) {
            state.playersStatus.put(player.getColor(), State.PlayerStatus.PLAYED);
        }
        state.playersStatus.put(state.board.getInGamePlayers().getFirst().getColor(), State.PlayerStatus.WAITING);

        assertThrows(IllegalStateException.class, () -> state.exit());
    }

    @Test
    void exit_withNoPlayers() {
        state.players.clear();
        state.playersStatus.clear();

        assertDoesNotThrow(() -> state.exit());
        assertFalse(state.played);
    }

    /** A large meteor along row 7, on a ship whose only gun that way is a double cannon in row 8. */
    private List<Event> largeMeteorPastADoubleCannon(SpaceShip ship, int battery) throws ReflectiveOperationException, JsonProcessingException {
        ConnectorType[] c = {ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE, ConnectorType.TRIPLE};
        ship.placeComponent(new Connectors(1, c.clone()), 6, 5);
        ship.placeComponent(new Connectors(2, c.clone()), 7, 5);
        ship.placeComponent(new Battery(4, c.clone(), 2), 6, 7);
        Cannon gun = new Cannon(3, c.clone(), 2);
        for (int turn = 0; turn < 3; turn++) {
            gun.rotateClockwise();
        }
        ship.placeComponent(gun, 7, 4);

        PlayerData player = new PlayerData("p0", "123e4567-e89b-12d3-a456-426614174001", PlayerColor.BLUE, ship);
        Board board = new Board(Level.SECOND);
        board.clearInGamePlayers();
        board.setPlayer(player, 0);
        PlayerColor[] others = {PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW};
        for (int i = 0; i < others.length; i++) {
            board.setPlayer(new PlayerData("p" + (i + 1), UUID.randomUUID().toString(), others[i], new SpaceShip(Level.SECOND, others[i])), i + 1);
        }
        List<Event> sent = new ArrayList<>();
        MeteorSwarmState swarm = new MeteorSwarmState(board, new EventCallback() {
            @Override
            public void trigger(Event event) {
                sent.add(event);
            }

            @Override
            public void trigger(Event event, UUID targetUser) {
                sent.add(event);
            }

            @Override
            public void triggerEndGame() {
            }
        }, new MeteorSwarm(2, 1, List.of(new Hit(HitType.LARGEMETEOR, Direction.WEST))), th);

        swarm.rollDice(player);
        Field dice = MeteorSwarmState.class.getDeclaredField("dice");
        dice.setAccessible(true);
        ((MutablePair<Integer, Integer>) dice.get(swarm)).setFirst(3);
        ((MutablePair<Integer, Integer>) dice.get(swarm)).setSecond(4);
        swarm.execute(player);
        assertTrue(sent.contains(new CanProtect("p0", new Pair<>(3, 0))), "the cannon that can shoot it is the one named");
        swarm.setProtect(player, List.of(battery));
        return sent;
    }

    @Test
    void setProtect_withoutShooting_losesWhatTheMeteorHitsAndNotTheCannon() throws ReflectiveOperationException, JsonProcessingException {
        SpaceShip ship = new SpaceShip(Level.SECOND, PlayerColor.BLUE);
        List<Event> sent = largeMeteorPastADoubleCannon(ship, -1);
        assertNull(ship.getComponent(6, 5));
        assertNotNull(ship.getComponent(7, 4));
        assertTrue(sent.contains(new ComponentDestroyed("p0", List.of(new Pair<>(6, 5)))));
    }

    @Test
    void setProtect_byShooting_losesNothing() throws ReflectiveOperationException, JsonProcessingException {
        SpaceShip ship = new SpaceShip(Level.SECOND, PlayerColor.BLUE);
        List<Event> sent = largeMeteorPastADoubleCannon(ship, 4);
        assertNotNull(ship.getComponent(6, 5));
        assertNotNull(ship.getComponent(7, 4));
        assertEquals(1, ship.getBattery(4).getEnergyNumber());
        assertTrue(sent.stream().noneMatch(ComponentDestroyed.class::isInstance));
    }
}
