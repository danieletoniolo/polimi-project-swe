package it.polimi.ingsw.client;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.TuiManager;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Connect;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

/**
 * Opening the game in a terminal.
 * <p>
 * The interface is no longer chosen by answering a question: it is chosen by which launcher
 * started the game. Where to play is asked by the first screen, as it is in the window.
 *
 * @author Daniele Toniolo
 */
public final class TuiEntry {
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

        // The question is on screen before anything reads the keyboard: with nothing to read,
        // the game ends as soon as it finds out, and it should not end on a blank frame.
        Frame.open(terminal);
        Connect first = new Connect();
        Frame.draw(first);

        TuiManager ui = new TuiManager(new Parser(terminal), first);
        ClientBoot.open(() -> ui);
        ui.startTui();
    }
}
