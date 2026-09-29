package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import javafx.application.Application;

/**
 * Opening the game in a window.
 * <p>
 * Nothing here touches a terminal. That is the point: the client used to build a jline terminal
 * before it knew which interface you wanted, so a double-clicked app image fell back to a "dumb"
 * terminal, wrote its prompt into a stream nobody was reading, and hung there for good.
 * <p>
 * Where to connect is asked by the first screen now, not before the window exists.
 *
 * @author Daniele Toniolo
 */
public final class GuiEntry {
    private GuiEntry() {
    }

    /**
     * @param args what the program was started with, passed on to JavaFX
     */
    public static void run(String[] args) {
        // File only: there is no console to write to, and on a packaged app there is no terminal
        // at all. First call wins, so this decides it for everything that logs later.
        Logger.getInstance(false, true);
        Client.transceiver = new NetworkTransceiver();
        Application.launch(GuiManager.class, args);
    }
}
