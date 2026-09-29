package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.EventHandlerClient;
import it.polimi.ingsw.view.tui.TerminalUtils;
import it.polimi.ingsw.view.tui.TuiManager;
import it.polimi.ingsw.view.tui.input.Parser;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.time.Duration;

/**
 * Opening the game in a terminal.
 * <p>
 * The interface is no longer chosen by answering a question: it is chosen by which launcher
 * started the game. So this asks only what it still has to — the transport and the address.
 *
 * @author Daniele Toniolo
 */
public final class TuiEntry {
    /** Long enough for a server across a slow link, short enough not to look like a hang. */
    private static final Duration HANDSHAKE = Duration.ofSeconds(10);

    private TuiEntry() {
    }

    /**
     * @param args what the program was started with
     */
    public static void run(String[] args) {
        Terminal terminal;
        try {
            terminal = TerminalBuilder.builder().system(true).build();
        } catch (Exception e) {
            System.err.println(I18n.get("client.terminalError", e.getMessage()));
            return;
        }
        Parser parser = new Parser(terminal);
        TerminalUtils.setTerminal(terminal);
        for (int i = 1; i < terminal.getSize().getRows(); i++) {
            TerminalUtils.printLine("", i);
        }
        int row = 1;

        Logger.getInstance(false, true);
        Client.transceiver = new NetworkTransceiver();

        TerminalUtils.printLine("  ___   __   __     __   _  _  _  _    ____  ____  _  _   ___  __ _  ____  ____  ", row++);
        TerminalUtils.printLine(" / __) / _\\ (  )   / _\\ ( \\/ )( \\/ )  (_  _)(  _ \\/ )( \\ / __)(  / )(  __)(  _ \\ ", row++);
        TerminalUtils.printLine("( (_ \\/    \\/ (_/\\/    \\ )  (  )  /     )(   )   /) \\/ (( (__  )  (  ) _)  )   / ", row++);
        TerminalUtils.printLine(" \\___/\\_/\\_/\\____/\\_/\\_/(_/\\_)(__/     (__) (__\\_)\\____/ \\___)(__\\_)(____)(__\\_) ", row++);
        TerminalUtils.printLine("", row++);

        String choice;
        do {
            choice = parser.readNickname(I18n.get("client.chooseTransport"), row++);
            if (!choice.equals("rmi") && !choice.equals("tcp")) {
                TerminalUtils.printLine(I18n.get("client.invalidTransport"), row--);
            }
        } while (!choice.equals("rmi") && !choice.equals("tcp"));
        ClientBoot.Transport transport = choice.equals("rmi")
                ? ClientBoot.Transport.RMI : ClientBoot.Transport.TCP;

        TuiManager ui = new TuiManager(parser);
        new EventHandlerClient(Client.transceiver, ui);

        // A wrong address used to throw straight out of main, leaving the terminal in raw mode
        // with half a screen drawn. It is worth another go instead.
        while (true) {
            String address = parser.readNickname(I18n.get("client.address"), row++);
            try {
                ClientBoot.connect(transport, address);
                if (ClientBoot.awaitUserId(HANDSHAKE)) {
                    break;
                }
                TerminalUtils.printLine(I18n.get("connect.noHandshake"), row++);
            } catch (Exception e) {
                TerminalUtils.printLine(I18n.get("connect.failed", String.valueOf(e.getMessage())), row++);
            }
        }

        ui.startTui();
    }
}
