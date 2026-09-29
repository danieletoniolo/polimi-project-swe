package it.polimi.ingsw.view.tui.screens.buildingScreens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.cheatCode.CheatCode;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.tui.screens.Building;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

import java.util.ArrayList;

/**
 * Screen that allows the user to activate cheat codes or view other players' ships
 * during the building phase. The available options depend on the current game level.
 */
public class CheatShipScreen extends Building {

    /**
     * Constructs the CheatShipScreen with options based on the current board level.
     */
    public CheatShipScreen() {
        super(new ArrayList<>(){{
            if (MiniModel.getInstance().getBoardView().getLevel().equals(LevelView.LEARNING)) {
                add(I18n.get("tui.cheatBigFlight"));
                add(I18n.get("tui.cheatNormalShip"));
            }
            else{
                add(I18n.get("tui.cheatCabins"));
                add(I18n.get("tui.cheatEngineCannons"));
                add(I18n.get("tui.cheatInvalid"));
                add(I18n.get("tui.cheatFragments"));
            }
            add(I18n.get("common.back"));
        }});
    }

    /**
     * Returns the line to display before the user input.
     *
     * @return a string describing the current screen's purpose
     */
    @Override
    protected String lineBeforeInput() {
        return I18n.get("tui.cheatPrompt");
    }

    /**
     * Handles the transition to a new screen based on the user's selection.
     * If the "Back" option is selected, returns to the main building screen.
     * Otherwise, sends a cheat code request and handles any errors.
     *
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView possibleScreen = super.setNewScreen();
        if (possibleScreen != null) return possibleScreen;

        if (selected == (MiniModel.getInstance().getBoardView().getLevel() == LevelView.LEARNING ? 2 : 4)) {
            return new MainBuilding();
        }

        // Request the cheat code for the selected option
        StatusEvent status = CheatCode.requester(Client.transceiver, new Object()).request(new CheatCode(MiniModel.getInstance().getUserID(), selected));
        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
            setMessage(((Pota) status).errorMessage());
            return this;
        }

        return new MainBuilding();
    }
}
