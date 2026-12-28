package it.polimi.ingsw.view.gui.controllers.ship;

import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.GenericComponentView;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The two boxes beside the ship, for the tiles put aside. */
class AsideTest {
    private final ComponentView first = new GenericComponentView(5, 5), second = new GenericComponentView(5, 6), third = new GenericComponentView(5, 7);
    private final List<ComponentView> empty = Arrays.asList(null, null);

    @Test
    void theFirstOneGoesInTheFirstBoxAndTheOtherIsLeftEmpty() {
        assertEquals(Arrays.asList(first, null), SpaceShipController.settle(empty, List.of(first)));
    }

    @Test
    void theSecondOneDoesNotMoveTheFirst() {
        assertEquals(List.of(first, second), SpaceShipController.settle(Arrays.asList(first, null), List.of(first, second)));
    }

    @Test
    void whenOneGoesTheOtherStaysWhereItWas() {
        List<ComponentView> after = SpaceShipController.settle(List.of(first, second), List.of(second));

        assertEquals(Arrays.asList(null, second), after);
        assertEquals(List.of(third, second), SpaceShipController.settle(after, List.of(second, third)));
    }

    @Test
    void ofTheLostOnesTheLastTwoAreShown() {
        assertEquals(List.of(third, second), SpaceShipController.settle(List.of(first, second), List.of(first, second, third)));
    }

    @Test
    void whatIsNotThereTakesNoRoom() {
        assertEquals(Arrays.asList(first, null), SpaceShipController.settle(empty, Arrays.asList(null, first, null)));
    }
}
