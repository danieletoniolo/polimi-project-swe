import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.ConnectionLostDialog;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.crewmembers.CrewView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.gui.controllers.misc.StartPositions;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.controllers.misc.CratePicker;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Photographs the game's screens, without anyone watching and without opening a window.
 *
 *   ./galaxytrucker.sh preview [directory] [one name]
 *
 * A screen draws itself from the MiniModel, so a populated one is built first — see Fixtures.
 * Without it the shots were a title and a backdrop over nothing at all, and the building screen
 * did not load.
 */
public class Preview {
    /** The size every layout is drawn for. */
    private static final double DESIGN_WIDTH = 1600;
    private static final double DESIGN_HEIGHT = 900;

    /** The dark ground a single piece is photographed on. */
    private static final Color GROUND = Color.web("#1A1240");

    /**
     * Something to photograph.
     *
     * @param name  what to call the file
     * @param build what to draw, built the way the game builds it
     * @param full  a whole screen, drawn at the design size, rather than a piece at its own size
     * @param after something to do once it is on a stage — opening a panel over it, usually
     */
    private record Target(String name, Supplier<Parent> build, boolean full, Consumer<StackPane> after,
                          Consumer<StackPane> atShot) {
        Target(String name, Supplier<Parent> build, boolean full, Consumer<StackPane> after) {
            this(name, build, full, after, null);
        }

        Target(String name, Supplier<Parent> build, boolean full) {
            this(name, build, full, null);
        }
    }

    /** When set, only the target with this name is rendered. */
    private static String only;

    private static List<Target> targets() {
        MiniModel mm = MiniModel.getInstance();
        List<Target> targets = new ArrayList<>();

        for (String screen : List.of("connect", "login", "menu", "lobby", "building",
                "validation", "crew", "cardsGame", "reward")) {
            targets.add(new Target(screen, () -> load("/fxml/screens/" + screen + ".fxml"), true));
        }

        // Single pieces. These come from Nodes, the way the game builds them: loading their layout
        // on its own gives a controller with no model behind it, which draws an empty rectangle.
        targets.add(new Target("timerCountdown", () -> wrap(Nodes.of(mm.getTimerView()).getValue0()), false));
        targets.add(new Target("card", () -> wrap(Nodes.of(mm.getShuffledDeckView().getDeck().peek()).getValue0()), false));
        targets.add(new Target("deck", () -> wrap(Nodes.of(mm.getShuffledDeckView()).getValue0()), false));
        targets.add(new Target("lobbyBox", () -> wrap(Nodes.of(mm.getLobbiesView().getFirst())), false));
        targets.add(new Target("viewablePile", () -> wrap(Nodes.of(mm.getViewablePile()).getValue0()), false));
        targets.add(new Target("ship", () -> wrap(Nodes.of(mm.getClientPlayer().getShip()).getValue0()), false));
        targets.add(new Target("routes", Routes::all, false));

        // What the game says, in the two ways it says it.
        targets.add(new Target("messageInfo", () -> wrap(MessageController.toast("Vittorio ha lanciato i dadi", false)), false));
        targets.add(new Target("messageError", () -> wrap(MessageController.toast("Quella tessera non si può mettere lì", true)), false));

        // Panels that exist only in code, opened over a screen.
        targets.add(new Target("options", () -> load("/fxml/screens/menu.fxml"), true, Options::show));
        targets.add(new Target("connectAdvanced", () -> load("/fxml/screens/connect.fxml"), true,
                pane -> ((ToggleButton) pane.lookup("#advancedButton")).fire()));
        targets.add(new Target("newGame", () -> load("/fxml/screens/menu.fxml"), true,
                pane -> ((Button) pane.lookup("#createLobbyButton")).fire()));
        targets.add(new Target("positions", () -> load("/fxml/screens/validation.fxml"), true,
                pane -> StartPositions.ask(pane, _ -> { })));
        targets.add(new Target("crates", () -> load("/fxml/screens/cardsGame.fxml"), true,
                pane -> Dialogs.show(pane, Dialogs.panel(620, new CratePicker(List.of(GoodView.values()))), true)));
        targets.add(new Target("cabin", () -> load("/fxml/screens/crew.fxml"), true, pane -> Platform.runLater(() ->
                mm.getClientPlayer().getShip().getMapCabins().values().stream().findFirst().ifPresent(cabin -> {
                    cabin.setCrewNumber(0);
                    Nodes.of(cabin).getValue0().getOnMouseClicked().handle(null);
                }))));
        targets.add(new Target("connectionLost", () -> load("/fxml/screens/cardsGame.fxml"), true,
                ConnectionLostDialog::show));
        targets.add(new Target("starfield", () -> load("/fxml/screens/menu.fxml"), true, null, Effects::starfield));
        targets.add(new Target("debris", () -> load("/fxml/screens/cardsGame.fxml"), true, null, Effects::debris));
        targets.add(new Target("engines", () -> flight(Fixtures.space(), CardsGameController::actionEngine), true, null,
                Effects.power("cards.selectEngines", ComponentTypeView.DOUBLE_ENGINE, 1, -1)));
        targets.add(new Target("enginesFull", () -> flight(Fixtures.space(), CardsGameController::actionEngine), true, null,
                Effects.power("cards.selectEngines", ComponentTypeView.DOUBLE_ENGINE, 1, 0.5)));
        targets.add(new Target("cannons", () -> flight(Fixtures.slavers(), CardsGameController::actionCannon), true, null,
                Effects.power("cards.selectCannons", ComponentTypeView.DOUBLE_CANNON, 0, -1)));
        targets.add(new Target("cannonsFull", () -> flight(Fixtures.slavers(), CardsGameController::actionCannon), true, null,
                Effects.power("cards.selectCannons", ComponentTypeView.DOUBLE_CANNON, 1, 0.16)));
        targets.add(new Target("shield", () -> flight(Fixtures.swarm(), CardsGameController::actionShield), true, null,
                Effects.power(null, null, 1, -1)));
        targets.add(new Target("shieldFull", () -> flight(Fixtures.swarm(), CardsGameController::actionShield), true, null,
                Effects.power(null, null, 1, 0.6)));
        // One gone from the first cabin, one picked to go from the second, an alien in each of the next two.
        targets.add(new Target("crewLoss", () -> {
            List<CabinView> cabins = List.copyOf(mm.getClientPlayer().getShip().getMapCabins().values());
            cabins.get(0).setCrewNumber(1);
            for (int i = 2; i < 4; i++) {
                cabins.get(i).setCrewType(i == 2 ? CrewView.PURPLEALIEN : CrewView.BROWALIEN);
                cabins.get(i).setCrewNumber(1);
            }
            return flight(Fixtures.slavers(), CardsGameController::actionCabins);
        }, true, pane -> Platform.runLater(() -> {
            List<CabinView> cabins = List.copyOf(mm.getClientPlayer().getShip().getMapCabins().values());
            Nodes.of(cabins.get(1)).getValue0().getOnMouseClicked().handle(null);
        })));
        targets.add(new Target("cardReveal", () -> load("/fxml/screens/cardsGame.fxml"), true, null, Effects::reveal));

        // These leave the game changed behind them, so they come last: a table of two, and a first flight.
        targets.add(new Target("flightOfTwo", () -> {
            mm.getOtherPlayers().subList(1, mm.getOtherPlayers().size()).clear();
            mm.setCurrentPlayer(mm.getOtherPlayers().getFirst());
            return flight(Fixtures.slavers(), CardsGameController::resetActionState);
        }, true));
        targets.add(new Target("firstBuilding", () -> {
            mm.setBoardView(new BoardView(LevelView.LEARNING, 4));
            PlayerDataView beginner = new PlayerDataView("Daniele", MarkerView.RED, new SpaceShipView(LevelView.LEARNING));
            beginner.setHand(mm.getClientPlayer().getHand());
            for (int i = 0; i < 2; i++) {
                beginner.getShip().getDiscardReservedPile().addDiscardReserved(Fixtures.YARD.draw());
            }
            mm.setClientPlayer(beginner);
            return load("/fxml/screens/building.fxml");
        }, true));

        return targets;
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "/tmp/preview");
        // A second argument renders only what it names, which is how you work on one screen
        // without waiting for the rest.
        only = args.length > 1 ? args[1] : null;
        out.mkdirs();

        CountDownLatch done = new CountDownLatch(1);
        Platform.startup(() -> {
            try {
                for (String face : List.of("Lamiera-Regular", "BarlowSemiCondensed-Medium", "BarlowSemiCondensed-Bold")) {
                    Font.loadFont(Preview.class.getResourceAsStream("/font/" + face + ".ttf"), 12);
                }
                Fixtures.populate();
                next(out, targets(), 0, done);
            } catch (Throwable t) {
                // Anything thrown in here is swallowed by the toolkit, and the program then
                // simply never finishes. Say what happened and stop.
                System.out.println("  interrotto — " + t);
                t.printStackTrace(System.out);
                done.countDown();
            }
        });
        done.await();
        Platform.exit();
    }

    /**
     * Renders one target, then the next.
     *
     * A screen only fills itself in once it is on a stage: its contents are sized by listeners on
     * the window and by initialisers that fire a moment after loading. So each one is shown on an
     * invisible stage, given a moment to settle, and only then photographed.
     */
    private static void next(File out, List<Target> targets, int index, CountDownLatch done) {
        if (index >= targets.size()) {
            done.countDown();
            return;
        }
        Target target = targets.get(index);
        if (only != null && !only.equals(target.name())) {
            next(out, targets, index + 1, done);
            return;
        }
        // Each target builds its own nodes. The registry hands the same node to everyone who asks
        // for a given model object — right while a game shows one screen at a time, wrong here,
        // where the screens would take the ship away from each other.
        Nodes.clear();
        CardsGameController.resetActionState();

        Stage stage = new Stage();
        try {
            Parent root = target.build().get();
            Scene scene = target.full() ? new Scene(root, DESIGN_WIDTH, DESIGN_HEIGHT) : new Scene(root);
            if (!target.full()) {
                scene.setFill(GROUND);
            }
            URL theme = Preview.class.getResource("/css/theme.css");
            if (theme != null) {
                scene.getStylesheets().add(theme.toExternalForm());
            }
            stage.setScene(scene);
            stage.setOpacity(0);
            // Off the desktop as well: a window nobody can see still takes the clicks meant for what is under it.
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setX(-20_000);
            stage.show();

            if (target.full() && root instanceof StackPane pane) {
                // The cog is attached by the navigation, not by a layout, so this has to attach it
                // too — otherwise the shots show a screen the game never displays.
                Options.attachTo(pane);
                if (target.after() != null) {
                    target.after().accept(pane);
                }
            }

            PauseTransition settle = new PauseTransition(Duration.millis(2200));
            settle.setOnFinished(_ -> {
                try {
                    // The root rather than the scene, at the size the layouts are drawn for: a
                    // window is clamped to the display, so photographing the scene made the
                    // result depend on the monitor that ran it.
                    if (target.full()) {
                        root.resize(DESIGN_WIDTH, DESIGN_HEIGHT);
                        root.applyCss();
                        root.layout();
                    }
                    // An effect is over long before the screen has settled, so it is started here,
                    // with everything laid out, and stepped on by hand to the moment worth seeing.
                    if (target.atShot() != null && root instanceof StackPane pane) {
                        target.atShot().accept(pane);
                    }
                    SnapshotParameters frame = new SnapshotParameters();
                    if (target.full()) {
                        // The sky is larger than the window it is seen through.
                        frame.setViewport(new Rectangle2D(0, 0, DESIGN_WIDTH, DESIGN_HEIGHT));
                    }
                    write(root.snapshot(frame, null), new File(out, target.name() + ".png"));
                    System.out.println("  reso    " + target.name());
                } catch (Throwable t) {
                    System.out.println("  fallito " + target.name() + " — " + t);
                } finally {
                    stage.close();
                    next(out, targets, index + 1, done);
                }
            });
            settle.play();
        } catch (Throwable t) {
            String why = t.getCause() != null ? String.valueOf(t.getCause()) : String.valueOf(t);
            System.out.println("  saltato " + target.name() + " — " + why.replaceAll("\\s+", " "));
            stage.close();
            next(out, targets, index + 1, done);
        }
    }

    /** Loads a layout, and tells its controller to fill itself in, which is what navigation does. */
    private static Parent load(String path) {
        try {
            FXMLLoader loader = new FXMLLoader(Preview.class.getResource(path), I18n.bundle());
            Parent root = loader.load();
            if (loader.getController() instanceof MiniModelObserver observer) {
                observer.react();
            }
            return root;
        } catch (Exception e) {
            throw new IllegalStateException(path, e);
        }
    }

    /** The flight, at the point where a card asks for something. */
    private static Parent flight(CardView card, Runnable asking) {
        Fixtures.play(card);
        asking.run();
        return load("/fxml/screens/cardsGame.fxml");
    }

    /** A single piece needs a root to sit in, and a little air around it. */
    private static Parent wrap(Node node) {
        StackPane pane = new StackPane(node);
        pane.setPadding(new javafx.geometry.Insets(20));
        pane.setStyle("-fx-background-color: #1A1240;");
        return pane;
    }

    private static void write(WritableImage shot, File file) throws Exception {
        int w = (int) shot.getWidth();
        int h = (int) shot.getHeight();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = shot.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        ImageIO.write(img, "png", file);
    }
}
