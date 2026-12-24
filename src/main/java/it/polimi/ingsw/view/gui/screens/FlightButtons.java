package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.dice.RollDice;
import it.polimi.ingsw.event.game.clientToServer.energyUse.UseCannons;
import it.polimi.ingsw.event.game.clientToServer.energyUse.UseEngines;
import it.polimi.ingsw.event.game.clientToServer.energyUse.UseShield;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.player.GiveUp;
import it.polimi.ingsw.event.game.clientToServer.player.Play;
import it.polimi.ingsw.event.game.clientToServer.spaceship.ChooseFragment;
import it.polimi.ingsw.event.game.clientToServer.spaceship.SetPenaltyLoss;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Highlight;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CardViewType;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import org.javatuples.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The buttons of the flight screen, for whatever the player is being asked to do right now.
 * <p>
 * Each state of the flight — fire the cannons, give up crew, roll the dice — has its own row of
 * buttons, and each button its own request to the server. They used to be twenty methods in the
 * middle of the screen's controller, next to the code that draws it. The screen now only says
 * which state it is in, and this puts up the buttons that go with it.
 *
 * @author Daniele Toniolo
 */
final class FlightButtons {
    /** What the batteries are being picked for. */
    private enum Batteries {
        /** To power double cannons or double engines. */
        TO_POWER,
        /** To give up as a penalty. */
        TO_LOSE,
        /** To raise a shield. */
        FOR_SHIELD
    }

    /** One colour per fragment of a broken ship, so the player can tell them apart. */
    private static final List<Color> FRAGMENTS = List.of(
            Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.ORANGE, Color.PURPLE, Color.PINK,
            Color.BROWN, Color.GRAY, Color.BLACK, Color.WHITE, Color.CYAN, Color.MAGENTA, Color.LIME,
            Color.OLIVE, Color.NAVY, Color.TEAL, Color.MAROON, Color.AQUA, Color.GOLD, Color.SILVER,
            Color.CORAL, Color.INDIGO, Color.VIOLET, Color.KHAKI, Color.TURQUOISE, Color.SALMON);

    private final CardsGameController screen;
    private final MiniModel mm = MiniModel.getInstance();

    FlightButtons(CardsGameController screen) {
        this.screen = screen;
    }

    /**
     * Puts up the buttons for that state of the flight.
     *
     * @param state what the player is being asked to do
     * @param card the card being played
     */
    void addFor(ActionState state, CardView card) {
        switch (state) {
            case SELECT_ENGINES -> {
                engines();
                batteries(Batteries.TO_POWER);
            }
            case SELECT_CANNONS -> {
                cannons();
                batteries(Batteries.TO_POWER);
            }
            case SELECT_ACCEPT -> {
                accept(card);
                endTurn();
            }
            case SELECT_PLANET -> {
                selectPlanet();
                endTurn();
            }
            case SELECT_GOODS -> {
                screen.activeGoodsButtons();
                endTurn();
            }
            case SELECT_SHIELD -> {
                batteries(Batteries.FOR_SHIELD);
                shield();
            }
            case SELECT_FRAGMENT -> fragments();
            case DISCARD_GOODS -> {
                screen.goods.activePenaltyGoods();
                // On a slavers card the battery buttons come too, as they always have; nothing
                // written down says why only that card.
                if (card.getCardViewType() == CardViewType.SLAVERS) {
                    batteries(Batteries.TO_LOSE);
                    endTurn();
                }
            }
            case DISCARD_BATTERIES -> {
                batteries(Batteries.TO_LOSE);
                endTurn();
            }
            case DISCARD_CABINS -> cabins();
            case ROLL_DICE -> rollDice();
            case PROTECTION_NOT_POSSIBLE -> cantProtect();
            case FORCE_GIVE_UP -> giveUp(true);
            case RESET, PROTECTION_NOT_REQUIRED -> endTurn();
            case WAITING -> {
            }
        }
    }

    /** The "give up" that is always on offer, as long as there is a choice in the matter. */
    void giveUpByChoice() {
        giveUp(false);
    }

    private void add(Button... buttons) {
        screen.onScreenButtons.addAll(List.of(buttons));
    }

    /** Amber: moves the game on. */
    private Button button(String key, Runnable onClick) {
        return button(key, "gt-button", onClick);
    }

    /** Green: commits to something that cannot be taken back. */
    private Button commit(String key, Runnable onClick) {
        return button(key, "gt-button-confirm", onClick);
    }

    /** Steel: takes back a choice. */
    private Button undo(String key, Runnable onClick) {
        return button(key, "gt-outline", onClick);
    }

    private Button button(String key, String kind, Runnable onClick) {
        Button button = new Button(I18n.get(key));
        button.getStyleClass().add(kind);
        button.setOnMouseClicked(_ -> onClick.run());
        return button;
    }

    /** Puts the ship back as it was after an action has gone through. */
    private void putTheShipBack() {
        screen.resetHandlers();
        screen.resetEffects();
    }

    private void cannons() {
        add(button("cards.selectCannons", () -> {
                    screen.resetHandlers();
                    screen.cannons.offer();
                }),
                undo("cards.cancelCannons", screen.cannons::cancel));
    }

    private void engines() {
        add(button("cards.selectEngines", () -> {
                    screen.resetHandlers();
                    screen.engines.offer();
                }),
                undo("cards.cancelEngines", screen.engines::cancel));
    }

    private void batteries(Batteries purpose) {
        add(button("cards.selectBatteries", () -> {
                    screen.resetHandlers();
                    screen.batteries.offer();
                    screen.displayMessageInfo(I18n.get("cards.nowSelectBatteries"));
                }),
                undo("cards.cancelBatteries", screen.batteries::cancel));

        switch (purpose) {
            case TO_POWER -> add(commit("cards.active", this::power));
            case TO_LOSE -> add(commit("cards.sendBatteries", () -> {
                List<Integer> batteries = new ArrayList<>(screen.batteries.ids());
                Requests.send(
                        () -> SetPenaltyLoss.requester(Client.transceiver, new Object()).request(new SetPenaltyLoss(mm.getUserID(), 1, batteries)),
                        this::putTheShipBack,
                        screen::error);
            }));
            case FOR_SHIELD -> {
            }
        }
    }

    /**
     * Fires the cannons or lights the engines picked, with the batteries picked. Which of the two
     * depends on the card, and in a combat zone on which of its phases is being played.
     */
    private void power() {
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        // Copied now: the request goes out on another thread, after the picks may have been reset.
        // Plain lists, as they always were: what the server does with them is not this class's business.
        List<Integer> cannons = new ArrayList<>(screen.cannons.ids());
        List<Integer> engines = new ArrayList<>(screen.engines.ids());
        List<Integer> batteries = new ArrayList<>(screen.batteries.ids());
        Supplier<StatusEvent> action = null;
        switch (card.getCardViewType()) {
            case SLAVERS:
            case SMUGGLERS:
            case PIRATES:
            case COMBATZONE:
                int combatZonePhase = mm.getCombatZonePhase();
                if ((combatZonePhase == 0 && card.getLevel() == 2) ||
                        (combatZonePhase == 2 && card.getLevel() == 1) ||
                        (card.getCardViewType() != CardViewType.COMBATZONE)) {
                    action = () -> UseCannons.requester(Client.transceiver, new Object()).request(new UseCannons(mm.getUserID(), cannons, batteries));
                    break;
                }
            case OPENSPACE:
                action = () -> UseEngines.requester(Client.transceiver, new Object()).request(new UseEngines(mm.getUserID(), engines, batteries));
                break;
        }
        Runnable endTurn = screen.thenEndTurn(this::putTheShipBack);
        // No branch matched: the turn still ends, as it always did.
        if (action == null) {
            endTurn.run();
        } else {
            Requests.send(action, () -> {
                screen.usePower();
                endTurn.run();
            }, screen::error);
        }
    }

    private void cabins() {
        // Giving up crew is the only thing to do here, so the cabins are on offer straight away.
        screen.cabins.offer();
        add(undo("cards.cancelCrew", screen.cabins::cancel),
                commit("cards.sendCrew", () -> {
                    List<Integer> cabins = new ArrayList<>(screen.cabins.ids());
                    Requests.send(
                            () -> SetPenaltyLoss.requester(Client.transceiver, new Object()).request(new SetPenaltyLoss(mm.getUserID(), 2, cabins)),
                            screen.thenEndTurn(this::putTheShipBack),
                            screen::error);
                }));
    }

    private void shield() {
        add(commit("cards.activeShield", () -> {
            // No battery picked is still an answer: -1 tells the server the shield stays down.
            List<Integer> batteries = new ArrayList<>(screen.batteries.ids().isEmpty() ? List.of(-1) : screen.batteries.ids());
            Requests.send(
                    () -> UseShield.requester(Client.transceiver, new Object()).request(new UseShield(mm.getUserID(), batteries)),
                    () -> {
                        screen.usePower();
                        screen.thenEndTurn(this::putTheShipBack).run();
                    },
                    screen::error);
        }));
    }

    private void rollDice() {
        add(commit("cards.rollDice", () -> Requests.send(
                () -> RollDice.requester(Client.transceiver, new Object()).request(new RollDice(mm.getUserID())),
                screen.thenEndTurn(this::putTheShipBack),
                screen::error)));
    }

    /** Nothing can stop the next hit: declining to protect ends the turn, ready for it. */
    private void cantProtect() {
        add(button("cards.endTurn", () -> Requests.send(
                () -> UseShield.requester(Client.transceiver, new Object()).request(new UseShield(mm.getUserID(), new ArrayList<>(List.of(-1)))),
                screen.thenEndTurn(this::putTheShipBack),
                screen::error)));
    }

    private void endTurn() {
        add(button("cards.endTurn", () -> Requests.send(
                () -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                () -> screen.displayMessageInfo(I18n.get("cards.turnEnded")),
                screen::error)));
    }

    private void selectPlanet() {
        add(button("cards.choosePlanetMenu",
                () -> PlanetSelection.show(screen, screen.parent, (PlanetsView) mm.getShuffledDeckView().getDeck().peek())));
    }

    /**
     * Takes the card, then moves on to what taking it means: a planet to land on, crew to leave
     * behind, or goods to load. Each says so in its own words; all of them used to say "choose
     * a planet".
     */
    private void accept(CardView card) {
        add(commit("cards.accept", () -> Requests.send(
                () -> Play.requester(Client.transceiver, new Object()).request(new Play(mm.getUserID())),
                () -> {
                    putTheShipBack();
                    CardsGameController.resetActionState();
                    String next = switch (card.getCardViewType()) {
                        case PLANETS -> {
                            CardsGameController.actionPlanets();
                            yield "cards.nowSelectPlanet";
                        }
                        case ABANDONEDSHIP -> {
                            CardsGameController.actionCabins();
                            yield "cards.nowSelectCrew";
                        }
                        case SMUGGLERS, ABANDONEDSTATION -> {
                            CardsGameController.actionAddGoods();
                            yield "cards.nowExchange";
                        }
                        default -> null;
                    };
                    screen.react();
                    if (next != null) {
                        screen.displayMessageInfo(I18n.get(next));
                    }
                },
                screen::error)));
    }

    /** A broken ship: each piece that could fly on lights up in its own colour, and a click keeps it. */
    private void fragments() {
        add(button("cards.chooseFragments", () -> {
            int i = 0;
            for (List<Pair<Integer, Integer>> group : mm.getClientPlayer().getShip().getFragments()) {
                for (Pair<Integer, Integer> cell : group) {
                    Node node = Nodes.of(mm.getClientPlayer().getShip().getComponent(cell.getValue0(), cell.getValue1())).getValue0();
                    node.setEffect(Highlight.glow(FRAGMENTS.get(i % FRAGMENTS.size())));
                    int fragment = i;
                    node.setOnMouseClicked(_ -> Requests.send(
                            () -> ChooseFragment.requester(Client.transceiver, new Object()).request(new ChooseFragment(mm.getUserID(), fragment)),
                            screen.thenEndTurn(() -> {
                                putTheShipBack();
                                clearFragments();
                            }),
                            screen::error));
                }
                i++;
            }
        }));
    }

    private void clearFragments() {
        for (List<Pair<Integer, Integer>> group : mm.getClientPlayer().getShip().getFragments()) {
            for (Pair<Integer, Integer> cell : group) {
                Node fragment = Nodes.of(mm.getClientPlayer().getShip().getComponent(cell.getValue0(), cell.getValue1())).getValue0();
                if (fragment != null) {
                    fragment.setOpacity(1.0);
                    fragment.setOnMouseClicked(null);
                    fragment.setEffect(null);
                    fragment.setDisable(false);
                }
            }
        }
    }

    private void giveUp(boolean forced) {
        add(button("cards.giveUp", "gt-button-danger", () -> Requests.send(
                () -> GiveUp.requester(Client.transceiver, new Object()).request(new GiveUp(mm.getUserID())),
                // Giving up under duress also ends the turn; giving up by choice does not.
                forced ? screen.thenEndTurn(this::putTheShipBack) : this::putTheShipBack,
                screen::error)));
    }
}
