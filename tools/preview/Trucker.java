import com.sun.javafx.tk.TKClipboard;
import com.sun.javafx.cursor.CursorFrame;
import com.sun.javafx.embed.AbstractEvents;
import com.sun.javafx.embed.EmbeddedSceneInterface;
import com.sun.javafx.embed.EmbeddedStageInterface;
import com.sun.javafx.embed.HostInterface;
import com.sun.javafx.scene.SceneHelper;
import com.sun.javafx.stage.EmbeddedWindow;
import it.polimi.ingsw.controller.MatchController;
import it.polimi.ingsw.model.game.board.Board;
import it.polimi.ingsw.model.player.PlayerData;
import it.polimi.ingsw.model.spaceship.Battery;
import it.polimi.ingsw.model.spaceship.Cabin;
import it.polimi.ingsw.model.spaceship.Component;
import it.polimi.ingsw.model.spaceship.Storage;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.util.Pair;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.Preferences;
import java.util.prefs.PreferencesFactory;
import java.util.stream.Collectors;

/**
 * Somebody at the table who does as they are told: the real client, in a window nobody sees, played
 * by sending it a line at a time.
 *
 * The other tools draw one screen with a game made up for it. This one is in a game, with a server and
 * other players, so it finds what only happens there: a tile that has been in a hand, on a pile and on
 * a ship, a button that is under something, a player who sees something else than what happened. A click
 * goes through the scene as the mouse's do, so what is covered cannot be pressed.
 *
 *   java -Duser.home=DIR -cp target/libs/Client.jar tools/preview/Trucker.java PORT [WIDTH HEIGHT]
 *   echo "press Pronto" | nc 127.0.0.1 PORT
 *
 * It neither reads nor writes the settings and the clipboard of whoever runs it, and it plays without a sound.
 * Commands: see, press TEXT, cell COL ROW, reserve N, pile N, at X Y, key K, type TEXT, size W H,
 * shot FILE, check (is everything where it belongs), view (the game as this player sees it), truth (as the
 * server has it, from whoever hosts), clip [TEXT] (what is on its clipboard, or something to put there), quit.
 */
public class Trucker {
    private static final ConcurrentLinkedQueue<String> TROUBLE = new ConcurrentLinkedQueue<>();
    private static Scene scene;

    /** How long an answer is waited for, in thousandths of a second. */
    private static final int PATIENCE = Integer.getInteger("patience", 450);

    public static void main(String[] args) throws Exception {
        System.setProperty("java.util.prefs.PreferencesFactory", Forgetful.class.getName());
        System.setProperty("glass.taskbarApplication", "false");
        for (Class<?> channel : List.of(it.polimi.ingsw.view.gui.sound.Sounds.class, it.polimi.ingsw.view.gui.sound.Music.class)) {
            Field on = channel.getDeclaredField("enabled");
            on.setAccessible(true);
            on.set(null, false);
        }
        it.polimi.ingsw.utils.I18n.setLocale(Locale.ITALIAN);
        PrintStream err = System.err;
        System.setErr(new PrintStream(err, true) {
            @Override
            public void println(String line) {
                TROUBLE.add("stderr: " + line);
                super.println(line);
            }

            @Override
            public void println(Object line) {
                TROUBLE.add("stderr: " + line);
                super.println(line);
            }
        });
        if (args.length > 2) {
            Hidden.width = Integer.parseInt(args[1]);
            Hidden.height = Integer.parseInt(args[2]);
        }
        Thread orders = new Thread(() -> listen(Integer.parseInt(args[0])), "orders");
        orders.setDaemon(true);
        orders.start();
        Logger.getInstance(false, true);
        Application.launch(Hidden.class);
    }

    /**
     * The game, taken out of its window into one that is only in memory: off the desktop the system
     * shrinks a window to nothing, and on it even an invisible one takes the clicks meant for others.
     */
    public static class Hidden extends GuiManager implements HostInterface {
        static int width = 1600, height = 900;
        private static EmbeddedStageInterface frame;
        private static EmbeddedSceneInterface glass;

        @Override
        public void start(Stage window) {
            Platform.setImplicitExit(false);
            try {
                Field clipboard = Clipboard.class.getDeclaredField("systemClipboard");
                clipboard.setAccessible(true);
                clipboard.set(null, ownClipboard());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            window.setOpacity(0);
            super.start(window);
            scene = window.getScene();
            window.hide();
            window.setScene(new Scene(new Group()));
            EmbeddedWindow home = new EmbeddedWindow(this);
            home.setScene(scene);
            home.show();
            try {
                // Taking a picture of a scene that was given no size shrinks it to what it holds.
                Field sized = Scene.class.getDeclaredField("sizeInitialized");
                sized.setAccessible(true);
                sized.set(scene, true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        static void size(int wide, int high) {
            width = wide;
            height = high;
            frame.setSize(width, height);
            glass.setSize(width, height);
        }

        @Override
        public void setEmbeddedStage(EmbeddedStageInterface stage) {
            frame = stage;
            if (stage != null) {
                stage.setSize(width, height);
                stage.setFocused(true, AbstractEvents.FOCUSEVENT_ACTIVATED);
            }
        }

        @Override
        public void setEmbeddedScene(EmbeddedSceneInterface inside) {
            glass = inside;
            if (inside != null) {
                inside.setPixelScaleFactors(1, 1);
                inside.setSize(width, height);
            }
        }

        @Override
        public boolean requestFocus() {
            return true;
        }

        @Override
        public boolean traverseFocusOut(boolean forward) {
            return false;
        }

        @Override
        public void repaint() {
        }

        @Override
        public void setPreferredSize(int width, int height) {
        }

        @Override
        public void setEnabled(boolean enabled) {
        }

        @Override
        public void setCursor(CursorFrame cursor) {
        }

        @Override
        public boolean grabFocus() {
            return true;
        }

        @Override
        public void ungrabFocus() {
        }
    }

    // --- being told what to do -------------------------------------------------------------------

    private static void listen(int port) {
        try (ServerSocket door = new ServerSocket(port, 5, InetAddress.getLoopbackAddress())) {
            while (true) {
                try (Socket caller = door.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(caller.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder answer = new StringBuilder();
                    for (String line; (line = in.readLine()) != null && !line.isBlank(); ) {
                        String said;
                        try {
                            said = obey(line.trim());
                        } catch (Exception e) {
                            said = "!! " + (e.getCause() == null ? e : e.getCause());
                        }
                        if (!said.isEmpty()) {
                            answer.append(said).append('\n');
                        }
                    }
                    for (String trouble; (trouble = TROUBLE.poll()) != null; ) {
                        answer.append("!! ").append(trouble).append('\n');
                    }
                    caller.getOutputStream().write(answer.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    /** One each, as on two computers, and not the one of the person at this one. */
    private static Clipboard ownClipboard() throws ReflectiveOperationException {
        Map<Object, Object> holds = new ConcurrentHashMap<>();
        TKClipboard inside = (TKClipboard) Proxy.newProxyInstance(Trucker.class.getClassLoader(), new Class<?>[]{TKClipboard.class}, (_, method, args) ->
                switch (method.getName()) {
                    case "putContent" -> {
                        holds.clear();
                        for (Pair<?, ?> one : (Pair<?, ?>[]) args[0]) {
                            holds.put(one.getKey(), one.getValue());
                        }
                        yield true;
                    }
                    case "getContent" -> holds.get(args[0]);
                    case "hasContent" -> holds.containsKey(args[0]);
                    case "getContentTypes" -> holds.keySet();
                    case "hashCode" -> 0;
                    default -> null;
                });
        Constructor<Clipboard> make = Clipboard.class.getDeclaredConstructor(TKClipboard.class);
        make.setAccessible(true);
        return make.newInstance(inside);
    }

    private static String clip(String text) {
        if (!text.isEmpty()) {
            Clipboard.getSystemClipboard().setContent(Map.of(DataFormat.PLAIN_TEXT, text));
        }
        return String.valueOf(Clipboard.getSystemClipboard().getString());
    }

    private static String obey(String line) throws Exception {
        String[] words = line.split(" ", 2);
        String rest = words.length > 1 ? words[1] : "";
        String[] more = rest.split(" ");
        String said = switch (words[0]) {
            case "see" -> fx(Trucker::see);
            case "offers" -> fx(Trucker::offers);
            case "toasts" -> fx(() -> all(root()).stream().filter(n -> n.getStyleClass().contains("gt-toast-error") || n.getStyleClass().contains("gt-toast-info"))
                    .map(n -> ((Label) n.lookup(".gt-label")).getText()).collect(Collectors.joining("\n")));
            case "press" -> press(rest);
            case "cell" -> {
                int col = Integer.parseInt(more[0]) - 1, row = Integer.parseInt(more[1]) - 1;
                yield click(middle(fx(() -> mine().cellBounds(row, col))), null);
            }
            case "reserve" -> click(middle(fx(() -> slot(Integer.parseInt(more[0])))), null);
            case "pile" -> {
                Node tile = Nodes.of(MiniModel.getInstance().getViewablePile().getViewableComponents().get(Integer.parseInt(more[0]))).getValue0();
                yield click(middle(fx(() -> where(tile))), tile);
            }
            case "at" -> click(new Point2D(Double.parseDouble(more[0]), Double.parseDouble(more[1])), null);
            case "size" -> {
                fx(() -> {
                    Hidden.size(Integer.parseInt(more[0]), Integer.parseInt(more[1]));
                    return null;
                });
                settle();
                yield fx(() -> (int) scene.getWidth() + "x" + (int) scene.getHeight());
            }
            case "key" -> key(KeyCode.valueOf(more[0]));
            case "type" -> type(rest);
            case "shot" -> fx(() -> shot(rest));
            case "check" -> {
                // Between one screen and the next the ship is on neither: it is given the time to arrive.
                for (int i = 0; i < 10 && !fx(Trucker::shipOnShow); i++) {
                    Thread.sleep(100);
                }
                List<String> wrong = fx(Trucker::check);
                yield wrong.isEmpty() ? "" : wrong.stream().map(w -> "?? " + w).collect(Collectors.joining("\n"));
            }
            case "view" -> fx(Trucker::view);
            case "truth" -> truth();
            case "clip" -> fx(() -> clip(rest));
            case "wait" -> {
                Thread.sleep(Long.parseLong(rest));
                yield "";
            }
            case "quit" -> {
                new Thread(() -> {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException _) {
                    }
                    Runtime.getRuntime().halt(0);
                }).start();
                yield "";
            }
            default -> "!! what is " + words[0] + "?";
        };
        return said;
    }

    // --- hands -----------------------------------------------------------------------------------

    /** Presses the button that says that, or is called that. */
    private static String press(String text) throws Exception {
        boolean named = text.startsWith("#");
        Node button = fx(() -> all(root()).stream()
                .filter(node -> shown(node) && (named ? text.substring(1).equals(node.getId())
                        : node instanceof Labeled labelled && text.equals(labelled.getText()) && (node instanceof ButtonBase || pressable(node) != null)))
                .reduce((_, last) -> last).map(node -> node instanceof ButtonBase || named ? node : pressable(node)).orElse(null));
        if (button == null) {
            return "!! no button \"" + text + "\"; there are " + fx(Trucker::buttons);
        }
        if (fx(button::isDisabled)) {
            return "!! \"" + text + "\" is disabled";
        }
        return click(middle(fx(() -> where(button))), button);
    }

    private static Node pressable(Node node) {
        while (node != null && node.getOnMouseClicked() == null) {
            node = node.getParent();
        }
        return node == null || node.getStyleClass().contains("gt-scrim") ? null : node;
    }

    /** Moves there, presses and lets go. What is on top there takes it, whoever it was meant for. */
    private static String click(Point2D at, Node meant) throws Exception {
        Node[] hit = new Node[1];
        fx(() -> {
            EventHandler<MouseEvent> who = event -> hit[0] = event.getTarget() instanceof Node node ? node : null;
            scene.addEventFilter(MouseEvent.MOUSE_PRESSED, who);
            SceneHelper.processMouseEvent(scene, mouse(MouseEvent.MOUSE_MOVED, at, false, 0));
            SceneHelper.processMouseEvent(scene, mouse(MouseEvent.MOUSE_PRESSED, at, true, 1));
            SceneHelper.processMouseEvent(scene, mouse(MouseEvent.MOUSE_RELEASED, at, false, 1));
            scene.removeEventFilter(MouseEvent.MOUSE_PRESSED, who);
            return null;
        });
        settle();
        if (meant != null) {
            for (Node node = hit[0]; node != meant; node = node.getParent()) {
                if (node == null) {
                    return "!! " + name(meant) + " is under " + name(hit[0]);
                }
            }
        }
        return "";
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, Point2D at, boolean down, int clicks) {
        return new MouseEvent(type, at.getX(), at.getY(), at.getX(), at.getY(),
                clicks == 0 ? MouseButton.NONE : MouseButton.PRIMARY, clicks, false, false, false, false, down, false, false, true, false, clicks > 0, null);
    }

    private static String key(KeyCode code) throws Exception {
        fx(() -> {
            for (var type : List.of(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) {
                SceneHelper.processKeyEvent(scene, new KeyEvent(type, KeyEvent.CHAR_UNDEFINED, code.getName(), code, false, false, false, false));
            }
            return null;
        });
        settle();
        return "";
    }

    private static String type(String text) throws Exception {
        fx(() -> {
            TextInputControl field = (TextInputControl) all(root()).stream().filter(n -> n instanceof TextInputControl && shown(n)).findFirst().orElseThrow();
            field.requestFocus();
            field.setText(text);
            return null;
        });
        return "";
    }

    /** Long enough for the server to have answered and for whatever fades to have gone. */
    private static void settle() throws Exception {
        Thread.sleep(PATIENCE);
        fx(() -> null);
        fx(() -> null);
    }

    // --- eyes ------------------------------------------------------------------------------------

    private static String see() {
        StringBuilder out = new StringBuilder();
        out.append(field(field(null, GuiManager.class, "instance"), GuiManager.class, "currentScene"));
        for (String style : List.of("gt-title", "gt-title-small", "gt-heading", "gt-order-text", "gt-label", "gt-label-dim")) {
            for (Node node : root().lookupAll("." + style)) {
                if (node instanceof Label label && shown(label) && label.getText() != null && !label.getText().isBlank()) {
                    out.append(" | ").append(label.getText().replace('\n', ' '));
                }
            }
        }
        out.append("\n  buttons: ").append(buttons());
        long lit = tiles(MiniModel.getInstance().getClientPlayer()).stream().filter(t -> Nodes.of(t).getValue0().getEffect() != null).count();
        if (lit > 0) {
            out.append("\n  lit:");
            for (ComponentView tile : tiles(MiniModel.getInstance().getClientPlayer())) {
                if (Nodes.of(tile).getValue0().getEffect() != null) {
                    out.append(' ').append(tile.getType()).append('@').append(tile.getCol()).append(',').append(tile.getRow());
                }
            }
        }
        return out.toString();
    }

    /** Everything that would answer a click right now, one to a line, as the order that clicks it. */
    private static String offers() {
        List<String> offers = new ArrayList<>();
        for (Node node : all(root())) {
            if (!shown(node) || node.isDisabled() || node.getStyleClass().contains("gt-gear") || node.getStyleClass().contains("gt-scrim")
                    || !(node instanceof ButtonBase) && node.getOnMouseClicked() == null) {
                continue;
            }
            Point2D at = middle(where(node));
            Node up = top(at);
            while (up != null && up != node) {
                up = up.getParent();
            }
            if (up == null) {
                continue;
            }
            ComponentView tile = tiles().stream().filter(t -> Nodes.of(t).getValue0() == node).findFirst().orElse(null);
            offers.add(node instanceof ButtonBase button ? button.getText() == null || button.getText().isEmpty() ? spot("button", at) : "press " + button.getText()
                    : tile != null ? "cell " + tile.getCol() + " " + tile.getRow() + " " + tile.getType()
                    : spot(node.getId() == null ? String.join(".", node.getStyleClass()) : node.getId(), at));
        }
        return String.join("\n", offers);
    }

    private static String spot(String what, Point2D at) {
        return String.format(Locale.ROOT, "at %.0f %.0f %s", at.getX(), at.getY(), what.isEmpty() ? "?" : what);
    }

    /** What the mouse would touch there. */
    private static Node top(Point2D at) {
        Node[] hit = new Node[1];
        EventHandler<MouseEvent> who = event -> hit[0] = event.getTarget() instanceof Node node ? node : null;
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, who);
        SceneHelper.processMouseEvent(scene, mouse(MouseEvent.MOUSE_MOVED, at, false, 0));
        scene.removeEventFilter(MouseEvent.MOUSE_MOVED, who);
        return hit[0];
    }

    /** The places of this player's ship, empty ones included. */
    private static List<ComponentView> tiles() {
        PlayerDataView player = MiniModel.getInstance().getClientPlayer();
        return player == null ? List.of() : Arrays.stream(player.getShip().getSpaceShip()).flatMap(Arrays::stream).filter(t -> t != null).toList();
    }

    private static List<String> buttons() {
        List<String> labels = new ArrayList<>();
        for (Node node : all(root())) {
            if (node instanceof ButtonBase button && shown(button) && !button.getStyleClass().contains("gt-gear") && button.getText() != null) {
                labels.add(button.getText() + (button.isDisabled() ? " (off)" : ""));
            }
        }
        return labels;
    }

    private static String shot(String file) {
        try {
            WritableImage seen = scene.snapshot(null);
            int width = (int) seen.getWidth(), height = (int) seen.getHeight();
            int[] pixels = new int[width * height];
            seen.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            image.setRGB(0, 0, width, height, pixels, 0, width);
            ImageIO.write(image, "png", new File(file));
            return "";
        } catch (Exception e) {
            return "!! " + e;
        }
    }

    // --- is everything where it belongs ----------------------------------------------------------

    /** Whether the player can see their own ship, on the screens that are about it. */
    private static boolean shipOnShow() {
        MiniModel mm = MiniModel.getInstance();
        return switch (mm.getGamePhase()) {
            case BUILDING, VALIDATION, CREW, CARDS -> mm.getClientPlayer() == null
                    || Nodes.of(mm.getClientPlayer().getShip()).getValue0().getScene() == scene;
            case null, default -> true;
        };
    }

    private static List<String> check() {
        List<String> wrong = new ArrayList<>();
        MiniModel mm = MiniModel.getInstance();
        if (mm.getClientPlayer() == null || mm.getBoardView() == null) {
            return wrong;
        }
        if (!shipOnShow()) {
            wrong.add("the ship is not on the screen");
        }
        List<PlayerDataView> players = new ArrayList<>(mm.getOtherPlayers());
        players.add(mm.getClientPlayer());
        for (PlayerDataView player : players) {
            var ship = Nodes.of(player.getShip());
            if (ship.getValue0().getScene() == null || !shown(ship.getValue0())) {
                continue;
            }
            SpaceShipController hull = ship.getValue1();
            GridPane grid = (GridPane) field(hull, SpaceShipController.class, "shipGrid");
            int expected = 0;
            ComponentView[][] cells = player.getShip().getSpaceShip();
            for (int r = 0; r < cells.length; r++) {
                for (int c = 0; c < cells[r].length; c++) {
                    if (cells[r][c] != null) {
                        expected++;
                        String who = player.getUsername() + "'s " + cells[r][c].getType() + " at " + (c + 1 + SpaceShipView.COL_OFFSET) + "," + (r + 1 + SpaceShipView.ROW_OFFSET);
                        fits(wrong, who, cells[r][c], hull.cellBounds(r + SpaceShipView.ROW_OFFSET, c + SpaceShipView.COL_OFFSET), grid);
                    }
                }
            }
            if (grid.getChildren().size() != expected) {
                wrong.add(player.getUsername() + "'s ship shows " + grid.getChildren().size() + " tiles and has " + expected);
            }
            List<ComponentView> aside = player.getShip().getDiscardReservedPile().getReserved().stream().filter(t -> t != null).toList();
            if (hull.getReserveLostGrid().getChildren().size() != Math.min(2, aside.size())) {
                wrong.add(player.getUsername() + " has " + aside.size() + " tiles aside and " + hull.getReserveLostGrid().getChildren().size() + " are shown");
            }
            List<Bounds> taken = new ArrayList<>();
            for (Node tile : hull.getReserveLostGrid().getChildren()) {
                Bounds at = where(tile);
                Bounds slot = null;
                for (int i = 0; i < 2; i++) {
                    Bounds s = slot(hull, i);
                    slot = slot == null || middle(s).distance(middle(at)) < middle(slot).distance(middle(at)) ? s : slot;
                }
                if (middle(slot).distance(middle(at)) > 1.5 || at.getWidth() > slot.getWidth() + 1 || Math.abs(at.getWidth() - at.getHeight()) > 1) {
                    wrong.add(player.getUsername() + "'s tile aside is at " + say(at) + " and its box at " + say(slot));
                }
                if (taken.stream().anyMatch(b -> middle(b).distance(middle(at)) < 5)) {
                    wrong.add(player.getUsername() + " has two tiles aside in one place");
                }
                taken.add(at);
            }
        }
        Node hand = root().lookup("#handComponent");
        if (hand != null) {
            var edge = ((Region) hand).getInsets();
            fits(wrong, "the tile in hand", mm.getClientPlayer().getHand(), hand.localToScene(new javafx.geometry.BoundingBox(edge.getLeft(), edge.getTop(),
                    hand.getLayoutBounds().getWidth() - edge.getLeft() - edge.getRight(), hand.getLayoutBounds().getHeight() - edge.getTop() - edge.getBottom())), (Parent) hand);
        }
        if (root().lookup("#pile") != null) {
            for (ComponentView tile : mm.getViewablePile().getViewableComponents()) {
                Bounds at = where(Nodes.of(tile).getValue0());
                double scale = root().lookup("#pile").getLocalToSceneTransform().getMxx();
                if (Nodes.of(tile).getValue0().getScene() == null || Math.abs(at.getWidth() / scale - 100) > 1 || Math.abs(at.getHeight() / scale - 100) > 1) {
                    wrong.add("tile " + tile.getID() + " on the pile is " + say(at));
                }
            }
        }
        for (Node node : all(root())) {
            if (node instanceof Labeled text && shown(text) && text.getText() != null && !text.getText().isEmpty() && !text.isWrapText()
                    && text.lookup(".text") instanceof javafx.scene.text.Text drawn && !drawn.getText().equals(text.getText())) {
                wrong.add("\"" + text.getText() + "\" is cut to \"" + drawn.getText() + "\"");
            }
            if (node instanceof Button && shown(node)) {
                Bounds at = where(node);
                if (at.getMinX() < -1 || at.getMinY() < -1 || at.getMaxX() > scene.getWidth() + 1 || at.getMaxY() > scene.getHeight() + 1) {
                    wrong.add(name(node) + " is off the window at " + say(at));
                }
            }
        }
        return wrong;
    }

    private static void fits(List<String> wrong, String who, ComponentView tile, Bounds place, Parent holder) {
        Node node = Nodes.of(tile).getValue0();
        Bounds at = where(node);
        if (node.getScene() == null || node.getParent() != holder) {
            wrong.add(who + " is not there: it is in " + name(node.getParent()));
        } else if (Math.abs(at.getWidth() - place.getWidth()) > 1 || Math.abs(at.getHeight() - place.getHeight()) > 1 || middle(at).distance(middle(place)) > 1) {
            wrong.add(who + " is " + say(at) + " in a place of " + say(place));
        } else if (((Parent) node).getChildrenUnmodifiable().getFirst() instanceof ImageView image && image.getImage() != null
                && Math.abs(image.localToScene(image.getBoundsInLocal()).getWidth() - place.getWidth()) > 1.5) {
            wrong.add(who + " is drawn " + say(image.localToScene(image.getBoundsInLocal())) + " in a place of " + say(place));
        }
    }

    // --- the game, as seen and as it is ----------------------------------------------------------

    private static String view() {
        MiniModel mm = MiniModel.getInstance();
        List<PlayerDataView> players = new ArrayList<>(mm.getOtherPlayers());
        if (mm.getClientPlayer() == null) {
            return "no game; " + mm.getNickname() + " " + mm.getUserID() + ", " + mm.getLobbiesView().size() + " in the list, "
                    + players.size() + " others, " + mm.getBoardView() + " " + mm.getCurrentLobby() + " " + mm.getInvitedTo();
        }
        players.add(mm.getClientPlayer());
        Map<String, String> lines = new TreeMap<>();
        for (PlayerDataView player : players) {
            StringBuilder line = new StringBuilder(" coins=" + player.getCoins());
            line.append(" step=").append(mm.getBoardView().getPlayerPositions().stream().filter(p -> p.getValue0() == player.getMarkerView()).map(p -> String.valueOf(p.getValue1())).findFirst().orElse("-"));
            line.append(" aside=").append(player.getShip().getDiscardReservedPile().getReserved().stream().filter(t -> t != null).map(ComponentView::getID).sorted().toList());
            ComponentView[][] cells = player.getShip().getSpaceShip();
            for (int r = 0; r < cells.length; r++) {
                for (int c = 0; c < cells[r].length; c++) {
                    ComponentView tile = cells[r][c];
                    if (tile == null || tile.getType() == ComponentTypeView.GENERIC) {
                        continue;
                    }
                    line.append(' ').append(c + 1 + SpaceShipView.COL_OFFSET).append(',').append(r + 1 + SpaceShipView.ROW_OFFSET).append(':').append(tile.getID()).append('r').append(tile.getClockWise() % 4);
                    switch (tile) {
                        case CabinView cabin -> line.append(cabin.getCrewNumber() == 0 ? "/0" : "/" + cabin.getCrewNumber() + (cabin.hasBrownAlien() ? "b" : cabin.hasPurpleAlien() ? "p" : ""));
                        case BatteryView battery -> line.append('/').append(battery.getNumberOfBatteries());
                        case StorageView storage -> line.append('/').append(Arrays.stream(storage.getGoods()).filter(g -> g != null).map(g -> g.name().substring(0, 1)).sorted().collect(Collectors.joining()));
                        default -> {
                        }
                    }
                }
            }
            lines.put(player.getUsername(), line.toString());
        }
        return lines.entrySet().stream().map(e -> e.getKey() + e.getValue()).collect(Collectors.joining("\n"));
    }

    private static String truth() throws Exception {
        Object match = MatchController.getInstance();
        if (match == null) {
            return "!! not the one who hosts";
        }
        StringBuilder out = new StringBuilder();
        for (Object game : ((Map<?, ?>) field(match, MatchController.class, "gameControllers")).values()) {
            Object state = field(game, game.getClass(), "state");
            Class<?> base = it.polimi.ingsw.model.state.State.class;
            Board board = (Board) field(state, base, "board");
            Map<String, String> lines = new TreeMap<>();
            List<PlayerData> everybody = new ArrayList<>(board.getInGamePlayers());
            everybody.addAll(board.getGaveUpPlayers());
            for (Object p : (List<?>) field(state, base, "players")) {
                if (p != null && everybody.stream().noneMatch(e -> e.getColor() == ((PlayerData) p).getColor())) {
                    everybody.add((PlayerData) p);
                }
            }
            for (PlayerData player : everybody) {
                StringBuilder line = new StringBuilder(" coins=" + player.getCoins());
                boolean flying = board.getInGamePlayers().contains(player);
                line.append(" step=").append(flying ? String.valueOf(player.getModuleStep(board.getStepsForALap())) : "-");
                List<Integer> aside = new ArrayList<>(player.getSpaceShip().getReservedComponents().stream().map(Component::getID).toList());
                aside.addAll(player.getSpaceShip().getLostComponents().stream().map(Component::getID).toList());
                line.append(" aside=").append(aside.stream().sorted().toList());
                for (int r = 0; r < 12; r++) {
                    for (int c = 0; c < 12; c++) {
                        Component tile = player.getSpaceShip().getComponent(r, c);
                        if (tile == null) {
                            continue;
                        }
                        line.append(' ').append(c + 1).append(',').append(r + 1).append(':').append(tile.getID()).append('r').append(tile.getClockwiseRotation() % 4);
                        switch (tile) {
                            case Cabin cabin -> line.append('/').append(cabin.getCrewNumber()).append(cabin.hasBrownAlien() ? "b" : cabin.hasPurpleAlien() ? "p" : "");
                            case Battery battery -> line.append('/').append(battery.getEnergyNumber());
                            case Storage storage -> line.append('/').append(storage.getGoods().stream().filter(g -> g != null).map(g -> g.getColor().name().substring(0, 1)).sorted().collect(Collectors.joining()));
                            default -> {
                            }
                        }
                    }
                }
                lines.put(player.getUsername(), line.toString());
            }
            out.append(lines.entrySet().stream().map(e -> e.getKey() + e.getValue()).collect(Collectors.joining("\n")));
        }
        return out.toString();
    }

    // --- odds and ends ---------------------------------------------------------------------------

    private static SpaceShipController mine() {
        return Nodes.of(MiniModel.getInstance().getClientPlayer().getShip()).getValue1();
    }

    private static Bounds slot(int which) {
        return slot(mine(), which);
    }

    /** The two dashed boxes of the plan, measured on the picture. */
    private static Bounds slot(SpaceShipController ship, int which) {
        ImageView plan = (ImageView) field(ship, SpaceShipController.class, "backgroundImage");
        double by = plan.getFitWidth() / 948;
        return plan.localToScene(new javafx.geometry.BoundingBox((675.5 + 124 * which) * by, 31.5 * by, 113 * by, 113 * by));
    }

    private static List<ComponentView> tiles(PlayerDataView player) {
        return player == null ? List.of() : Arrays.stream(player.getShip().getSpaceShip()).flatMap(Arrays::stream)
                .filter(t -> t != null && t.getType() != ComponentTypeView.GENERIC).toList();
    }

    private static Parent root() {
        return scene.getRoot();
    }

    private static List<Node> all(Node from) {
        List<Node> nodes = new ArrayList<>(List.of(from));
        if (from instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                nodes.addAll(all(child));
            }
        }
        return nodes;
    }

    private static boolean shown(Node node) {
        if (node.getScene() == null) {
            return false;
        }
        for (Node up = node; up != null; up = up.getParent()) {
            if (!up.isVisible() || up.getOpacity() < 0.05) {
                return false;
            }
        }
        return true;
    }

    private static Bounds where(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    private static Point2D middle(Bounds bounds) {
        return new Point2D(bounds.getCenterX(), bounds.getCenterY());
    }

    private static String say(Bounds b) {
        return String.format(Locale.ROOT, "%.0fx%.0f in %.0f,%.0f", b.getWidth(), b.getHeight(), b.getMinX(), b.getMinY());
    }

    private static String name(Node node) {
        if (node == null) {
            return "nothing";
        }
        return (node instanceof Labeled labelled && labelled.getText() != null ? "\"" + labelled.getText() + "\"" : node.getClass().getSimpleName())
                + (node.getId() == null ? "" : "#" + node.getId()) + (node instanceof Region ? node.getStyleClass() : "");
    }

    private static Object field(Object of, Class<?> in, String name) {
        try {
            Field field = in.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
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
        return result.get(15, TimeUnit.SECONDS);
    }

    /** Settings that last as long as the program: playing here must not change anybody's own. */
    public static class Forgetful implements PreferencesFactory {
        private static final Preferences ROOT = new Memory(null, "");

        @Override
        public Preferences systemRoot() {
            return ROOT;
        }

        @Override
        public Preferences userRoot() {
            return ROOT;
        }
    }

    private static class Memory extends AbstractPreferences {
        private final Map<String, String> values = new ConcurrentHashMap<>();
        private final Map<String, Memory> children = new ConcurrentHashMap<>();

        Memory(AbstractPreferences parent, String name) {
            super(parent, name);
        }

        @Override
        protected void putSpi(String key, String value) {
            values.put(key, value);
        }

        @Override
        protected String getSpi(String key) {
            return values.get(key);
        }

        @Override
        protected void removeSpi(String key) {
            values.remove(key);
        }

        @Override
        protected void removeNodeSpi() {
        }

        @Override
        protected String[] keysSpi() {
            return values.keySet().toArray(String[]::new);
        }

        @Override
        protected String[] childrenNamesSpi() {
            return children.keySet().toArray(String[]::new);
        }

        @Override
        protected AbstractPreferences childSpi(String name) {
            return children.computeIfAbsent(name, n -> new Memory(this, n));
        }

        @Override
        protected void syncSpi() {
        }

        @Override
        protected void flushSpi() {
        }
    }
}
