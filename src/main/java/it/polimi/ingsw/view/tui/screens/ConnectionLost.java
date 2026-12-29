package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;

import java.util.List;

/**
 * "The game is gone", and what to do about it: play another, or leave. It used to say so and close
 * the program, which on a bad line is the last thing anybody wants.
 */
public class ConnectionLost implements TuiScreenView {
    private int selected;

    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(List.of(I18n.get("connect.backToStart"), I18n.get("connect.closeGame")));
    }

    @Override
    public TuiScreenView setNewScreen() {
        if (selected == 1) {
            return ClosingProgram.leaving(this);
        }
        if (selected != 0) {
            return this;
        }
        ClientBoot.startOver();
        return new Connect();
    }

    @Override
    public Block body(int width, int height) {
        return new Block(Text.wrap(I18n.get("connect.lost"), Math.min(width, 70)));
    }

    @Override
    public void setMessage(String message) {
    }

    @Override
    public TuiScreens getType() {
        return TuiScreens.ConnectionLost;
    }

    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
    }
}
