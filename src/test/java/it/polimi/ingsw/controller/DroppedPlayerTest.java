package it.polimi.ingsw.controller;

import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.event.game.clientToServer.pickTile.PickTileFromBoard;
import it.polimi.ingsw.event.game.serverToClient.StateChanged;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.internal.ConnectionLost;
import it.polimi.ingsw.event.lobby.clientToServer.CreateLobby;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.event.lobby.clientToServer.PlayerReady;
import it.polimi.ingsw.event.lobby.clientToServer.SetNickname;
import it.polimi.ingsw.event.lobby.serverToClient.Lobbies;
import it.polimi.ingsw.event.lobby.serverToClient.LobbyCreated;
import it.polimi.ingsw.event.lobby.serverToClient.LobbyJoined;
import it.polimi.ingsw.event.lobby.serverToClient.LobbyLeft;
import it.polimi.ingsw.event.lobby.serverToClient.LobbyRemoved;
import it.polimi.ingsw.event.lobby.serverToClient.NicknameSet;
import it.polimi.ingsw.event.lobby.serverToClient.StartingGame;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.model.state.GameState;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

/** What the players who stay are told when somebody's connection drops. */
class DroppedPlayerTest {
    private static final long PATIENCE = 5_000;

    private Field instance;
    private Object before;
    private NetworkTransceiver server;

    /** A client as the server sees it: says what the test tells it to, remembers what it heard. */
    private static final class Client implements Connection {
        private final UUID id = UUID.randomUUID();
        private final Queue<Event> toServer = new ArrayDeque<>();
        private final List<Event> heard = new ArrayList<>();
        private boolean gone;

        synchronized void say(Event event) {
            toServer.add(event);
            notifyAll();
        }

        @Override
        public synchronized void send(Event message) {
            if (gone) {
                throw new DisconnectedConnection("gone");
            }
            heard.add(message);
            notifyAll();
        }

        @Override
        public synchronized Event receive() throws InterruptedException {
            while (toServer.isEmpty() && !gone) {
                wait();
            }
            if (gone) {
                throw new DisconnectedConnection("gone");
            }
            return toServer.poll();
        }

        @Override
        public synchronized void disconnect() {
            gone = true;
            notifyAll();
        }

        synchronized <T extends Event> T waitFor(Class<T> type, Predicate<T> which) throws InterruptedException {
            long deadline = System.currentTimeMillis() + PATIENCE;
            while (true) {
                for (Event event : heard) {
                    if (type.isInstance(event) && which.test(type.cast(event))) {
                        return type.cast(event);
                    }
                }
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) {
                    return fail("never heard " + type.getSimpleName() + ", only " + heard);
                }
                wait(left);
            }
        }

        synchronized boolean hasHeard(Predicate<Event> which) {
            return heard.stream().anyMatch(which);
        }

        synchronized void forget() {
            heard.clear();
        }
    }

    @BeforeEach
    void startServer() throws ReflectiveOperationException {
        instance = MatchController.class.getDeclaredField("instance");
        instance.setAccessible(true);
        before = instance.get(null);
        instance.set(null, null);
        server = new NetworkTransceiver();
        MatchController.setUp(server);
    }

    @AfterEach
    void stopServer() throws ReflectiveOperationException {
        server.shutdown();
        instance.set(null, before);
    }

    private Client enter(String nickname) throws InterruptedException {
        Client client = new Client();
        server.connect(client.id, client);
        client.say(new SetNickname(client.id.toString(), nickname));
        client.waitFor(NicknameSet.class, set -> true);
        return client;
    }

    /** Opens a lobby for two and has the guest walk in. */
    private String gather(Client founder, Client guest) throws InterruptedException {
        founder.say(new CreateLobby(founder.id.toString(), 2, 1));
        String lobby = guest.waitFor(LobbyCreated.class, created -> true).lobbyID();
        guest.say(new JoinLobby(guest.id.toString(), lobby));
        founder.waitFor(LobbyJoined.class, joined -> joined.nickname().equals("guest"));
        guest.waitFor(LobbyJoined.class, joined -> joined.nickname().equals("guest"));
        return lobby;
    }

    private void start(Client founder, Client guest) throws InterruptedException {
        founder.say(new PlayerReady(founder.id.toString(), true));
        guest.say(new PlayerReady(guest.id.toString(), true));
        founder.waitFor(StartingGame.class, starting -> true);
        guest.waitFor(StartingGame.class, starting -> true);
    }

    private static boolean isTheEnd(Event event) {
        return event instanceof StateChanged change && change.newState() == GameState.FINISHED.getValue();
    }

    @Test
    void aGameEndsForWhoStaysWhenAPlayerDrops() throws InterruptedException {
        Client founder = enter("founder");
        Client guest = enter("guest");
        gather(founder, guest);
        start(founder, guest);

        guest.disconnect();
        founder.waitFor(StateChanged.class, DroppedPlayerTest::isTheEnd);

        // Back among the lobbies for real, not only told so: a new one can be opened.
        founder.forget();
        founder.say(new CreateLobby(founder.id.toString(), 2, 1));
        founder.waitFor(LobbyCreated.class, created -> true);
    }

    @Test
    void aMoveMadeWhileTheGameEndsIsAnswered() throws InterruptedException {
        Client founder = enter("founder");
        Client guest = enter("guest");
        gather(founder, guest);
        start(founder, guest);
        guest.disconnect();
        founder.waitFor(StateChanged.class, DroppedPlayerTest::isTheEnd);

        // The player pressed before the news arrived. With no answer the client waits, and its
        // buttons with it.
        String me = founder.id.toString();
        for (Event late : List.of(new PickTileFromBoard(me, -1), new PlayerReady(me, true))) {
            founder.say(late);
            founder.waitFor(Pota.class, no -> no.eventType() == late.getClass() && no.error() == GameError.NOT_IN_GAME);
        }
    }

    @Test
    void aGuestWhoDropsLeavesTheSeatFree() throws InterruptedException {
        Client founder = enter("founder");
        Client guest = enter("guest");
        String lobby = gather(founder, guest);

        guest.disconnect();
        founder.waitFor(LobbyLeft.class, left -> left.nickname().equals("guest"));

        Client other = enter("other");
        other.waitFor(Lobbies.class, lobbies -> lobbies.lobbiesNames().contains(lobby));
        other.say(new JoinLobby(other.id.toString(), lobby));
        founder.waitFor(LobbyJoined.class, joined -> joined.nickname().equals("other"));
    }

    @Test
    void aLobbyClosesWhenItsFounderDrops() throws InterruptedException {
        Client founder = enter("founder");
        Client guest = enter("guest");
        String lobby = gather(founder, guest);

        founder.disconnect();
        guest.waitFor(LobbyRemoved.class, removed -> removed.lobbyID().equals(lobby));
    }

    @Test
    void nobodyCanDropAnotherPlayerBySayingSo() throws InterruptedException {
        Client founder = enter("founder");
        Client guest = enter("guest");
        gather(founder, guest);
        start(founder, guest);
        founder.forget();
        guest.forget();

        // Too late to be ready, and told so: by then the forged one has been handled too.
        guest.say(new ConnectionLost(founder.id));
        guest.say(new PlayerReady(guest.id.toString(), true));
        guest.waitFor(Event.class, answer -> answer instanceof Pota);
        assertFalse(founder.hasHeard(DroppedPlayerTest::isTheEnd), "the game was ended by a forged event");
    }
}
