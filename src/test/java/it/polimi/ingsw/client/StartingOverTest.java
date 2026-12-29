package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.event.lobby.serverToClient.LobbyCreated;
import it.polimi.ingsw.event.lobby.serverToClient.NicknameSet;
import it.polimi.ingsw.event.lobby.serverToClient.UserIDSet;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.miniModel.MiniModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Leaving a server and going to another without closing the program. */
class StartingOverTest {
    private static final Event GONE = new UserIDSet("gone");

    private final List<String> told = new CopyOnWriteArrayList<>();

    /** A server as the client sees it: says what the test tells it to. */
    private static final class Server implements Connection {
        private final BlockingQueue<Event> says = new LinkedBlockingQueue<>();
        private volatile boolean left;

        @Override
        public void send(Event message) {
        }

        @Override
        public Event receive() throws InterruptedException {
            Event next = says.take();
            if (next == GONE) {
                throw new DisconnectedConnection("gone");
            }
            return next;
        }

        @Override
        public void disconnect() {
            left = true;
        }
    }

    @BeforeEach
    void open() {
        ClientBoot.open(() -> (Manager) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Manager.class},
                (_, method, _) -> {
                    told.add(method.getName());
                    return null;
                }));
    }

    @AfterEach
    void leaveNothingBehind() {
        ClientBoot.startOver();
        Client.transceiver.hangUp();
    }

    private static Server enter(String nickname) throws InterruptedException {
        Server server = new Server();
        Client.transceiver.connect(UUID.randomUUID(), server);
        server.says.add(new UserIDSet("id of " + nickname));
        assertTrue(ClientBoot.awaitUserId(Duration.ofSeconds(5)));
        server.says.add(new NicknameSet(nickname));
        until(() -> nickname.equals(MiniModel.getInstance().getNickname()));
        return server;
    }

    private static void until(BooleanSupplier something) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!something.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, "it never happened");
            Thread.sleep(5);
        }
    }

    @Test
    @DisplayName("Nothing of the last game is left, and the server is told")
    void everythingIsForgotten() throws InterruptedException {
        MiniModel model = MiniModel.getInstance();
        NetworkTransceiver before = Client.transceiver;
        Server server = enter("Ada");
        server.says.add(new LobbyCreated("Ada", "Ada's lobby", 2, 1));
        until(() -> model.getCurrentLobby() != null);

        ClientBoot.startOver();

        assertTrue(server.left, "the server would think the player still there");
        assertNotSame(before, Client.transceiver);
        assertNull(model.getUserID(), "the next server would be taken to have answered already");
        assertNull(model.getNickname());
        assertNull(model.getCurrentLobby());
        assertNull(model.getBoardView());
        assertTrue(model.getLobbiesView().isEmpty());
    }

    @Test
    @DisplayName("The next server is heard once, and the last one no more")
    void onlyTheNextServerIsHeard() throws InterruptedException {
        Server first = enter("Ada");
        first.says.add(GONE);
        until(() -> told.contains("notifyConnectionLost"));
        ClientBoot.startOver();
        Server second = enter("Ada");
        told.clear();

        first.says.add(new LobbyCreated("Bo", "Bo's lobby", 2, 1));
        second.says.add(new LobbyCreated("Cy", "Cy's lobby", 2, 1));
        until(() -> told.contains("notifyCreatedLobby"));
        Thread.sleep(50);

        assertEquals(List.of("notifyCreatedLobby"), told);
        assertEquals(1, MiniModel.getInstance().getLobbiesView().size());
    }

    @Test
    @DisplayName("Leaving is not losing the connection")
    void leavingIsNotALoss() throws InterruptedException {
        enter("Ada");
        told.clear();
        ClientBoot.startOver();
        Thread.sleep(50);
        assertTrue(told.isEmpty(), "the player asked to leave, and was told " + told);
    }
}
