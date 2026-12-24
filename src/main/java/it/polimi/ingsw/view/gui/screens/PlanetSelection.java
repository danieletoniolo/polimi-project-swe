package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.planets.SelectPlanet;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.controllers.misc.CratePicker;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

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
    private static final double WIDTH = 620;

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

        VBox list = new VBox(12);
        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().add("gt-outline");
        StackPane overlay = Dialogs.show(parent, Dialogs.panel(WIDTH, title, list, cancel), true);
        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));

        for (int i = 0; i < planets.getNumberOfPlanets(); i++) {
            int planet = i;
            MarkerView taken = planets.getPlayersPositions()[planet];
            list.getChildren().add(row(planets, planet, taken, () -> {
                Dialogs.dismiss(parent, overlay);
                Requests.send(
                        () -> SelectPlanet.requester(Client.transceiver, new Object())
                                .request(new SelectPlanet(mm.getUserID(), planet)),
                        () -> landed(screen, mm),
                        screen::error);
            }));
        }
    }

    /** A planet with what is on it, which is the whole of the choice; and who got there first. */
    private static HBox row(PlanetsView planets, int planet, MarkerView taken, Runnable land) {
        Label name = new Label(I18n.get("cards.planet", planet + 1));
        name.getStyleClass().add("gt-heading");
        name.setMinWidth(Region.USE_PREF_SIZE);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        HBox row = new HBox(8, name, gap);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 12, 6, 12));
        row.getStyleClass().add("gt-chip");
        for (GoodView good : planets.getPlanet(planet)) {
            row.getChildren().add(CratePicker.picture(good, 40));
        }
        if (taken == null) {
            row.setOnMouseClicked(_ -> land.run());
        } else {
            row.getChildren().add(PlayerPlate.marker(taken, 36));
            row.setDisable(true);
        }
        return row;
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
