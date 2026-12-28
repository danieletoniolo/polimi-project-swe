import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.gui.screens.CardsGameController;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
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
        Rectangle2D ship = new Rectangle2D(340, 90, 860, 700), flight = new Rectangle2D(20, 80, 1180, 700);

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

        clips.put("carta", new Clip(2.4, new Rectangle2D(10, 70, 330, 470), "cardsGame", () -> {
            Fixtures.play(Fixtures.swarm());
            MiniModel.getInstance().getShuffledDeckView().getDeck().peek().setCovered(true);
            CardsGameController.resetActionState();
        }, List.of(new Cue(0.6, () -> MiniModel.getInstance().getShuffledDeckView().getDeck().peek().setCovered(false)))));
        return clips;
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
            for (String face : List.of("Anton-Regular", "BarlowSemiCondensed-Medium", "BarlowSemiCondensed-Bold")) {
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
        try {
            Class<?> events = Class.forName("it.polimi.ingsw.view.gui.GuiEvents");
            Constructor<?> made = events.getDeclaredConstructors()[0];
            made.setAccessible(true);
            call(events, made.newInstance((Object) null), "hitCard");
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
        Pair<Node, SpaceShipController> ship = Nodes.of(model);
        for (int[] cell : cells) {
            model.removeComponent(cell[0], cell[1]);
        }
        ship.getValue1().react();
        Platform.runLater(() -> {
            Particles layer = Particles.on(pane);
            for (int[] cell : cells) {
                Bounds where = layer.local(ship.getValue1().cellBounds(cell[0], cell[1]));
                layer.debris(new Point2D(where.getCenterX(), where.getCenterY()), where.getWidth() / 100);
            }
            Animations.shake(ship.getValue0());
        });
    }
}
