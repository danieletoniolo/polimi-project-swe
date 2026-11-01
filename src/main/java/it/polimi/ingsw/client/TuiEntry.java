package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.EventHandlerClient;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.TuiManager;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Connect;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.time.Duration;
import java.util.List;

/**
 * Opening the game in a terminal.
 * <p>
 * The interface is no longer chosen by answering a question: it is chosen by which launcher
 * started the game. So this asks only what it still has to — the transport and the address —
 * and asks it in the same frame as the rest of the game.
 *
 * @author Daniele Toniolo
 */
public final class TuiEntry {
    /** Long enough for a server across a slow link, short enough not to look like a hang. */
    private static final Duration HANDSHAKE = Duration.ofSeconds(10);

    private TuiEntry() {
    }

    public static void run(String[] args) {
        Terminal terminal;
        try {
            terminal = TerminalBuilder.builder().system(true).build();
        } catch (Exception e) {
            System.err.println(I18n.get("client.terminalError", e.getMessage()));
            return;
        }

        Logger.getInstance(false, true);
        Client.transceiver = new NetworkTransceiver();

        // The question is on screen before anything reads the keyboard: with nothing to read,
        // the game ends as soon as it finds out, and it should not end on a blank frame.
        Frame.open(terminal);
        Connect screen = new Connect();
        screen.ask(I18n.get("connect.heading"));
        Frame.draw(screen);
        Parser parser = new Parser(terminal);

        TuiManager ui = new TuiManager(parser);
        new EventHandlerClient(Client.transceiver, ui);

        // A wrong address used to throw straight out of main, leaving the terminal in raw mode
        // with half a screen drawn. It is worth another go instead.
        while (true) {
            screen.ask(I18n.get("connect.heading"));
            int choice = parser.getCommand(List.of(
                    I18n.get("tui.joinTcp"), I18n.get("tui.joinRmi"), I18n.get("tui.closeProgram")));
            if (choice == 2) {
                Frame.close();
                System.exit(0);
            }
            ClientBoot.Transport transport = choice == 1 ? ClientBoot.Transport.RMI : ClientBoot.Transport.TCP;

            screen.ask("");
            String address = parser.readText(I18n.get("connect.addressPrompt") + ":", ClientBoot.lastAddress(),
                    typed -> !typed.isBlank(), I18n.get("connect.noAddress"));

            screen.setMessage(I18n.get("connect.connecting"));
            Frame.draw(screen);
            String failure = ClientBoot.dial(transport, address, HANDSHAKE);
            if (failure == null) {
                ClientBoot.remember(address, transport);
                break;
            }
            screen.setMessage(failure);
        }

        ui.startTui();
    }
}
