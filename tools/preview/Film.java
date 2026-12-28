import it.polimi.ingsw.view.miniModel.timer.TimerView;
import it.polimi.ingsw.event.game.serverToClient.spaceship.CanProtect;
import it.polimi.ingsw.event.game.serverToClient.spaceship.ComponentDestroyed;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiEvents;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.MeteorSwarmView;
import it.polimi.ingsw.view.miniModel.cards.PiratesView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.javatuples.Pair;

import java.io.File;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Supplier;

/**
 * Films what moves, the way Preview photographs what stands still.
 *
 *   java -cp target/libs/Client.jar tools/preview/Film.java directory [one name]
 *
 * It opens the real screen, presses the real buttons and lets the game's own timers run. The clock
 * goes forward by a thirtieth of a second for every picture taken, however long taking it lasts, so
 * a film moves at the speed the game does. Needs ffmpeg. Nothing is heard.
 */
public class Film {
    private static final int RATE = 30;

    /** How long a screen is given to settle before the first picture, in seconds. */
    private static final double SETTLE = 2.2;

    /** Something that happens at a point of a film, in seconds. */
    private record Cue(double at, Runnable action) {
    }

    /** A screen, the part of it to look at, and what happens on it. */
    private record Clip(double seconds, Rectangle2D view, String screen, Runnable before, List<Cue> cues) {
    }

    private static StackPane pane;
    private static Object controller;

    private static Map<String, Clip> clips() {
        Map<String, Clip> clips = new LinkedHashMap<>();
        Rectangle2D ship = new Rectangle2D(330, 90, 860, 700), flight = new Rectangle2D(20, 80, 1180, 700), sky = new Rectangle2D(340, 0, 800, 760);

        clips.put("motori", new Clip(4.4, new Rectangle2D(340, 330, 860, 560), "cardsGame", asking(Fixtures::space, CardsGameController::actionEngine), List.of(
                new Cue(0.5, () -> choose("cards.selectEngines", ComponentTypeView.DOUBLE_ENGINE, Integer.MAX_VALUE)),
                new Cue(1.1, () -> choose("cards.selectBatteries", ComponentTypeView.BATTERY, 1)),
                new Cue(2.0, Film::use))));

        clips.put("cannoni", new Clip(4.4, flight, "cardsGame", asking(Fixtures::slavers, CardsGameController::actionCannon), List.of(
                new Cue(0.5, () -> choose("cards.selectCannons", ComponentTypeView.DOUBLE_CANNON, Integer.MAX_VALUE)),
                new Cue(1.1, () -> choose("cards.selectBatteries", ComponentTypeView.BATTERY, 1)),
                new Cue(2.0, Film::use),
                new Cue(2.05, () -> CardsGameController.whenShotsLand(Film::hitCard)))));

        clips.put("scudo", new Clip(4.4, new Rectangle2D(340, 90, 920, 700), "cardsGame", asking(Fixtures::swarm, CardsGameController::actionShield), List.of(
                new Cue(0.9, () -> choose("cards.selectBatteries", ComponentTypeView.BATTERY, 1)),
                new Cue(2.0, Film::use))));

        clips.put("colpo", new Clip(3.4, ship, "cardsGame", asking(Fixtures::swarm, CardsGameController::actionCantProtect), List.of(
                new Cue(0.6, () -> lose(new int[]{6, 5})),
                new Cue(1.9, () -> lose(new int[]{6, 9}, new int[]{7, 9}, new int[]{8, 9})))));

        // Every way a hit can end, each with the dice that make it so on the ship of the fixtures.
        clips.put("meteora", new Clip(4.2, sky, "cardsGame", coming(HitTypeView.LARGEMETEOR, HitDirectionView.NORTH, 6, CardsGameController::actionCantProtect), List.of(
                new Cue(0.4, () -> comes(0, -1)),
                new Cue(2.4, () -> lose(new int[]{4, 5})))));
        clips.put("macigno", new Clip(4.6, new Rectangle2D(20, 40, 1080, 720), "cardsGame", coming(HitTypeView.LARGEMETEOR, HitDirectionView.WEST, 8, CardsGameController::actionCantProtect), List.of(
                new Cue(0.4, () -> comes(0, -1)),
                new Cue(2.4, () -> lose(new int[]{7, 3})))));
        clips.put("rimbalzo", new Clip(2.6, sky, "cardsGame", coming(HitTypeView.SMALLMETEOR, HitDirectionView.NORTH, 8, CardsGameController::actionProtectionNotRequired), List.of(
                new Cue(0.4, () -> comes(0, 1)))));
        clips.put("parata", new Clip(4.6, new Rectangle2D(280, 40, 1140, 720), "cardsGame", coming(HitTypeView.SMALLMETEOR, HitDirectionView.EAST, 8, CardsGameController::actionShield), List.of(
                new Cue(0.4, () -> comes(0, 0)),
                new Cue(1.7, () -> choose("cards.selectBatteries", ComponentTypeView.BATTERY, 1)),
                new Cue(2.6, Film::use))));
        clips.put("abbattuta", new Clip(2.8, sky, "cardsGame", coming(HitTypeView.LARGEMETEOR, HitDirectionView.NORTH, 10, CardsGameController::actionProtectionNotRequired), List.of(
                new Cue(0.4, () -> comes(0, 1)))));
        clips.put("doppio", new Clip(4.6, sky, "cardsGame", coming(HitTypeView.LARGEMETEOR, HitDirectionView.NORTH, 4, CardsGameController::actionShield), List.of(
                new Cue(0.4, () -> comes(MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()[2][0].getID(), 0)),
                new Cue(1.7, () -> choose("cards.selectBatteries", ComponentTypeView.BATTERY, 1)),
                new Cue(2.6, Film::use))));
        clips.put("mancata", new Clip(3.0, new Rectangle2D(20, 40, 1400, 760), "cardsGame", coming(HitTypeView.LARGEMETEOR, HitDirectionView.WEST, 10, CardsGameController::actionProtectionNotRequired), List.of(
                new Cue(0.4, () -> comes(null, 1)))));
        PiratesView pirates = new PiratesView(22, false, 2, 6, 7, 2, List.of(new HitView(HitTypeView.HEAVYFIRE, HitDirectionView.NORTH),
                new HitView(HitTypeView.LIGHTFIRE, HitDirectionView.NORTH), new HitView(HitTypeView.HEAVYFIRE, HitDirectionView.NORTH)));
        clips.put("cannonate", new Clip(4.8, new Rectangle2D(20, 0, 1400, 760), "cardsGame", () -> {
            Fixtures.play(pirates);
            pirates.nextHit();
            roll(6);
            CardsGameController.actionCantProtect();
        }, List.of(
                new Cue(0.4, () -> comes(0, -1)),
                new Cue(1.9, () -> lose(new int[]{4, 5})),
                new Cue(2.9, () -> {
                    pirates.nextHit();
                    roll(9);
                    comes(0, -1);
                }),
                new Cue(4.0, () -> lose(new int[]{5, 8})))));

        clips.put("carta", new Clip(2.4, new Rectangle2D(10, 70, 350, 500), "cardsGame", () -> {
            Fixtures.play(Fixtures.swarm());
            MiniModel.getInstance().getShuffledDeckView().getDeck().peek().setCovered(true);
            CardsGameController.resetActionState();
        }, List.of(new Cue(0.6, () -> MiniModel.getInstance().getShuffledDeckView().getDeck().peek().setCovered(false)))));

        // Once round and a bit, past everybody: the shuttle has to turn without a jump, and not hide the others.
        clips.put("rotta", new Clip(5.0, new Rectangle2D(1110, 100, 330, 260), "cardsGame", CardsGameController::resetActionState, List.of(
                new Cue(0.6, () -> travel(MarkerView.RED, 14)),
                new Cue(1.6, () -> travel(MarkerView.BLUE, 5)),
                new Cue(3.4, () -> travel(MarkerView.RED, 9)))));

        // The last seconds, all of the sand gone through, and somebody turning it over.
        clips.put("clessidra", new Clip(8.0, new Rectangle2D(40, 130, 250, 150), "building", () -> time(2, 7), List.of(
                new Cue(6.0, () -> time(3, 40)))));
        return clips;
    }

    private static void time(int flips, int seconds) {
        TimerView timer = MiniModel.getInstance().getTimerView();
        timer.setNumberOfFlips(flips);
        timer.setSecondsRemaining(seconds);
        timer.setRunning(true);
    }

    private static void travel(MarkerView who, int steps) {
        BoardView board = MiniModel.getInstance().getBoardView();
        board.movePlayer(who, Math.floorMod(board.getTravelled(who) + steps, board.getStepsForALap()));
    }

    public static void main(String[] args) throws Exception {
        // Has to be said before the toolkit starts.
        System.setProperty("com.sun.scenario.animation.fixed.pulse.length", "true");
        System.setProperty("javafx.animation.pulse", String.valueOf(RATE));
        File out = new File(args[0]);
        out.mkdirs();
        silence();

        CountDownLatch done = new CountDownLatch(1);
        Platform.startup(() -> {
            for (String face : List.of("Lamiera-Regular", "BarlowSemiCondensed-Medium", "BarlowSemiCondensed-Bold")) {
                Font.loadFont(Film.class.getResourceAsStream("/font/" + face + ".ttf"), 12);
            }
            Fixtures.populate();
            List<String> wanted = new ArrayList<>(args.length > 1 ? List.of(args[1]) : clips().keySet());
            next(out, wanted, done);
        });
        done.await();
        Platform.exit();
        System.exit(0);
    }

    /** Only for as long as this runs: turning the sound off in the options would be remembered. */
    private static void silence() throws ReflectiveOperationException {
        Field enabled = Sounds.class.getDeclaredField("enabled");
        enabled.setAccessible(true);
        enabled.set(null, false);
    }

    private static void next(File out, List<String> wanted, CountDownLatch done) {
        if (wanted.isEmpty()) {
            done.countDown();
            return;
        }
        String name = wanted.removeFirst();
        Clip clip = clips().get(name);
        try {
            Nodes.clear();
            clip.before().run();
            Stage stage = open(clip.screen());
            shoot(clip, new File(out, name + ".mp4"), () -> {
                stage.close();
                System.out.println("  girato  " + name);
                next(out, wanted, done);
            });
        } catch (Exception e) {
            e.printStackTrace(System.out);
            done.countDown();
        }
    }

    private static Stage open(String screen) throws Exception {
        FXMLLoader loader = new FXMLLoader(Film.class.getResource("/fxml/screens/" + screen + ".fxml"), I18n.bundle());
        Parent root = loader.load();
        controller = loader.getController();
        if (controller instanceof MiniModelObserver observer) {
            observer.react();
        }
        pane = (StackPane) root;
        Scene scene = new Scene(root, 1600, 900);
        scene.getStylesheets().add(Film.class.getResource("/css/theme.css").toExternalForm());
        Stage stage = new Stage(StageStyle.UNDECORATED);
        stage.setScene(scene);
        stage.setOpacity(0);
        stage.setX(-20_000);
        stage.show();
        Options.attachTo(pane);
        Effects.messagesElsewhere();
        return stage;
    }

    private static void shoot(Clip clip, File file, Runnable after) throws Exception {
        int wide = (int) clip.view().getWidth(), high = (int) clip.view().getHeight();
        Process camera = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra",
                "-s", wide + "x" + high, "-r", String.valueOf(RATE), "-i", "-", "-c:v", "libx264", "-crf", "17", "-preset", "slow",
                "-pix_fmt", "yuv420p", "-movflags", "+faststart", file.getPath()).inheritIO().redirectInput(ProcessBuilder.Redirect.PIPE).start();
        OutputStream film = camera.getOutputStream();
        SnapshotParameters frame = new SnapshotParameters();
        frame.setViewport(clip.view());
        WritableImage picture = new WritableImage(wide, high);
        byte[] pixels = new byte[wide * high * 4];
        List<Cue> cues = new ArrayList<>(clip.cues());

        new AnimationTimer() {
            private int taken = (int) (-SETTLE * RATE);

            @Override
            public void handle(long now) {
                try {
                    if (taken++ < 0) {
                        return;
                    }
                    while (!cues.isEmpty() && cues.getFirst().at() * RATE <= taken) {
                        cues.removeFirst().action().run();
                    }
                    pane.snapshot(frame, picture);
                    picture.getPixelReader().getPixels(0, 0, wide, high, PixelFormat.getByteBgraInstance(), pixels, 0, wide * 4);
                    film.write(pixels);
                    if (taken >= clip.seconds() * RATE) {
                        stop();
                        film.close();
                        camera.waitFor();
                        after.run();
                    }
                } catch (Exception e) {
                    // Thrown in here it would only be printed, and the program would wait for ever.
                    e.printStackTrace(System.out);
                    System.exit(1);
                }
            }
        }.start();
    }

    // What happens -------------------------------------------------------------------------------

    private static Runnable asking(Supplier<CardView> card, Runnable question) {
        return () -> {
            Fixtures.play(card.get());
            question.run();
        };
    }

    /** A card with only that on it, and the dice that send it down that row or column. */
    private static Runnable coming(HitTypeView type, HitDirectionView side, int dice, Runnable question) {
        return () -> {
            Fixtures.play(new MeteorSwarmView(28, false, 2, List.of(new HitView(type, side))));
            roll(dice);
            question.run();
        };
    }

    private static void roll(int dice) {
        MiniModel.getInstance().setDice(new Pair<>(dice / 2, dice - dice / 2));
    }

    private static void choose(String button, ComponentTypeView type, int most) {
        Effects.press(pane, button);
        Effects.pick(type, most);
    }

    /** What the game does when the server accepts what was switched on. */
    private static void use() {
        call(CardsGameController.class, controller, "usePower");
    }

    /** What it does when the enemy on the card is beaten. */
    private static void hitCard() {
        call(GuiEvents.class, events(), "hitCard");
    }

    /** What it does when the server has said what can be done about the next hit. */
    private static void comes(Integer tile, int protection) {
        event("notifyCanProtect", new CanProtect(MiniModel.getInstance().getNickname(), new Pair<>(tile, protection)));
    }

    /** Has the game react to something the server says, as it does when it arrives. */
    private static void event(String reaction, Object data) {
        try {
            Method method = GuiEvents.class.getMethod(reaction, data.getClass());
            method.invoke(events(), data);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What reacts to the server, in a window that shows this screen. */
    private static GuiEvents events() {
        try {
            Field shown = GuiManager.class.getDeclaredField("controller");
            shown.setAccessible(true);
            shown.set(null, controller);
            Constructor<GuiEvents> made = GuiEvents.class.getDeclaredConstructor(GuiManager.class);
            made.setAccessible(true);
            return made.newInstance(new GuiManager());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void call(Class<?> type, Object on, String name) {
        try {
            Method method = type.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What it does when parts of the ship are blown off. */
    private static void lose(int[]... cells) {
        var model = MiniModel.getInstance().getClientPlayer().getShip();
        List<Pair<Integer, Integer>> gone = new ArrayList<>();
        for (int[] cell : cells) {
            model.removeComponent(cell[0], cell[1]);
            gone.add(new Pair<>(cell[0], cell[1]));
        }
        Nodes.of(model).getValue1().react();
        event("notifyComponentDestroyed", new ComponentDestroyed(MiniModel.getInstance().getNickname(), gone));
    }
}
