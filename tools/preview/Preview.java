import javafx.animation.PauseTransition;
import javafx.application.Platform;
import it.polimi.ingsw.utils.I18n;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

import it.polimi.ingsw.view.gui.controllers.misc.HostDialog;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import javafx.scene.layout.StackPane;

/**
 * Renders the game's screens to PNG files without opening a window.
 *
 * JavaFX can photograph a scene on its own, so the look of a screen can be checked from a script
 * instead of by opening the game and describing what you see.
 *
 *   java -cp target/libs/Client.jar tools/preview/Preview.java <output-directory>
 */
public class Preview {
    private static final List<String> SCREENS = List.of(
            "connect", "login", "menu", "lobby", "building", "validation", "crew", "cardsGame", "reward");

    /** Single pieces, rendered at their own size on a dark ground. */
    private static final List<String> PARTS = List.of(
            "misc/timerCountdown", "misc/messageInfo", "misc/messageError", "misc/lobbyBox",
            "cards/card", "components/battery", "components/cabin", "components/storage");

    /**
     * Panels that exist only in code, opened over a screen so they can be photographed as well.
     *
     * @param name   what to call the file
     * @param screen the screen to open it over
     * @param open   what opens it
     */
    private record Overlay(String name, String screen, Consumer<StackPane> open) {
    }

    private static final List<Overlay> OVERLAYS = List.of(
            new Overlay("options", "menu", Options::show),
            new Overlay("host", "connect", pane -> HostDialog.show(pane, _ -> { })));

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "/tmp/preview");
        out.mkdirs();

        CountDownLatch done = new CountDownLatch(1);
        Platform.startup(() -> {
            Font.loadFont(Preview.class.getResourceAsStream("/font/Anton-Regular.ttf"), 12);
            next(out, 0, done);
        });
        done.await();
        Platform.exit();
    }

    /**
     * Renders one screen, then the next.
     *
     * A screen only fills itself in once it is on a stage: its contents are sized by listeners on
     * the window and by initialisers that fire a moment after loading. So each one is shown on an
     * invisible stage, given a moment to settle, and only then photographed.
     */
    private static void next(File out, int index, CountDownLatch done) {
        if (index >= SCREENS.size() + PARTS.size() + OVERLAYS.size()) {
            done.countDown();
            return;
        }
        Overlay overlay = index >= SCREENS.size() + PARTS.size()
                ? OVERLAYS.get(index - SCREENS.size() - PARTS.size()) : null;
        boolean isScreen = index < SCREENS.size() || overlay != null;
        String screen = overlay != null ? overlay.screen()
                : isScreen ? SCREENS.get(index) : PARTS.get(index - SCREENS.size());
        String path = isScreen ? "/fxml/screens/" + screen + ".fxml" : "/fxml/" + screen + ".fxml";
        String name = overlay != null ? overlay.name()
                : screen.contains("/") ? screen.substring(screen.indexOf('/') + 1) : screen;
        Stage stage = new Stage();
        try {
            Parent root = new FXMLLoader(Preview.class.getResource(path), I18n.bundle()).load();
            Scene scene = isScreen ? new Scene(root, 1600, 900) : new Scene(root);
            if (!isScreen) {
                scene.setFill(javafx.scene.paint.Color.web("#1A1240"));
            }
            URL theme = Preview.class.getResource("/css/theme.css");
            if (theme != null) {
                scene.getStylesheets().add(theme.toExternalForm());
            }
            stage.setScene(scene);
            stage.setOpacity(0);
            if (isScreen) {
                stage.setWidth(1600);
                stage.setHeight(900);
            }
            stage.show();

            if (isScreen && root instanceof StackPane pane) {
                // The cog is attached by the navigation, not by the layout, so the preview has to
                // attach it too — otherwise the shots show a screen the game never displays.
                Options.attachTo(pane);
                if (overlay != null) {
                    overlay.open().accept(pane);
                }
            }

            PauseTransition settle = new PauseTransition(Duration.millis(1400));
            settle.setOnFinished(_ -> {
                try {
                    write(scene.snapshot(null), new File(out, name + ".png"));
                    System.out.println("  reso    " + name);
                } catch (Throwable t) {
                    System.out.println("  fallito " + name + " — " + t);
                } finally {
                    stage.close();
                    next(out, index + 1, done);
                }
            });
            settle.play();
        } catch (Throwable t) {
            String why = t.getCause() != null ? String.valueOf(t.getCause()) : String.valueOf(t);
            System.out.println("  saltato " + name + " — " + why.replaceAll("\\s+", " "));
            stage.close();
            next(out, index + 1, done);
        }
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
