package it.polimi.ingsw.view.tui.screens.gameScreens.cannonsActions;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;

import java.util.ArrayList;

/**
 * Screen for choosing double cannons cards in the TUI.
 * Extends {@link ManagerCannonsCards} to manage the selection of double cannons.
 */
public class ChooseDoubleCannonsCards extends ManagerCannonsCards {

    /**
     * Constructs the screen for choosing double cannons cards.
     * Initializes the list of selectable options based on the available double cannons.
     */
    public ChooseDoubleCannonsCards() {
        super(new ArrayList<>(){{
            if (cannonsIDs == null) {
                cannonsIDs = new ArrayList<>();
            }
            spaceShipView.getMapDoubleCannons().forEach(
                    (key, value) -> {
                        if (!cannonsIDs.contains(key)) {
                            add(I18n.get("tui.activateDoubleCannon", value.getRow(), value.getCol()));
                        }
                    }
            );
            add(I18n.get("common.cancel"));
            add(I18n.get("tui.done"));
        }});
    }

    /**
     * Returns the line to display before the user input.
     *
     * @return the prompt string for the user
     */
    @Override
    public String lineBeforeInput() {
        return I18n.get("tui.chooseDoubleCannons");
    }

    /**
     * Handles the logic for setting the new screen based on user selection.
     * Updates the state and navigates to the appropriate screen.
     *
     * @return the next {@link TuiScreenView} to display
     */
    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView possibleScreen = super.setNewScreen();
        if (possibleScreen != null) return possibleScreen;

        int num = (int) spaceShipView.getMapDoubleCannons().keySet().stream()
                .filter(key -> !cannonsIDs.contains(key))
                .count();

        if (selected == num) {
            destroyStatics();
            setMessage(null);
            return new ChooseDoubleCannonsCards();
        }

        if (selected == num + 1) {
            return new CannonsBatteryCards();
        }

        spaceShipView.getMapDoubleCannons().keySet().stream()
                .filter(key -> !cannonsIDs.contains(key))
                .skip(selected)
                .findFirst()
                .ifPresent(cannonsIDs::add);

        StringBuilder line = new StringBuilder();
        for (Integer ID : cannonsIDs) {
            line.append("(").append(spaceShipView.getMapDoubleCannons().get(ID).getRow()).append(" ").append(spaceShipView.getMapDoubleCannons().get(ID).getCol()).append(") ");
        }

        TuiScreenView newScreen = new ChooseDoubleCannonsCards();
        newScreen.setMessage(I18n.get("tui.activating", line.toString().trim()));
        return newScreen;
    }
}
