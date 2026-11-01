package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.LocalAddress;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.EventHandlerClient;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.TuiManager;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Connect;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Opening the game in a terminal.
 * <p>
 * The interface is no longer chosen by answering a question: it is chosen by which launcher
 * started the game. So this asks only what it still has to — the transport and the address, or
 * where to host — and asks it in the same frame as the rest of the game.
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
            // A game can be hosted once per run: there is no stopping a server once it is up.
            boolean canHost = ClientBoot.hostedAt().isEmpty();
            List<String> options = new ArrayList<>(List.of(I18n.get("tui.joinTcp"), I18n.get("tui.joinRmi")));
            if (canHost) {
                options.add(I18n.get("host.button"));
            }
            options.add(I18n.get("tui.closeProgram"));
            int choice = parser.getCommand(options);
            if (choice == options.size() - 1) {
                Frame.close();
                System.exit(0);
            }
            boolean hosting = canHost && choice == 2;
            ClientBoot.Transport transport = choice == 1 ? ClientBoot.Transport.RMI : ClientBoot.Transport.TCP;

            screen.ask("");
            String address;
            if (hosting) {
                // The others type this address, and so does this player: RMI writes the address
                // into everything it hands out, so loopback would not do even here.
                screen.setMessage(I18n.get("host.addressExplain"));
                address = parser.readText(I18n.get("host.address") + ":", LocalAddress.best(),
                        typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
                screen.setMessage(I18n.get("connect.connecting"));
                Frame.draw(screen);
                String failure = ClientBoot.host(address);
                if (failure != null) {
                    screen.setMessage(failure);
                    continue;
                }
            } else {
                screen.setMessage(null);
                address = parser.readText(I18n.get("connect.addressPrompt") + ":", ClientBoot.lastAddress(),
                        typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
            }

            screen.setMessage(I18n.get("connect.connecting"));
            Frame.draw(screen);
            String failure = ClientBoot.dial(transport, address, HANDSHAKE);
            if (failure == null) {
                // Your own address is no guess for where to play next time.
                if (!hosting) {
                    ClientBoot.remember(address, transport);
                }
                break;
            }
            screen.setMessage(failure);
        }

        ui.startTui();
    }
}
