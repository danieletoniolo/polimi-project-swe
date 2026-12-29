package it.polimi.ingsw.view.gui;

import javafx.scene.layout.HBox;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.geometry.Pos;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.event.game.serverToClient.player.*;
import it.polimi.ingsw.event.game.serverToClient.spaceship.*;
import it.polimi.ingsw.event.lobby.serverToClient.*;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.gui.controllers.misc.Options;
import it.polimi.ingsw.view.gui.screens.MenuController;
import it.polimi.ingsw.view.gui.sound.Music;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.scene.text.Font;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.gui.utils.Animations;

/**
 * Main GUI manager class for the application.
 * Extends JavaFX Application and implements the Manager interface.
 * Handles scene transitions, event notifications, and GUI updates.
 */
public class GuiManager extends Application {
    /** Main JavaFX scene for the application. */
    private static Scene scene;
    /** Root node of the current scene. */
    private static Parent root;
    /** Controller observing the MiniModel for GUI updates. */
    private static volatile MiniModelObserver controller;


    private GuiScene currentScene;

    /**
     * The one GuiManager there is.
     * <p>
     * There used to be two: Client built one and passed it to the event handler, and
     * {@code Application.launch} reflectively built another to open the window. They disagreed
     * about which screen was showing, and a change of language ran the swap twice.
     */
    private static GuiManager instance;

    /**
     * Constructs a new GuiManager and initializes the root node as a StackPane.
     */
    public GuiManager() {
        root = new StackPane();
        // A layout resolves its %keys when it is loaded, so the way to change language without
        // restarting is to load the screen again. Every screen already rebuilds itself from the
        // MiniModel on react(), and the cross fade hides the seam.
        I18n.onChange(() -> {
            if (currentScene != null) {
                navigateTo(currentScene);
            }
        });
    }

    public static Scene getScene() {
        return scene;
    }

    /**
     * Wires the event handler to the instance JavaFX actually opened the window with.
     * <p>
     * JavaFX calls this before {@code start}, off the interface thread, which is the right moment:
     * the listeners have to be registered before anything can connect, or the server's answer
     * arrives with nobody listening for it.
     */
    @Override
    public void init() {
        instance = this;
        ClientBoot.open(() -> new GuiEvents(this));
    }

    /** Asks before closing a window that is holding a game open for other people. */
    private static void confirmQuit(StackPane pane) {
        Label title = new Label(I18n.get("host.quitTitle"));
        title.getStyleClass().add("gt-title-small");

        Label warning = new Label(I18n.get("host.quitWarning"));
        warning.getStyleClass().add("gt-label");
        warning.setWrapText(true);
        warning.setMaxWidth(400);

        Button quit = new Button(I18n.get("host.quitConfirm"));
        quit.getStyleClass().add("gt-button-danger");

        Button stay = new Button(I18n.get("common.cancel"));
        stay.getStyleClass().addAll("gt-outline", "gt-button-compact");

        HBox buttons = new HBox(12, stay, quit);
        buttons.setAlignment(Pos.CENTER);

        StackPane overlay = Dialogs.show(pane, Dialogs.panel(460, title, warning, buttons), false);
        stay.setOnAction(_ -> Dialogs.dismiss(pane, overlay));
        quit.setOnAction(_ -> {
            Platform.exit();
            System.exit(0);
        });
    }

    /**
     * Leaves the connect screen once a server has answered.
     */
    public static void showLogin() {
        if (instance != null) {
            instance.navigateTo(GuiScene.LOGIN);
        }
    }

    /** The list of games and, over it, the questions a new one starts from. */
    void newGame() {
        navigateTo(GuiScene.MENU);
        Platform.runLater(() -> {
            if (controller instanceof MenuController menu) {
                menu.askForGame();
            }
        });
    }

    /** The games there are to choose from. */
    public static void showGames() {
        instance.navigateTo(GuiScene.MENU);
    }

    /** Leaves the server, if there is one still, and asks again where to play. */
    public static void backToStart() {
        // It waits for whatever is being drawn about the old game, so not on the thread that draws.
        Thread.ofVirtual().name("gui-start-over").start(() -> {
            ClientBoot.startOver();
            instance.navigateTo(GuiScene.CONNECT);
        });
    }

    /**
     * Starts the JavaFX application, sets up the initial login scene, and initializes the controller.
     *
     * @param stage the primary stage for this application
     */
    @Override
    public void start(Stage stage) {
        scene = new Scene(root);
        // Lamiera is for titles and numbers: the letters of the logo. Barlow is everything else: the system's own
        // font is a different one on every machine, and on a Mac JavaFX sets it far too tight.
        for (String face : List.of("Lamiera-Regular", "BarlowSemiCondensed-Medium", "BarlowSemiCondensed-Bold")) {
            Font.loadFont(Objects.requireNonNull(getClass().getResourceAsStream("/font/" + face + ".ttf")), 12);
        }

        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/css/theme.css")).toExternalForm());

        // Open at the size the screens are drawn for, so the game does not start permanently
        // shrunk to two thirds — but never larger than the display it has to fit on.
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.min(Scaling.DESIGN_WIDTH, screen.getWidth()));
        stage.setHeight(Math.min(Scaling.DESIGN_HEIGHT, screen.getHeight()));
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.centerOnScreen();
        stage.setTitle("Galaxy Trucker");
        stage.getIcons().add(new Image(getClass().getResourceAsStream("/image/background/galaxyTruckerIcon.png")));
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            // A hosted game lives in this program: closing the window drops every player
            // connected to it, and there is no way to hand the game over. So it asks first.
            if (GameServer.running().isPresent() && root instanceof StackPane pane) {
                event.consume();
                confirmQuit(pane);
                return;
            }
            Platform.exit();
            System.exit(0);
        });
        // A button is heard being pressed, whatever it does and however it was: the mouse, or the keyboard.
        scene.addEventFilter(ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof ButtonBase) {
                Sounds.play(Sound.BUTTON);
            }
        });
        Sounds.prepare();
        stage.show();
        // Nothing is connected yet: the first screen is the one that asks where to play.
        navigateTo(GuiScene.CONNECT);
    }

    /** Tells the screen on show that the model has changed. */
    void react() {
        if (controller != null) {
            controller.react();
        }
    }

    /**
     * Has a screen drawn again, unless another one has taken its place by the time its turn comes.
     * <p>
     * A ship is one node, and the last screen to ask for it has it. The answer to whoever was the
     * last to confirm came when the next screen was already open: the old one drew itself once more,
     * nobody saw it, and the ship was gone from the new one.
     *
     * @param screen  the screen that wants to be drawn
     * @param drawing how it is drawn
     */
    public static void redraw(MiniModelObserver screen, Runnable drawing) {
        Platform.runLater(() -> {
            // With no window at all, as in the tools that photograph a screen, it is always its turn.
            if (controller == null || controller == screen) {
                drawing.run();
            }
        });
    }

    /** The screen on show. */
    GuiScene currentScene() {
        return currentScene;
    }

    /** The root of the screen on show, for what has to appear over it. */
    Parent root() {
        return root;
    }

    /**
     * Opens a screen, replacing whatever is showing.
     * <p>
     * There were seven of these, identical but for the file they loaded. They also ran straight
     * off whichever thread asked — usually the network one — while touching the scene graph,
     * which only the JavaFX thread may do.
     *
     * @param target the screen to open
     */
    void navigateTo(GuiScene target) {
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(target.fxml), I18n.bundle());
                Parent next = loader.load();
                controller = loader.getController();
                controller.react();
                // Every screen gets the options cog here, so no layout file has to ask for it and
                // a screen added later cannot forget it.
                if (next instanceof StackPane pane) {
                    Options.attachTo(pane);
                }
                Animations.crossFade(scene, next);
                root = next;
                currentScene = target;
                Music.play(switch (target) {
                    case BUILDING, VALIDATION, CREW -> Music.Track.BUILDING;
                    case CARDS -> Music.Track.FLIGHT;
                    default -> Music.Track.MENU;
                });
            } catch (IOException e) {
                Logger.getInstance().logError("Could not open " + target + ": " + e, true);
            }
        });
    }
}
