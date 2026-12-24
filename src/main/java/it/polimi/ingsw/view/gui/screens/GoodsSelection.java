package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.goods.ExchangeGoods;
import it.polimi.ingsw.event.game.clientToServer.goods.SwapGoods;
import it.polimi.ingsw.event.game.clientToServer.spaceship.SetPenaltyLoss;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.controllers.misc.CratePicker;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.javatuples.Triplet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Moving goods about on the flight screen: loading what the card offers, shifting crates between
 * two holds, and handing some over when a card demands it.
 * <p>
 * Each is a question or two about one hold, so there is one dialog and five ways of asking. The
 * goods go to the server as their colours; the ones to unload used to go as their positions in the
 * list, which the server read as colours all the same.
 *
 * @author Daniele Toniolo
 */
class GoodsSelection {
    /** What clicking a hold means at this moment. */
    enum Step {
        /** The first hold of a swap, and what leaves it. */
        SWAP_FROM,
        /** The second, and what comes back. */
        SWAP_WITH,
        /** What to throw out of a hold to make room for the card's goods. */
        UNLOAD,
        /** What to hand over. */
        LOSE
    }

    private static final double WIDTH = 620;

    /** The screen this belongs to, for the parts of it that stay there. */
    private final CardsGameController screen;

    /** What the current card is still offering. */
    private final List<GoodView> cardGoods = new ArrayList<>();

    /** One storage id for each good to be handed over. */
    private final List<Integer> penaltyGoods = new ArrayList<>();

    private int swapFrom = -1;
    private List<Integer> leaving = List.of();

    GoodsSelection(CardsGameController screen) {
        this.screen = screen;
    }

    /**
     * The goods the current card is offering.
     *
     * @return the list, which the screen fills in as cards are drawn
     */
    List<GoodView> cardGoods() {
        return cardGoods;
    }

    /**
     * Asks about the hold that was just clicked.
     *
     * @param storage the hold
     * @param step    what is being done with it
     */
    void showGoodsToSelect(StorageView storage, Step step) {
        List<GoodView> held = Arrays.asList(storage.getGoods());
        switch (step) {
            case SWAP_FROM -> ask("goods.selectFromFirst", "common.confirm", held, picked -> {
                swapFrom = storage.getID();
                leaving = colours(picked);
                screen.setEffectStorages(Step.SWAP_WITH);
            });
            case SWAP_WITH -> ask("goods.selectFromSecond", "common.confirm", held, picked -> swap(storage.getID(), colours(picked)));
            case UNLOAD -> ask("goods.selectDrop", "goods.drop", held, dropped ->
                    ask("goods.selectGet", "goods.pick", cardGoods, taken -> load(storage.getID(), taken, colours(dropped))));
            case LOSE -> ask("goods.selectGet", "goods.pick", held, picked -> picked.forEach(_ -> penaltyGoods.add(storage.getID())));
        }
    }

    private void ask(String question, String confirm, List<GoodView> goods, Consumer<List<GoodView>> answer) {
        Label title = new Label(I18n.get(question));
        title.getStyleClass().add("gt-heading");
        CratePicker crates = new CratePicker(goods);

        Button yes = new Button(I18n.get(confirm));
        yes.getStyleClass().add("gt-button-confirm");
        Button no = new Button(I18n.get("common.cancel"));
        no.getStyleClass().add("gt-outline");
        HBox buttons = new HBox(16, no, yes);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(screen.parent, Dialogs.panel(WIDTH, title, crates, buttons), true);
        no.setOnAction(_ -> Dialogs.dismiss(screen.parent, overlay));
        yes.setOnAction(_ -> {
            Dialogs.dismiss(screen.parent, overlay);
            answer.accept(crates.picked());
        });
    }

    private static List<Integer> colours(List<GoodView> goods) {
        return new ArrayList<>(goods.stream().map(GoodView::getValue).toList());
    }

    private void swap(int with, List<Integer> coming) {
        int from = swapFrom;
        List<Integer> going = leaving;
        Requests.send(
                () -> SwapGoods.requester(Client.transceiver, new Object()).request(new SwapGoods(screen.mm.getUserID(), from, with, going, coming)),
                screen::resetEffects,
                screen::error);
    }

    private void load(int storage, List<GoodView> taken, List<Integer> dropped) {
        List<Triplet<List<Integer>, List<Integer>, Integer>> exchange = new ArrayList<>(List.of(new Triplet<>(colours(taken), dropped, storage)));
        Requests.send(
                () -> ExchangeGoods.requester(Client.transceiver, new Object()).request(new ExchangeGoods(screen.mm.getUserID(), exchange)),
                () -> {
                    screen.resetEffects();
                    screen.resetHandlers();
                    // One crate each: taking one green must not clear the card of its greens.
                    taken.forEach(cardGoods::remove);
                },
                screen::error);
    }

    /** Offers the two buttons for paying in goods. */
    void activePenaltyGoods() {
        Button choose = new Button(I18n.get("goods.choosePenalty"));
        choose.getStyleClass().add("gt-button");
        choose.setOnMouseClicked(_ -> screen.setEffectStorages(Step.LOSE));

        Button send = new Button(I18n.get("goods.sendPenalty"));
        send.getStyleClass().add("gt-button-confirm");
        send.setOnMouseClicked(_ -> {
            // What was picked goes with this request and no other: left in the list, it would be
            // offered again with the next penalty.
            List<Integer> lost = new ArrayList<>(penaltyGoods);
            penaltyGoods.clear();
            Requests.send(
                    () -> SetPenaltyLoss.requester(Client.transceiver, new Object()).request(new SetPenaltyLoss(screen.mm.getUserID(), 0, lost)),
                    screen.thenEndTurn(() -> {
                        screen.resetHandlers();
                        screen.resetEffects();
                    }),
                    screen::error);
        });

        screen.onScreenButtons.add(choose);
        screen.onScreenButtons.add(send);
    }
}
