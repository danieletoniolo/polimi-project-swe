import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * What the flight screen offers in each of its states, and what clicking on the ship does there.
 *
 * The flight screen has no tests and sixteen states. This drives the real screen, with real mouse
 * events, and writes down what it sees: the buttons, which parts of the ship light up, what is
 * selected after a few clicks, what a "cancel" leaves behind. Nothing is sent to a server: the
 * buttons that would send something are never pressed. Run it before and after changing the
 * screen, and compare.
 *
 *   java -cp target/libs/Client.jar tools/preview/FlightProbe.java > before.txt
 */
public class FlightProbe {
    private static Stage stage;
    private static Object controller;
    private static Parent root;

    public static void main(String[] args) throws Exception {
        I18n.setLocale(Locale.ITALIAN);
        Fixtures.populate();
        CountDownLatch up = new CountDownLatch(1);
        Platform.startup(up::countDown);
        up.await();

        Map<String, Runnable> states = new LinkedHashMap<>();
        states.put("RESET", CardsGameController::resetActionState);
        states.put("WAITING", CardsGameController::waitingActionState);
        states.put("FORCE_GIVE_UP", CardsGameController::actionGiveUp);
        states.put("ROLL_DICE", CardsGameController::actionRollDice);
        states.put("PROTECTION_NOT_POSSIBLE", CardsGameController::actionCantProtect);
        states.put("PROTECTION_NOT_REQUIRED", CardsGameController::actionProtectionNotRequired);
        states.put("SELECT_ACCEPT", CardsGameController::actionAccept);
        states.put("SELECT_CANNONS", CardsGameController::actionCannon);
        states.put("SELECT_ENGINES", CardsGameController::actionEngine);
        states.put("SELECT_PLANET", CardsGameController::actionPlanets);
        states.put("SELECT_GOODS", CardsGameController::actionAddGoods);
        states.put("SELECT_SHIELD", CardsGameController::actionShield);
        states.put("SELECT_FRAGMENT", CardsGameController::actionFragments);
        states.put("DISCARD_CABINS", CardsGameController::actionCabins);
        states.put("DISCARD_GOODS", CardsGameController::actionDiscardGoods);
        states.put("DISCARD_BATTERIES", CardsGameController::actionDiscardBatteries);

        for (Map.Entry<String, Runnable> state : states.entrySet()) {
            open(state.getValue());
            System.out.println("== " + state.getKey());
            System.out.println("   pulsanti: " + fx(FlightProbe::buttons));
            System.out.println("   accesi:   " + fx(FlightProbe::lit));
        }

        System.out.println();
        selection("CANNONI", CardsGameController::actionCannon, "cards.selectCannons", "cards.cancelCannons",
                ComponentTypeView.DOUBLE_CANNON, 1, "Cannons");
        selection("MOTORI", CardsGameController::actionEngine, "cards.selectEngines", "cards.cancelEngines",
                ComponentTypeView.DOUBLE_ENGINE, 1, "Engines");
        selection("BATTERIE", CardsGameController::actionCannon, "cards.selectBatteries", "cards.cancelBatteries",
                ComponentTypeView.BATTERY, 4, "Batteries");
        selection("CABINE", CardsGameController::actionCabins, null, "cards.cancelCrew",
                ComponentTypeView.CABIN, 3, "Cabins");

        Platform.exit();
        System.exit(0);
    }

    /** A selection, end to end: start it, click, cancel, start again and click once. */
    private static void selection(String name, Runnable state, String start, String cancel,
                                  ComponentTypeView type, int clicks, String field) throws Exception {
        open(state);
        System.out.println("== " + name);
        if (start != null) {
            fx(() -> press(I18n.get(start)));
        }
        System.out.println("   messaggi all'avvio: " + fx(FlightProbe::toasts));
        System.out.println("   accesi: " + fx(FlightProbe::lit));
        fx(() -> {
            for (Node node : nodes(type)) {
                for (int i = 0; i < clicks; i++) {
                    if (!node.isDisabled()) {
                        click(node);
                    }
                }
            }
            return null;
        });
        pulse();
        System.out.println("   scelti dopo " + clicks + " clic per pezzo: " + fx(() -> selected(field)));
        System.out.println("   stato dei pezzi: " + fx(() -> state(type)));
        System.out.println("   messaggi dopo i clic: " + fx(FlightProbe::toasts));
        fx(() -> press(I18n.get(cancel)));
        pulse();
        System.out.println("   dopo annulla, scelti: " + fx(() -> selected(field)) + ", pezzi: " + fx(() -> state(type)));
        if (start != null) {
            fx(() -> press(I18n.get(start)));
        }
        fx(() -> {
            List<Node> all = nodes(type);
            if (!all.isEmpty() && !all.getFirst().isDisabled()) {
                click(all.getFirst());
            }
            return null;
        });
        pulse();
        System.out.println("   di nuovo, un clic sul primo: " + fx(() -> selected(field)));
    }

    private static void open(Runnable state) throws Exception {
        fx(() -> {
            if (stage != null) {
                // An empty screen first, or the animations of the last one go on behind this.
                stage.getScene().setRoot(new Pane());
                stage.close();
            }
            Nodes.clear();
            state.run();
            try {
                FXMLLoader loader = new FXMLLoader(FlightProbe.class.getResource("/fxml/screens/cardsGame.fxml"), I18n.bundle());
                root = loader.load();
                controller = loader.getController();
                ((CardsGameController) controller).react();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            Scene scene = new Scene(root, 1600, 900);
            scene.getStylesheets().add(FlightProbe.class.getResource("/css/theme.css").toExternalForm());
            stage = new Stage();
            stage.setScene(scene);
            stage.setOpacity(0);
            // Off the desktop as well: a window nobody can see still takes the clicks meant for what is under it.
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setX(-20_000);
            stage.show();
            // Messages pop up over the game's window; here, over this one.
            try {
                Field window = GuiManager.class.getDeclaredField("scene");
                window.setAccessible(true);
                window.set(null, scene);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            return null;
        });
        pulse();
    }

    private static void pulse() throws Exception {
        Thread.sleep(350);
        fx(() -> null);
    }

    private static <T> T fx(Supplier<T> work) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(work.get());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }

    private static List<String> buttons() {
        List<String> labels = new ArrayList<>();
        for (Node node : root.lookupAll(".button")) {
            if (node instanceof Button button && button.isVisible() && !button.getStyleClass().contains("gt-gear")) {
                labels.add(button.getText());
            }
        }
        return labels;
    }

    private static Object press(String label) {
        for (Node node : root.lookupAll(".button")) {
            if (node instanceof Button button && label.equals(button.getText())) {
                click(button);
                return null;
            }
        }
        throw new IllegalStateException("no button " + label + " among " + buttons());
    }

    private static void click(Node node) {
        node.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, true, null));
    }

    private static List<Node> nodes(ComponentTypeView type) {
        List<Node> nodes = new ArrayList<>();
        for (ComponentView[] row : MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView component : row) {
                if (component != null && component.getType() == type) {
                    nodes.add(Nodes.of(component).getValue0());
                }
            }
        }
        return nodes;
    }

    /** Which kinds of part are lit and clickable, and how many of each. */
    private static Map<String, Integer> lit() {
        Map<String, Integer> lit = new LinkedHashMap<>();
        for (ComponentView[] row : MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView component : row) {
                if (component == null) continue;
                Node node = Nodes.of(component).getValue0();
                if (node.getEffect() != null || node.getOnMouseClicked() != null) {
                    String key = component.getType() + (node.getEffect() != null ? "+luce" : "") + (node.getOnMouseClicked() != null ? "+clic" : "");
                    lit.merge(key, 1, Integer::sum);
                }
            }
        }
        return lit;
    }

    private static List<String> state(ComponentTypeView type) {
        List<String> states = new ArrayList<>();
        for (Node node : nodes(type)) {
            states.add((node.isDisabled() ? "spento" : "attivo") + "/opacità " + node.getOpacity()
                    + (node.getEffect() != null ? "/luce" : "") + (node.getOnMouseClicked() != null ? "/clic" : ""));
        }
        return states;
    }

    /** How many messages have popped up since the last time this was asked. */
    private static int toasts() {
        int fresh = 0;
        for (Node toast : root.lookupAll(".gt-toast-info")) {
            if (SEEN.add(toast)) {
                fresh++;
            }
        }
        for (Node toast : root.lookupAll(".gt-toast-error")) {
            if (SEEN.add(toast)) {
                fresh++;
            }
        }
        return fresh;
    }

    private static final java.util.Set<Node> SEEN = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    /** The IDs chosen so far, wherever the screen keeps them. */
    @SuppressWarnings("unchecked")
    private static List<Integer> selected(String kind) {
        for (String name : List.of("selected" + kind + "List", kind.toLowerCase())) {
            try {
                Field field = CardsGameController.class.getDeclaredField(name);
                field.setAccessible(true);
                Object value = field.get(controller);
                if (value instanceof List<?> list) {
                    return (List<Integer>) list;
                }
                java.lang.reflect.Method ids = value.getClass().getDeclaredMethod("ids");
                ids.setAccessible(true);
                return (List<Integer>) ids.invoke(value);
            } catch (ReflectiveOperationException ignored) {
                // Try the next name.
            }
        }
        return List.of(-999);
    }
}
