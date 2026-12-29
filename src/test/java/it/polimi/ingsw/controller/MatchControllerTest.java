package it.polimi.ingsw.controller;

import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.game.lobby.LobbyInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
class MatchControllerTest {
    private Field instance;
    private Object before;

    /** There is one for the whole program, and it is whatever the last test to run made of it. */
    @BeforeEach
    void ofOurOwn() throws ReflectiveOperationException {
        instance = MatchController.class.getDeclaredField("instance");
        instance.setAccessible(true);
        before = instance.get(null);
        instance.set(null, null);
        MatchController.setUp(new NetworkTransceiver());
    }

    @AfterEach
    void putBack() throws ReflectiveOperationException {
        instance.set(null, before);
    }

    @Test
    void setUp_withValidNetworkTransceiver() throws NoSuchFieldException, IllegalAccessException {
        Field instanceField = MatchController.class.getDeclaredField("instance");

        instanceField.setAccessible(true);
        instanceField.set(MatchController.getInstance(), null);
        NetworkTransceiver transceiver = new NetworkTransceiver();

        assertDoesNotThrow(() -> MatchController.setUp(transceiver));
        assertNotNull(MatchController.getInstance());
    }

    @Test
    void getInstance_whenNotInitialized() throws Exception {
        java.lang.reflect.Field instanceField = MatchController.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);

        assertNull(MatchController.getInstance());
    }

    @Test
    void getInstance_whenInstanceIsNotInitialized() throws Exception {
        java.lang.reflect.Field instanceField = MatchController.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);

        assertNull(MatchController.getInstance());
    }

    @Test
    void getNetworkTransceiverwhenLobbyInfoIsNull() {
        MatchController matchController = MatchController.getInstance();
        assertThrows(IllegalStateException.class, () -> matchController.getNetworkTransceiver(null));
    }

    @Test
    void getNetworkTransceiver_whenLobbyInfoNotFound() {
        MatchController matchController = MatchController.getInstance();
        LobbyInfo nonExistentLobby = new LobbyInfo("NonExistent", 4, Level.SECOND);
        assertThrows(IllegalStateException.class, () -> matchController.getNetworkTransceiver(nonExistentLobby));
    }

    @Test
    void getNetworkTransceiver() throws NoSuchFieldException, IllegalAccessException {
        MatchController matchController = MatchController.getInstance();
        LobbyInfo lobbyInfo = new LobbyInfo("TestLobby", 4, Level.SECOND);

        Field networkTransceiversField = MatchController.class.getDeclaredField("networkTransceivers");
        networkTransceiversField.setAccessible(true);
        Map<LobbyInfo, NetworkTransceiver> lobbies =  new HashMap<>();
        lobbies.put(lobbyInfo, new NetworkTransceiver());
        networkTransceiversField.set(matchController, lobbies);

        assertNotNull(matchController.getNetworkTransceiver(lobbyInfo));
    }
}