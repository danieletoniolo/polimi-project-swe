import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Goes from screen to screen in one window, the way a game does, for as many rounds as asked.
 *
 * Photographs say nothing about what happens between two screens. This checks that every piece has
 * arrived where it belongs once a screen has come in, that a message survives the change, and that
 * what the last screens used is given back: anything they leave running shows as memory that only
 * grows, and in the end as rendering errors on the standard error stream.
 *
 *   java -cp target/classes:target/libs/Client.jar tools/preview/Voyage.java [ROUNDS]
 */
public class Voyage {
    private static final List<String> SCREENS = List.of("menu", "lobby", "building", "validation", "crew", "cardsGame", "reward");

    public static void main(String[] args) throws Exception {
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : 4;
        I18n.setLocale(Locale.ITALIAN);
        Fixtures.populate();
        CountDownLatch up = new CountDownLatch(1);
        Platform.startup(up::countDown);
        up.await();

        Scene scene = fx(() -> {
            Scene first = new Scene(new StackPane(), 1600, 900);
            first.getStylesheets().add(Voyage.class.getResource("/css/theme.css").toExternalForm());
            Stage stage = new Stage();
            stage.setScene(first);
            stage.setOpacity(0);
            // Off the desktop as well: a window nobody can see still takes the clicks meant for what is under it.
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setX(-20_000);
            stage.show();
            return first;
        });
        Field window = GuiManager.class.getDeclaredField("scene");
        window.setAccessible(true);
        window.set(null, scene);

        int wrong = 0;
        for (int round = 1; round <= rounds; round++) {
            for (String screen : SCREENS) {
                fx(() -> {
                    MessageController.showInfoMessage(screen);
                    Animations.crossFade(scene, load(screen));
                    return null;
                });
                Thread.sleep(1700);
                List<String> astray = fx(() -> astray(scene.getRoot()));
                long said = fx(() -> scene.getRoot().getChildrenUnmodifiable().stream()
                        .filter(node -> node instanceof VBox && node.lookup(".gt-toast-info") != null).count());
                if (!astray.isEmpty() || said != 1) {
                    wrong++;
                    System.out.println("  " + screen + ": fuori posto " + astray + ", pile di messaggi " + said);
                }
            }
            System.gc();
            Runtime memory = Runtime.getRuntime();
            System.out.printf("giro %d: %d MB in uso%n", round, (memory.totalMemory() - memory.freeMemory()) >> 20);
        }
        System.out.println(wrong == 0 ? "tutto al suo posto" : wrong + " schermate con qualcosa che non va");
        System.exit(wrong == 0 ? 0 : 1);
    }

    /** The pieces of a screen that have not finished coming in. */
    private static List<String> astray(Parent root) {
        List<String> astray = new ArrayList<>();
        if (root.getOpacity() != 1) {
            astray.add("la schermata, opacità " + root.getOpacity());
        }
        Group group = (Group) root.lookup("#resizeGroup");
        for (Node piece : ((Pane) group.getChildren().getFirst()).getChildren()) {
            if (piece.getOpacity() != 1 || piece.getTranslateY() != 0) {
                astray.add(piece.getId() + " " + piece.getOpacity() + "/" + piece.getTranslateY());
            }
        }
        return astray;
    }

    private static Parent load(String screen) {
        try {
            FXMLLoader loader = new FXMLLoader(Voyage.class.getResource("/fxml/screens/" + screen + ".fxml"), I18n.bundle());
            Parent root = loader.load();
            ((MiniModelObserver) loader.getController()).react();
            Options.attachTo((StackPane) root);
            return root;
        } catch (Exception e) {
            throw new IllegalStateException(screen, e);
        }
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
}
