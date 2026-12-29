package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.game.serverToClient.status.Tac;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.event.lobby.clientToServer.SetNickname;
import it.polimi.ingsw.event.lobby.serverToClient.Invited;
import it.polimi.ingsw.event.lobby.serverToClient.UserIDSet;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.utils.GameError;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Lobby;
import it.polimi.ingsw.view.tui.screens.LogIn;
import it.polimi.ingsw.view.tui.screens.Menu;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import org.jline.terminal.TerminalBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An invitation is to a game, not to a list of games to look for it in. */
@Timeout(30)
class InvitedTest {
    /** A server that agrees to any name, and seats people or does not. */
    private static final class Server implements Connection {
        private final BlockingQueue<Event> says = new LinkedBlockingQueue<>();
        private final List<String> seated = new CopyOnWriteArrayList<>();
        private final boolean room;

        private Server(boolean room) {
            this.room = room;
        }

        @Override
        public void send(Event message) {
            if (message instanceof SetNickname asked) {
                says.add(new Tac(asked.userID(), SetNickname.class));
            } else if (message instanceof JoinLobby asked) {
                seated.add(asked.lobbyID());
                says.add(room ? new Tac(asked.userID(), JoinLobby.class)
                        : new Pota(asked.userID(), JoinLobby.class, GameError.LOBBY_FULL));
            }
        }

        @Override
        public Event receive() throws InterruptedException {
            return says.take();
        }

        @Override
        public void disconnect() {
        }
    }

    @BeforeEach
    void open() {
        ClientBoot.open(() -> (Manager) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Manager.class}, (_, _, _) -> null));
    }

    @AfterEach
    void leaveNothingBehind() {
        ClientBoot.startOver();
        Client.transceiver.hangUp();
    }

    private static TuiScreenView logIn(Server server, String invitedTo) throws Exception {
        Client.transceiver.connect(UUID.randomUUID(), server);
        if (invitedTo != null) {
            server.says.add(new Invited(invitedTo));
        }
        server.says.add(new UserIDSet("me"));
        assertTrue(ClientBoot.awaitUserId(Duration.ofSeconds(5)));
        PipedInputStream in = new PipedInputStream();
        PipedOutputStream keys = new PipedOutputStream(in);
        Parser parser = new Parser(TerminalBuilder.builder().system(false).streams(in, new ByteArrayOutputStream()).build());
        // What is typed before the question is asked is thrown away.
        Thread.ofVirtual().start(() -> {
            while (!(Parser.asking() instanceof Parser.Field)) {
                Thread.yield();
            }
            try {
                keys.write("Ada\r".getBytes());
                keys.flush();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        LogIn screen = new LogIn();
        screen.readCommand(parser);
        return screen.setNewScreen();
    }

    @Test
    @DisplayName("With a name, whoever was invited is in the game")
    void straightToTheSeat() throws Exception {
        Server server = new Server(true);
        assertInstanceOf(Lobby.class, logIn(server, "Bo's"));
        assertEquals(List.of("Bo's"), server.seated);
        assertNull(MiniModel.getInstance().getInvitedTo(), "leaving that game later must not lead back to it");
    }

    @Test
    @DisplayName("If the seat is gone, the list of games says why")
    void theSeatIsGone() throws Exception {
        TuiScreenView after = logIn(new Server(false), "Bo's");
        assertInstanceOf(Menu.class, after);
        assertNotNull(after.message());
        assertNull(MiniModel.getInstance().getInvitedTo());
    }

    @Test
    @DisplayName("Whoever came with an address chooses from the list")
    void nobodyInvitedThem() throws Exception {
        Server server = new Server(true);
        assertInstanceOf(Menu.class, logIn(server, null));
        assertTrue(server.seated.isEmpty());
    }
}
