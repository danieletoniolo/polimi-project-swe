package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.utils.Highlight;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.controllers.components.BatteryController;
import it.polimi.ingsw.view.gui.controllers.components.CabinController;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.cards.*;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.controllers.misc.Die;
import it.polimi.ingsw.view.gui.controllers.misc.OtherPlayerOverlay;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import org.javatuples.Pair;

import java.net.URL;
import java.util.function.Supplier;
import java.util.function.Consumer;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Controller for the main game screen in the GUI.
 * Handles user interactions, updates the view based on the MiniModel, and manages game actions.
 */
public class CardsGameController implements MiniModelObserver, Initializable {
    /**
     * Current state of the user's action in the game.
     */
    static private ActionState actionState = ActionState.RESET;

    /**
     * Whether what ends the turn is on its way to the server. Until it answers there is nothing to
     * press: a second click used to be a second request, and a hit taken twice.
     */
    static private boolean sent;

    /** Main parent container for the game screen. */
    @FXML StackPane parent;

    /** What the player is picking from the current card; see {@link GoodsSelection}. */
    final GoodsSelection goods = new GoodsSelection(this);
    /** Group used for resizing the main content. */
    @FXML private Group resizeGroup;
    /** Main vertical box layout for the game UI. */
    @FXML private Pane hud;
    /** StackPane displaying the current card. */
    @FXML private StackPane currentCard;
    /** StackPane displaying the game board. */
    @FXML private StackPane board;
    /** StackPane displaying the client's spaceship. */
    @FXML private StackPane clientSpaceShip;
    /** HBox containing the lower action buttons. */
    @FXML private HBox lowerHBox;

    /** Whose turn it is, what they are asked for, and what the last roll was. */
    @FXML private Label turnLabel;
    @FXML private Label orderLabel;
    @FXML private HBox dice;

    /** Everybody in the flight, richest information first. */
    @FXML private VBox plates;


    /** Pane for displaying another player's spaceship. */
    private StackPane newOtherPlayerPane;

    /** Reference to the MiniModel singleton instance. */
    final MiniModel mm = MiniModel.getInstance();

    /** Double cannons to fire, picked once each. */
    final ShipSelection cannons = ShipSelection.once(part -> part.getType() == ComponentTypeView.DOUBLE_CANNON, Color.PURPLE).onChange(this::showPower);

    /** Double engines to light, picked once each. */
    final ShipSelection engines = ShipSelection.once(part -> part.getType() == ComponentTypeView.DOUBLE_ENGINE, Color.YELLOW).onChange(this::showPower);

    /** Batteries to spend, picked once per charge; each pick dims one of the tile's charges. */
    final ShipSelection batteries = new ShipSelection(part -> part.getType() == ComponentTypeView.BATTERY, Color.GREEN,
            part -> ((BatteryView) part).getNumberOfBatteries(),
            part -> ((BatteryController) Nodes.of(part).getValue1()).setOpacity(),
            part -> ((BatteryController) Nodes.of(part).getValue1()).removeOpacity()).onChange(this::showPower).sounds(Sound.CHARGE);

    /** Crew to give up, picked once per crew member aboard each cabin. */
    final ShipSelection cabins = new ShipSelection(part -> part.getType() == ComponentTypeView.CABIN, Color.BLUE,
            part -> ((CabinView) part).getCrewNumber(),
            part -> ((CabinController) Nodes.of(part).getValue1()).setOpacity(),
            part -> ((CabinController) Nodes.of(part).getValue1()).removeOpacity()).sounds(Sound.HATCH);

    /** What is switched on aboard. */
    private final ShipSystems systems = new ShipSystems(this);

    /** What the route is about. */
    private final FlightBriefing briefing = new FlightBriefing(systems);

    /** The buttons for each thing the player can be asked to do. */
    private final FlightButtons buttons = new FlightButtons(this);

    /** Flag indicating if card goods need to be updated. */
    private boolean changeCardGoods = true;

    /** Current length of the deck, used to detect changes. */
    private int deckLen = -1;

    /** List of buttons currently displayed on the screen. */
    ArrayList<Button> onScreenButtons = new ArrayList<>();

    /**
     * Initializes the main game screen controller.
     * Sets up the background, aligns UI components, and prepares the initial state of the view.
     *
     * @param url The location used to resolve relative paths for the root object, or null if not known.
     * @param resourceBundle The resources used to localize the root object, or null if not localized.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.FLIGHT);

        Scaling.attach(parent, resizeGroup);
        Animations.drift(clientSpaceShip);
    }


    /**
     * Reacts to changes in the MiniModel and updates the GUI accordingly.
     * This method is called when the observed MiniModel notifies its observers.
     * All UI updates are executed on the JavaFX Application Thread.
     */
    @Override
    public void react() {
        GuiManager.redraw(this, () -> {

            try {

                if (deckLen == -1) {
                    deckLen = mm.getShuffledDeckView().getDeck().size();
                    resetHandlers();
                    resetEffects();
                } else {
                    if (deckLen != mm.getShuffledDeckView().getDeck().size()) {
                        changeCardGoods = true;
                        deckLen = mm.getShuffledDeckView().getDeck().size();
                        resetHandlers();
                        resetEffects();
                        FlightHits.forget();
                    }
                }

                onScreenButtons.clear();

                CardView card = mm.getShuffledDeckView().getDeck().peek();
                if (!sent) {
                    buttons.addFor(actionState, card);
                }

                if (changeCardGoods) {
                    goods.cardGoods().clear();
                    switch (card.getCardViewType()) {
                        case PLANETS:
                            goods.cardGoods().addAll(((PlanetsView) card).getPlanet(((PlanetsView) card).getPlanetSelected()));
                            break;
                        case SMUGGLERS:
                            goods.cardGoods().addAll(((SmugglersView) card).getGoods());
                            break;
                        case ABANDONEDSTATION:
                            goods.cardGoods().addAll(((AbandonedStationView) card).getGoods());
                            break;
                    }
                    changeCardGoods = false;
                }

                if (!sent && actionState != ActionState.WAITING && actionState != ActionState.FORCE_GIVE_UP && card.getCardViewType() != CardViewType.METEORSSWARM && card.getCardViewType() != CardViewType.EPIDEMIC) {
                    buttons.giveUpByChoice();
                }

                showButtons();
                showPlayers();
                showOrders();

                clientSpaceShip.getChildren().clear();
                Pair<Node, SpaceShipController> ship = Nodes.of(mm.getClientPlayer().getShip());
                clientSpaceShip.getChildren().add(ship.getValue0());

                board.getChildren().clear();
                board.getChildren().add(Nodes.of(mm.getBoardView()).getValue0());

                currentCard.getChildren().setAll(Nodes.of(mm.getShuffledDeckView().getDeck().peek()).getValue0());
                showPower();
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("CardsGameController.react() failed: " + e, true);
            }
        });
    }

    /**
     * Puts the screen in the state a prompt asks for; a prompt that asks for nothing changes nothing.
     *
     * @param prompt what the player is now being asked to do
     */
    static public void ask(FlightPrompt prompt) {
        if (prompt.state() != null) {
            become(prompt.state());
        }
    }

    /** How much the last penalty asks for, of whatever the state says is to be given up. */
    static private int owed;

    /**
     * How much of what is asked for next has to be given up.
     *
     * @param amount how many crew members, goods or batteries
     */
    static public void owes(int amount) {
        owed = amount;
    }

    /**
     * How much there is to give up: as much as is asked for, or all that is left of it.
     *
     * @return 0 if there is nothing to pay with, and the turn can only end
     */
    int due() {
        SpaceShipView ship = mm.getClientPlayer().getShip();
        int aboard = switch (actionState) {
            case DISCARD_CABINS -> ship.getMapCabins().values().stream().mapToInt(CabinView::getCrewNumber).sum();
            case DISCARD_BATTERIES -> ship.getMapBatteries().values().stream().mapToInt(BatteryView::getNumberOfBatteries).sum();
            case DISCARD_GOODS -> (int) ship.getMapStorages().values().stream()
                    .flatMap(storage -> Arrays.stream(storage.getGoods())).filter(Objects::nonNull).count();
            default -> 0;
        };
        return Math.min(owed, aboard);
    }

    /** What is asked of the player from now on; whatever was on its way has had its answer. */
    static private void become(ActionState state) {
        actionState = state;
        sent = false;
    }

    /**
     * Sets the action state to FORCE_GIVE_UP, indicating the player is giving up.
     */
    static public void actionGiveUp() { become(ActionState.FORCE_GIVE_UP); }

    /**
     * Sets the action state to ROLL_DICE, indicating the player should roll the dice.
     */
    static public void actionRollDice() {
        become(ActionState.ROLL_DICE);
    }

    /**
     * Sets the action state to PROTECTION_NOT_POSSIBLE, indicating protection is not possible.
     */
    static public void actionCantProtect() {
        become(ActionState.PROTECTION_NOT_POSSIBLE);
    }

    /**
     * Sets the action state to PROTECTION_NOT_REQUIRED, indicating protection is not required.
     */
    static public void actionProtectionNotRequired() {
        become(ActionState.PROTECTION_NOT_REQUIRED);
    }

    /**
     * Sets the action state to SELECT_ENGINES, indicating the player should select engines.
     */
    static public void actionEngine() {
        become(ActionState.SELECT_ENGINES);
    }

    /**
     * Sets the action state to SELECT_CANNONS, indicating the player should select cannons.
     */
    static public void actionCannon() {
        become(ActionState.SELECT_CANNONS);
    }

    /**
     * Keeps the tile the server named with a hit.
     *
     * @param tile where it lands, or the cannon that can stop it; nothing if it does no harm
     */
    static public void hitNames(Integer tile) {
        ShipSystems.hitNames(tile);
    }

    /**
     * Holds something back until the shots this player has just fired have landed.
     *
     * @param then what to do
     */
    static public void whenShotsLand(Runnable then) {
        ShipSystems.whenShotsLand(then);
    }

    /**
     * Sets the action state to SELECT_SHIELD, indicating the player should select shield.
     */
    static public void actionShield() {
        become(ActionState.SELECT_SHIELD);
    }

    /**
     * Sets the action state to SELECT_PLANET, indicating the player should select a planet.
     */
    static public void actionPlanets() {
        become(ActionState.SELECT_PLANET);
    }

    /**
     * Sets the action state to SELECT_GOODS, indicating the player should select goods.
     */
    static public void actionAddGoods() {
        become(ActionState.SELECT_GOODS);
    }

    /**
     * Sets the action state to DISCARD_GOODS, indicating the player should discard goods.
     */
    static public void actionDiscardGoods() {
        become(ActionState.DISCARD_GOODS);
    }

    /**
     * Sets the action state to SELECT_ACCEPT, indicating the player should accept the current action.
     */
    static public void actionAccept() {
        become(ActionState.SELECT_ACCEPT);
    }

    /**
     * Sets the action state to DISCARD_CABINS, indicating the player should discard cabins.
     */
    static public void actionCabins() {
        become(ActionState.DISCARD_CABINS);
    }

    /**
     * Sets the action state to DISCARD_BATTERIES, indicating the player should discard batteries.
     */
    static public void actionDiscardBatteries() {
        become(ActionState.DISCARD_BATTERIES);
    }

    /**
     * Sets the action state to SELECT_FRAGMENT, indicating the player should select a fragment.
     */
    static public void actionFragments() {
        become(ActionState.SELECT_FRAGMENT);
    }

    /**
     * Sets the action state to WAITING, indicating the player is waiting for the next action.
     */
    static public void waitingActionState() {
        become(ActionState.WAITING);
    }

    /**
     * Resets the action state to RESET, returning to the default state.
     */
    static public void resetActionState() {
        become(ActionState.RESET);
    }

    /**
     * Displays an informational message to the user in the GUI.
     *
     * @param message The message to be shown.
     */
    public void displayMessageInfo(String message) {
        MessageController.showInfoMessage(message);
    }

    /**
     * Applies a visual effect to Storage components in the player's spaceship.
     *
     * @param step what clicking one of them will mean
     */
    void setEffectStorages(GoodsSelection.Step step) {
        for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView component : row) {
                if (component != null) {
                    if (component.getType() == ComponentTypeView.STORAGE) {
                        Node node = Nodes.of(component).getValue0();

                        node.setEffect(Highlight.glow(Color.WHITE));

                        node.setOnMouseClicked(_ -> {
                            goods.showGoodsToSelect(((StorageView) component), step);
                        });
                    }
                }
            }
        }
    }

    /**
     * Displays the spaceship of another player in a new overlay pane.
     * This method creates and shows a StackPane containing the selected player's spaceship,
     * allowing the user to view other players' ships during the game.
     *
     * @param player The PlayerDataView representing the player whose spaceship is to be displayed.
     */
    /** Everybody's plate, the player's own first; the one being waited for is lit. */
    private void showPlayers() {
        PlayerDataView playing = mm.getCurrentPlayer();
        plates.getChildren().setAll(PlayerPlate.full(mm.getClientPlayer(), playing == mm.getClientPlayer(), null));
        for (PlayerDataView player : mm.getOtherPlayers()) {
            plates.getChildren().add(PlayerPlate.full(player, playing == player, () -> showOtherPlayer(player)));
        }
    }

    /** Says what the game is waiting for, for as long as it is waiting. */
    private void showOrders() {
        PlayerDataView playing = mm.getCurrentPlayer();
        // Under a rain of meteors everybody has something to answer, whoever is throwing the dice.
        boolean others = playing == null || playing == mm.getClientPlayer();
        turnLabel.setText(actionState != ActionState.WAITING ? I18n.get("turn.yours")
                : others ? I18n.get("turn.others") : I18n.get("turn.waiting", playing.getUsername()));

        String order = actionState.order();
        orderLabel.setText(order == null ? "" : I18n.get(order));
        if (actionState == ActionState.DISCARD_CABINS || actionState == ActionState.DISCARD_GOODS || actionState == ActionState.DISCARD_BATTERIES) {
            orderLabel.setText(due() == 0 ? I18n.get("penalty.nothingLeft") : I18n.get("penalty.owed", I18n.get(order).replaceAll("\\.$", ""), due()));
        }
        orderLabel.setManaged(order != null);

        dice.getChildren().clear();
        if (mm.getDice() != null) {
            dice.getChildren().addAll(new Die(mm.getDice().getValue0()), new Die(mm.getDice().getValue1()));
        }
    }

    private void showOtherPlayer(PlayerDataView player) {
        newOtherPlayerPane = OtherPlayerOverlay.show(parent, hud, player, this::hideOptions);
    }

    /**
     * Puts away the given options pane.
     *
     * @param pane The StackPane to put away.
     */
    void hideOptions(StackPane pane) {
        Dialogs.dismiss(parent, pane);
    }

    /** What is running on the ship, and what the route says of it, follow the card and the picks so far. */
    private void showPower() {
        systems.update(actionState);
        if (!mm.getShuffledDeckView().getDeck().isEmpty()) {
            Nodes.of(mm.getBoardView()).getValue1().brief(briefing.at(actionState, mm.getShuffledDeckView().getDeck().peek()));
        }
    }

    /** What was switched on has been accepted by the server, and is used. */
    void usePower() {
        systems.release(actionState);
    }

    /**
     * Stops offering anything on the ship to be clicked, but keeps what has been picked.
     */
    void resetHandlers() {
        cannons.withdraw();
        engines.withdraw();
        batteries.withdraw();
        cabins.withdraw();
        resetHandlersStorages();
    }

    /**
     * Forgets what has been picked on the ship, and puts the picked parts back as they looked.
     */
    void resetEffects() {
        cannons.cancel();
        engines.cancel();
        batteries.cancel();
        cabins.cancel();
    }

    /**
     * Resets all event handlers for storage components in the player's spaceship.
     * Iterates through all storages and removes any mouse click event handlers and effects.
     */
    private void resetHandlersStorages() {
        mm.getClientPlayer().getShip().getMapStorages().values().forEach(storage -> {
            Node node = Nodes.of(storage).getValue0();
            node.setOnMouseClicked(null);
            node.setEffect(null);
            node.setDisable(false);
        });
    }

    /**
     * Displays an error message in the GUI using the MessageController.
     * Extracts the error message from the given StatusEvent, casting it to Pota.
     * What was picked stays picked: one battery short is one more to pick, not all of them again.
     *
     * @param status the StatusEvent containing the error information
     */
    void error(StatusEvent status) {
        MessageController.showErrorMessage(((Pota) status).errorMessage());
    }
    


    /**
     * Activates the buttons for selecting goods to exchange or pick up.
     * Creates and manages the UI elements that allow the user to interact with goods during their turn.
     */
    public void activeGoodsButtons() {
        // ExchangeGoods
        Button exchangeGoods = new Button(I18n.get("cards.exchangeGoods"));
        Button swapGoods = new Button(I18n.get("cards.swapGoods"));
        exchangeGoods.getStyleClass().add("gt-button-confirm");
        swapGoods.getStyleClass().add("gt-button");

        exchangeGoods.setOnMouseClicked(_ -> setEffectStorages(GoodsSelection.Step.UNLOAD));

        // Swaps from storage
        swapGoods.setOnMouseClicked(_ -> setEffectStorages(GoodsSelection.Step.SWAP_FROM));

        onScreenButtons.add(exchangeGoods);
        onScreenButtons.add(swapGoods);
    }

    /**
     * Clears all buttons from the lowerHBox container.
     * This method is typically called before adding new buttons to the UI.
     */
    private void showButtons() {
        ActionBar.fill(lowerHBox, onScreenButtons);
    }

    /**
     * Does the last thing of a turn, then ends it and runs {@code afterwards}.
     * <p>
     * Most actions on this screen are followed by ending the turn and putting the screen back,
     * which was written out in full at every one of them, nested two ifs deep.
     *
     * @param action     what to ask before the turn ends, or null to only end it
     * @param agreed     what to do as soon as that is agreed
     * @param afterwards what to do once the turn has ended
     */
    void takeTurn(Supplier<StatusEvent> action, Runnable agreed, Runnable afterwards) {
        sent = true;
        react();
        Consumer<StatusEvent> refused = status -> {
            sent = false;
            error(status);
            react();
        };
        Runnable end = () -> Requests.send(
                () -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                () -> {
                    afterwards.run();
                    if (sent) {
                        turnTaken();
                    }
                },
                status -> {
                    // What came before was agreed, so what was picked for it has been spent.
                    resetEffects();
                    refused.accept(status);
                });
        if (action == null) {
            end.run();
        } else {
            Requests.send(action, () -> {
                agreed.run();
                end.run();
            }, refused);
        }
    }

    /**
     * The turn has ended and nobody has said what comes next: where everybody plays at once it is
     * up to the others, and on any other card it is still up to this player.
     */
    private void turnTaken() {
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        boolean together = card != null && (card.getCardViewType() == CardViewType.METEORSSWARM || card.getCardViewType() == CardViewType.EPIDEMIC);
        become(together || actionState == ActionState.FORCE_GIVE_UP ? ActionState.WAITING : actionState);
        react();
    }
}
