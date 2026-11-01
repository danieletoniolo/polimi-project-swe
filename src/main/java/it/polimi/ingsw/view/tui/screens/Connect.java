package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.input.Parser;

/**
 * The first screen: the name of the game, and where to play it.
 * <p>
 * The questions are asked by {@link it.polimi.ingsw.client.TuiEntry}, before there is a game to
 * ask them in; this only gives them a frame to be asked in, instead of rows printed one after the
 * other under a banner.
 *
 * @author Daniele Toniolo
 */
public class Connect implements TuiScreenView {
    private String question = "";
    private String message;

    /** Sets what is being asked over the options. */
    public void ask(String question) {
        this.question = question;
    }

    @Override
    public void readCommand(Parser parser) {
    }

    @Override
    public TuiScreenView setNewScreen() {
        return this;
    }

    @Override
    public Block body(int width, int height) {
        return Panels.banner(width);
    }

    @Override
    public String lineBeforeInput() {
        return question;
    }

    @Override
    public String message() {
        return message;
    }

    @Override
    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public TuiScreens getType() {
        return TuiScreens.Connect;
    }

    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
    }
}
