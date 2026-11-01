package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;

import java.util.List;

/**
 * "Leave anyway?", asked when the game being left is running inside this program.
 * <p>
 * Closing the terminal of the player who hosts takes the server with it, and with the server the
 * game of everyone connected to it. The window asks before that happens; so does this.
 *
 * @author Daniele Toniolo
 */
public class ConfirmQuit implements TuiScreenView {
    private final TuiScreenView from;
    private int selected;

    /**
     * @param from the screen to go back to if the player stays
     */
    public ConfirmQuit(TuiScreenView from) {
        this.from = from;
    }

    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(List.of(I18n.get("host.quitConfirm"), I18n.get("common.cancel")));
    }

    @Override
    public TuiScreenView setNewScreen() {
        return selected == 0 ? new ClosingProgram() : from;
    }

    @Override
    public Block body(int width, int height) {
        return new Block(Text.wrap(I18n.get("host.quitWarning"), Math.min(width, 70)));
    }

    @Override
    public String title() {
        return I18n.get("host.quitTitle");
    }

    @Override
    public void setMessage(String message) {
    }

    @Override
    public TuiScreens getType() {
        return TuiScreens.ConfirmQuit;
    }

    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
    }
}
