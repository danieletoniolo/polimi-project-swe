package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.input.Parser;

/**
 * One screen of the terminal interface.
 * <p>
 * A screen says what it shows and what it asks; the {@link it.polimi.ingsw.view.tui.Frame} decides
 * where all of it goes on a terminal of whatever size there is. Screens used to print themselves,
 * row by row, at row numbers they counted in their constructors.
 */
public interface TuiScreenView {
    void readCommand(Parser parser);

    /**
     * Set a new Screen -> when the command is only part of the view or the command is sent to the server
     * @return a new ScreenTuiView
     */
    TuiScreenView setNewScreen();

    /**
     * What the screen shows above its commands.
     *
     * @param width the columns there are
     * @param height the rows there are; a screen that can show less when this is small should
     * @return the drawing, which the frame cuts if it is still too big
     */
    Block body(int width, int height);

    /**
     * The same, for a screen whose drawing depends on what is being asked, like a cursor that
     * sits on what it points at. Most screens do not care.
     *
     * @param ask what the frame is drawing at the bottom
     */
    default Block body(int width, int height, Parser.Ask ask) {
        return body(width, height);
    }

    /** The name in the title bar. */
    default String title() {
        return I18n.get(switch (getType()) {
            case Building, MainBuilding, WatchingBuilding -> "tui.title.building";
            case Deck -> "tui.title.deck";
            case Lobby, StartingLobby -> "tui.title.lobby";
            case LogIn, Connect -> "tui.title.welcome";
            case ConfirmQuit -> "host.quitTitle";
            case ConnectionLost -> "connect.lostTitle";
            case Menu, ChooseNumberPlayersTuiScreen, ChooseLevelTuiScreen -> "tui.title.menu";
            case OtherPlayer -> "tui.title.otherPlayer";
            case Reward -> "tui.title.reward";
            case Game -> "tui.title.flight";
            case Validation -> "tui.title.validation";
            case ChoosePosition -> "tui.title.position";
            case ModifyCrew -> "tui.title.crew";
            case Ending -> "tui.title.ending";
        });
    }

    /** The line over the commands: what is being asked, in words. */
    default String lineBeforeInput() {
        return "";
    }

    /** The last thing the game had to say, or {@code null}. */
    default String message() {
        return null;
    }

    void setMessage(String message);

    TuiScreens getType();

    /**
     * This method is used when the TuiManger has to decide which screen to show to the client
     * as a consequence of an event, while the client is waiting for the TAC
     * @param nextScreen the screen tu show after the TAC
     */
    void setNextScreen(TuiScreenView nextScreen);
}
