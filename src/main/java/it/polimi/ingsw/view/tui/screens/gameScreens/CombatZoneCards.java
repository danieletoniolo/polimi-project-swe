package it.polimi.ingsw.view.tui.screens.gameScreens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CombatZoneView;
import it.polimi.ingsw.view.tui.screens.CardsGame;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.gameScreens.cannonsActions.ChooseDoubleCannonsCards;
import it.polimi.ingsw.view.tui.screens.gameScreens.engineActions.ChooseDoubleEngineCards;

import java.util.ArrayList;

/**
 * Represents the screen for handling Combat Zone cards in the TUI.
 * Displays options and messages based on the current card's level and context.
 * Handles user selection and transitions to the appropriate next screen.
 */
public class CombatZoneCards extends CardsGame {
    /**
     * The level of the current Combat Zone card.
     */
    private final int level = MiniModel.getInstance().getShuffledDeckView().getDeck().peek().getLevel();

    /**
     * Constructs the CombatZoneCards screen, initializing the available options
     * and the message to display based on the current card's level and context.
     */
    public CombatZoneCards() {
        super(new ArrayList<>(){{
            if (MiniModel.getInstance().getShuffledDeckView().getDeck().peek().getLevel() == 1) {
                switch (((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont()) {
                    case 0 -> add(I18n.get("tui.takePenalty"));
                    case 1 -> add(I18n.get("tui.activeEngines"));
                    case 2 -> add(I18n.get("tui.activeCannons"));
                }
            }
            else {
                switch (((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont()) {
                    case 0 -> add(I18n.get("tui.activeCannons"));
                    case 1 -> add(I18n.get("tui.activeEngines"));
                    case 2 -> add(I18n.get("tui.takePenalty"));
                }
            }
        }});

        switch (((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont()) {
            case 0 -> setMessage(I18n.get("tui.combatZoneFirst"));
            case 1 -> setMessage(I18n.get("tui.combatZoneSecond"));
            case 2 -> setMessage(I18n.get("tui.combatZoneThird"));
        }

    }

    /**
     * Handles the transition to a new screen based on the user's selection and the current card's state.
     * @return the next TuiScreenView to display, or this screen if no transition occurs.
     */
    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView possibleScreen = super.setNewScreen();
        if (possibleScreen != null) return possibleScreen;

        if (level == 1) {
            if (selected == 0) {
                return switch (((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont()) {
                    case 0 -> {
                        StatusEvent status = EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(MiniModel.getInstance().getUserID()));
                        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                            setMessage(((Pota) status).errorMessage());
                            yield this;
                        }
                        yield nextScreen;
                    }
                    case 1 -> new ChooseDoubleEngineCards();
                    case 2 -> new ChooseDoubleCannonsCards();
                    default -> null;
                };
            }
        }

        if (level == 2) {
            if (selected == 0) {
                return switch (((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont()) {
                    case 0 -> new ChooseDoubleCannonsCards();
                    case 1 -> new ChooseDoubleEngineCards();
                    case 2 -> {
                        StatusEvent status = EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(MiniModel.getInstance().getUserID()));
                        if (status.get().equals(MiniModel.getInstance().getErrorCode())) {
                            setMessage(((Pota) status).errorMessage());
                            yield this;
                        }
                        yield nextScreen;
                    }
                    default -> null;
                };
            }
        }

        return this;
    }

    /**
     * Returns the line to display before the user input, based on the current card's level and context.
     * @return the string to display before input.
     */
    @Override
    protected String lineBeforeInput() {
        boolean firstLevel = level == 1 && ((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont() == 0;
        boolean secondLevel = level == 2 && ((CombatZoneView) MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getCont() == 2;
        if (firstLevel || secondLevel) {
            return I18n.get("tui.leastCrew");
        }

        return super.lineBeforeInput();
    }
}
