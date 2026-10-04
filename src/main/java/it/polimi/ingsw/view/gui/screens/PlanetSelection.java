package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.planets.SelectPlanet;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

/**
 * Choosing which planet to land on.
 * <p>
 * It was a hundred and thirty lines inside the flight screen, which carried the scaffolding of its
 * own dialog — pane, veil, bindings, two fades — and in the last of them faded in the panel that
 * shows another player's ship instead of itself.
 *
 * @author Daniele Toniolo
 */
final class PlanetSelection {
    /** The dialog's width against the design canvas. */
    private static final double WIDTH = 420;

    private PlanetSelection() {
    }

    /**
     * Asks which planet, and tells the server.
     *
     * @param screen  the flight screen, which carries on once a planet is taken
     * @param parent  the screen's root, which the dialog covers
     * @param planets the card being played
     */
    static void show(CardsGameController screen, StackPane parent, PlanetsView planets) {
        MiniModel mm = MiniModel.getInstance();

        Label title = new Label(I18n.get("cards.selectPlanet"));
        title.getStyleClass().add("gt-title-small");

        ComboBox<Integer> choice = new ComboBox<>();
        for (int i = 0; i < planets.getNumberOfPlanets(); i++) {
            choice.getItems().add(i + 1);
        }
        choice.setValue(1);
        choice.getStyleClass().add("gt-combo");
        choice.setPrefWidth(200);

        Button confirm = new Button(I18n.get("common.confirm"));
        confirm.getStyleClass().add("gt-button-confirm");

        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().addAll("gt-outline", "gt-button-compact");

        HBox buttons = new HBox(12, cancel, confirm);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(parent,
                Dialogs.panel(WIDTH, title, choice, buttons), true);

        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));
        confirm.setOnAction(_ -> {
            // Read the box now: by the time the reply lands the player may have moved it.
            int planet = choice.getValue() - 1;
            Dialogs.dismiss(parent, overlay);
            Requests.send(
                    () -> SelectPlanet.requester(Client.transceiver, new Object())
                            .request(new SelectPlanet(mm.getUserID(), planet)),
                    () -> landed(screen, mm),
                    screen::error);
        });
    }

    /** What the flight screen does once the planet is ours: the goods on it become pickable. */
    private static void landed(CardsGameController screen, MiniModel mm) {
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        PlanetsView planets = (PlanetsView) card;

        screen.goods.cardGoods().clear();
        screen.goods.cardGoods().addAll(planets.getPlanet(planets.getPlanetSelected()));

        screen.resetEffects();
        screen.resetHandlers();
        CardsGameController.resetActionState();
        CardsGameController.actionAddGoods();
        screen.react();

        screen.displayMessageInfo(I18n.get("cards.nowExchange"));
    }
}
