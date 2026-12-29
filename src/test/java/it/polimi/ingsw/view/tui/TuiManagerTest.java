package it.polimi.ingsw.view.tui;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.lobbyScreens.Starting;
import it.polimi.ingsw.view.tui.screens.Connect;
import it.polimi.ingsw.view.tui.screens.ConnectionLost;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.TuiScreens;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks who wins when the server changes the screen while an answer is on its way.
 * <p>
 * The reading thread asks the screen on show, waits for its answer — often a reply from the
 * server — and puts up the screen that follows. If the server moved the player on in the
 * meantime, its screen is the one to see; if it only redrew the screen being answered with
 * fresher data, the answer still goes where the player chose.
 *
 * @author Daniele Toniolo
 */
class TuiManagerTest {
    private Parser parser;
    private PipedOutputStream keys;

    /** A screen whose answer takes as long as the test says, then leads to {@code next}. */
    private static final class Slow implements TuiScreenView {
        final CountDownLatch answering = new CountDownLatch(1);
        final CountDownLatch answered = new CountDownLatch(1);
        final TuiScreenView next;
        final TuiScreens type;

        Slow(TuiScreens type, TuiScreenView next) {
            this.type = type;
            this.next = next;
        }

        @Override
        public void readCommand(Parser parser) {
        }

        @Override
        public TuiScreenView setNewScreen() {
            answering.countDown();
            try {
                answered.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return next;
        }

        @Override
        public Block body(int width, int height) {
            return Block.EMPTY;
        }

        @Override
        public void setMessage(String message) {
        }

        @Override
        public TuiScreens getType() {
            return type;
        }

        @Override
        public void setNextScreen(TuiScreenView nextScreen) {
        }
    }

    @BeforeEach
    void keyboard() throws IOException {
        PipedInputStream in = new PipedInputStream();
        keys = new PipedOutputStream(in);
        Terminal terminal = TerminalBuilder.builder().system(false).streams(in, new ByteArrayOutputStream()).build();
        parser = new Parser(terminal);
    }

    /** Runs one step, with {@code meanwhile} happening while the answer is being waited for. */
    private TuiManager step(Slow first, java.util.function.Consumer<TuiManager> meanwhile) throws Exception {
        TuiManager ui = new TuiManager(parser, first);
        Thread reading = Thread.ofPlatform().start(ui::step);
        assertTrue(first.answering.await(5, TimeUnit.SECONDS));
        meanwhile.accept(ui);
        first.answered.countDown();
        reading.join(5000);
        return ui;
    }

    @Test
    @DisplayName("Left alone, the answer is the next screen")
    void answerWins() throws Exception {
        TuiScreenView after = new Slow(TuiScreens.Menu, null);
        Slow first = new Slow(TuiScreens.Menu, after);
        first.answered.countDown();
        TuiManager ui = new TuiManager(parser, first);

        ui.step();

        assertSame(after, ui.currentScreen());
    }

    @Test
    @DisplayName("A fresher copy of the screen being answered does not stop the answer")
    void refreshLoses() throws Exception {
        TuiScreenView lobby = new Slow(TuiScreens.Lobby, null);
        // Joining a lobby: the list of lobbies is redrawn for everybody, the joiner included,
        // while the joiner's own answer is waiting for the server to agree.
        TuiManager ui = step(new Slow(TuiScreens.Menu, lobby), TuiManager::notifyLobbies);

        assertSame(lobby, ui.currentScreen(), "the lobby the player joined, not the menu redrawn under them");
    }

    @Test
    @DisplayName("A screen the server moved the player to while the answer was on its way is kept")
    void serverWins() throws Exception {
        TuiScreenView after = new Slow(TuiScreens.Lobby, null);
        // The countdown starts while the player is answering in the lobby.
        TuiManager ui = step(new Slow(TuiScreens.Lobby, after), TuiManager::notifyCountDown);

        assertInstanceOf(Starting.class, ui.currentScreen(), "the countdown the event put up");
        assertNotSame(after, ui.currentScreen(), "not the screen the old answer led to");
    }

    @Test
    @Timeout(20)
    @DisplayName("Losing the connection leads back to the first screen, not out of the program")
    void aLostConnectionLeadsBack() throws Exception {
        TuiManager ui = new TuiManager(parser, new Slow(TuiScreens.Game, null));
        ClientBoot.open(() -> ui);
        ui.notifyConnectionLost();
        assertInstanceOf(ConnectionLost.class, ui.currentScreen());

        // The news interrupts what was being asked; after that, Enter takes the first answer.
        ui.step();
        Thread answering = Thread.ofPlatform().start(ui::step);
        while (!(Parser.asking() instanceof Parser.Choice)) {
            Thread.sleep(5);
        }
        keys.write('\r');
        keys.flush();
        answering.join(5000);
        assertInstanceOf(Connect.class, ui.currentScreen());
    }
}
