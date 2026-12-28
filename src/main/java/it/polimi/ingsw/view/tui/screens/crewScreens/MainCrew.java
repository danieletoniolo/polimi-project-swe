package it.polimi.ingsw.view.tui.screens.crewScreens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.spaceship.ManageCrewMember;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.tui.screens.ModifyCrew;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

import java.util.ArrayList;

/**
 * MainCrew is a screen in the TUI that allows the user to modify their crew members.
 * It extends ModifyCrew and provides options to add or remove crew members based on the current board level.
 */
public class MainCrew extends ModifyCrew {
    /** The one among the options that needs no cabin to be chosen, and what the server calls it. */
    private static final int FILL_OPTION = 4;
    private static final int FILL = 2;

    /**
     * Constructs the MainCrew screen with options depending on the current board level.
     * Sets the appropriate message for the user.
     */
    public MainCrew() {
        super(new ArrayList<>(){{
            if (MiniModel.getInstance().getBoardView().getLevel() == LevelView.SECOND) {
                add(I18n.get("tui.addHumans"));
                add(I18n.get("tui.addBrownAlien"));
                add(I18n.get("tui.addPurpleAlien"));
                add(I18n.get("tui.removeCrew"));
                add(I18n.get("crew.fillEmpty"));
            }
            add(I18n.get("tui.done"));
        }});
        if (MiniModel.getInstance().getBoardView().getLevel() == LevelView.SECOND) {
            setMessage(I18n.get("tui.modifyCrew"));
        }
        if (MiniModel.getInstance().getBoardView().getLevel() == LevelView.LEARNING) {
            setMessage(I18n.get("tui.crewBoarded"));
        }
    }

    /**
     * Sets the new screen based on the user's selection.
     * If the user selects "Done", sends an end turn request and handles the response.
     * Otherwise, returns a new AddCrew screen for the selected option.
     *
     * @return the next TuiScreenView to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView possibleScreen = super.setNewScreen();
        if (possibleScreen != null) return possibleScreen;

        if (selected == options.size() - 2 - MiniModel.getInstance().getOtherPlayers().size()) {
            // Send end turn request
            StatusEvent status = EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(MiniModel.getInstance().getUserID()));
            if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                setMessage(((Pota) status).errorMessage());
                return this;
            }

            if (nextScreen == null) {
                return new WaitingCrew();
            }
            return nextScreen;
        }

        if (selected == FILL_OPTION) {
            StatusEvent status = ManageCrewMember.requester(Client.transceiver, new Object())
                    .request(new ManageCrewMember(MiniModel.getInstance().getUserID(), FILL, 0, -1));
            if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                setMessage(((Pota) status).errorMessage());
            }
            return this;
        }

        return new AddCrew(selected);
    }
}
