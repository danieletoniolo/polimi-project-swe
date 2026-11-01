package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.frame.Block;

/**
 * Represents the screen shown when the program is closing in the TUI.
 * Implements the TuiScreenView interface.
 */
public class ClosingProgram implements TuiScreenView{

    /**
     * Leaving, from that screen. While this program is hosting the game, leaving ends it for
     * everyone connected, so that is asked first, as the window asks it.
     *
     * @param from the screen to go back to if the answer is no
     * @return the screen that leaves, or the one that asks
     */
    public static TuiScreenView leaving(TuiScreenView from) {
        return ClientBoot.hostedAt().isPresent() ? new ConfirmQuit(from) : new ClosingProgram();
    }

    /**
     * Sets the new screen. In this implementation, always returns itself.
     * @return this instance of ClosingProgram
     */
    @Override
    public TuiScreenView setNewScreen() {
        return this;
    }

    @Override
    public Block body(int width, int height) {
        return Block.EMPTY;
    }

    /**
     * Reads a command from the user input.
     * Currently, this method does nothing.
     * @param parser the parser to read commands from
     */
    @Override
    public void readCommand(Parser parser) {

    }

    /**
     * Sets a message to be displayed on the screen.
     * Currently, this method does nothing.
     * @param message the message to set
     */
    @Override
    public void setMessage(String message) {

    }

    /**
     * Gets the type of this screen.
     * @return TuiScreens.Ending
     */
    @Override
    public TuiScreens getType() {
        return TuiScreens.Ending;
    }

    /**
     * Sets the next screen to be displayed.
     * Currently, this method does nothing.
     * @param nextScreen the next screen to set
     */
    @Override
    public void setNextScreen(TuiScreenView nextScreen) {

    }
}
