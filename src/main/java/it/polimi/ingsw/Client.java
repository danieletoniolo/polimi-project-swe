package it.polimi.ingsw;

import it.polimi.ingsw.client.GuiEntry;
import it.polimi.ingsw.client.TuiEntry;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.network.p2p.Invitations;
import it.polimi.ingsw.utils.Args;
import it.polimi.ingsw.utils.I18n;

/**
 * Where the game starts.
 * <p>
 * It opens a window unless told otherwise. It used to ask, in a terminal, before opening anything
 * — which meant a packaged app that nobody started from a shell wrote its question into nowhere
 * and waited for an answer that could never come.
 *
 * @author Daniele Toniolo
 */
public class Client {
    /** The way to the server being played on: another one every time the player starts over. */
    public static volatile NetworkTransceiver transceiver;

    /**
     * @param args {@code --tui} for the terminal interface, {@code --lang=it} or {@code --lang=en}
     *             to override the language for this run
     */
    public static void main(String[] args) {
        // Before anything is shown: even the first prompt is a translated string.
        I18n.fromArguments(args);

        // Something only after a crash, and only with some routers. Nothing waits for it.
        Thread.ofVirtual().name("router-tidy").start(Invitations::tidyUp);

        if (Args.has(args, "--tui")) {
            TuiEntry.run(args);
        } else {
            GuiEntry.run(args);
        }
    }
}
