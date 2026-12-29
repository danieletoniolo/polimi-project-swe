import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Transform;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Draws the pictures the README opens with, out of the game's own art, so they never show a game that
 * is no longer this one. {@code tools/preview/readme.sh} runs it, with the photographs it needs.
 *
 *   java -cp target/libs/Client.jar tools/preview/Showcase.java photographs directory
 */
public class Showcase {
    private static final int WIDE = 1800;
    private static final Color GOLD = Color.web("#FFC23C");
    private static final Color INK = Color.web("#0B0A26");

    private static Path photographs;

    public static void main(String[] args) throws Exception {
        photographs = Path.of(args[0]);
        File out = new File(args[1]);
        out.mkdirs();
        CountDownLatch done = new CountDownLatch(1);
        Platform.startup(() -> {
            try {
                for (String face : List.of("Lamiera-Regular", "BarlowSemiCondensed-Medium", "BarlowSemiCondensed-Bold")) {
                    Font.loadFont(Showcase.class.getResourceAsStream("/font/" + face + ".ttf"), 12);
                }
                write(banner(), 880, new File(out, "banner.png"));
                write(cards(), 620, new File(out, "cards.png"));
                write(invitation(), 560, new File(out, "invitation.png"));
                write(both(), 680, new File(out, "both.png"));
                button("Download it", "gt-button-confirm", new File(out, "download.png"));
                button("How to play", "gt-button", new File(out, "playing.png"));
                Fixtures.populate();
                Node delivered = delivered();
                // The ship fills itself in a moment after it is made, and only on a stage.
                Stage stage = new Stage(StageStyle.UNDECORATED);
                stage.setScene(new Scene(new Group(delivered), WIDE, 900));
                stage.setOpacity(0);
                stage.setX(-20_000);
                stage.show();
                PauseTransition settle = new PauseTransition(Duration.millis(2200));
                settle.setOnFinished(_ -> {
                    try {
                        shoot(delivered.getParent(), 900, new File(out, "delivered.png"));
                    } catch (Exception e) {
                        e.printStackTrace(System.out);
                    }
                    done.countDown();
                });
                settle.play();
            } catch (Throwable t) {
                t.printStackTrace(System.out);
                done.countDown();
            }
        });
        done.await();
        Platform.exit();
    }

    // The pictures -------------------------------------------------------------------------------

    private static Node banner() {
        ImageView sky = art("/image/space/title.jpg", WIDE);
        sky.setY(-58);
        ImageView title = art("/image/misc/title.png", 860);
        title.setX((WIDE - 860) / 2.0);
        title.setY(66);
        title.setEffect(new DropShadow(46, Color.color(0, 0, 0.08, 0.85)));
        Text first = said("Build a ship out of scrap.", 48, Color.WHITE), then = said("See how much of it arrives.", 48, Color.WHITE);
        centre(first, WIDE / 2.0, 616);
        centre(then, WIDE / 2.0, 676);
        return rounded(880, sky, title, first, then);
    }

    /** Seven of the forty, held the way a hand holds them. */
    private static Node cards() {
        int[] hand = {35, 24, 36, 22, 33, 29, 38};
        Group fan = new Group();
        for (int i = 0; i < hand.length; i++) {
            double side = i - (hand.length - 1) / 2.0;
            ImageView card = art("/image/card/en/" + hand[i] + ".jpg", 290);
            double high = 290 * 1104.0 / 720;
            Rectangle edge = new Rectangle(290, high);
            edge.setArcWidth(34);
            edge.setArcHeight(34);
            card.setClip(edge);
            Group held = new Group(card);
            held.setEffect(new DropShadow(26, 0, 8, Color.color(0, 0, 0.05, 0.6)));
            held.setLayoutX(WIDE / 2.0 - 145 + side * 234);
            held.setLayoutY(34 + side * side * 11);
            held.setRotate(side * 4.6);
            fan.getChildren().add(held);
        }
        return fan;
    }

    /** What two people in two homes have to do, which is send each other one message. */
    private static Node invitation() {
        ImageView sky = art("/image/space/dock.jpg", WIDE);
        sky.setY(-330);
        sky.setEffect(new ColorAdjust(0, -0.1, -0.28, 0));

        Node pipe = pipe(300, WIDE - 300, 372);
        Node host = player("red", "You", 230, 262), friend = player("blue", "A friend, at home", WIDE - 230, 262);
        Node one = message(420, 44, 620, GOLD, INK, true, "Got room for one more. Paste this:", "GTi7hQ2xNfV0c3RhcnNoaXA…");
        Node two = message(WIDE - 420 - 620, 186, 620, Color.web("#3E7BE0"), Color.WHITE, false, "On my way. Paste this one:", "GTrK9mB4dZ3Vuc2NyZXdlZA…");
        Text joined = title("And you are flying together", 44);
        centre(joined, WIDE / 2.0, 470);
        return rounded(560, sky, pipe, one, two, host, friend, joined);
    }

    /** One ship, half of it drawn and half of it typed. */
    private static Node both() {
        // From just under the title to just over the buttons, neither of which would be whole.
        int high = 680, down = 84;
        ImageView window = photograph("cardsGame.png", 1600, 900);
        window.setY(-down);
        // The two are laid on each other by the ship: a tile is 114.5 by 115.6 in the window, and 126 by 108 in the photograph.
        ImageView typed = photograph("terminal.png", 2184 * 114.5 / 126, 1464 * 115.6 / 108);
        typed.setX(396 - 84 * 114.5 / 126);
        typed.setY(133 - down - 628 * 115.6 / 108);

        double top = 930, bottom = 700;
        Group left = new Group(window), right = new Group(new Rectangle(WIDE, high, Color.web("#0F1222")), typed);
        right.setClip(new Polygon(top, 0, WIDE, 0, WIDE, high, bottom, high));
        Line cut = new Line(top, -10, bottom, high + 10);
        cut.setStroke(GOLD);
        cut.setStrokeWidth(8);
        cut.setEffect(new DropShadow(24, Color.color(0, 0, 0, 0.9)));
        return rounded(high, left, right, cut);
    }

    /** The ship of the other pictures after its flight, what fell off it, and what that comes to. */
    private static Node delivered() {
        ImageView sky = art("/image/space/flight.jpg", WIDE);
        sky.setY(-60);
        SpaceShipView ship = MiniModel.getInstance().getClientPlayer().getShip();
        // By the numbers on the hull. Where each lost part has drifted to, how far it has turned, and how big it still looks.
        double[][] lost = {{8, 4, 64, 120, -28, 0.95}, {6, 5, 268, 58, 24, 0.8}, {5, 8, 1010, 40, 38, 0.8}, {9, 10, 1066, 716, -20, 0.9}, {9, 4, 14, 772, 16, 0.75}};
        Group adrift = new Group();
        for (double[] part : lost) {
            ComponentView tile = ship.removeComponent((int) part[0] - 1, (int) part[1] - 1);
            ImageView piece = art("/image/components/" + tile.getID() + "-" + tile.getClockWise() % 4 + ".png", 144 * part[5]);
            piece.setX(part[2]);
            piece.setY(part[3]);
            piece.setRotate(part[4]);
            piece.setEffect(new ColorAdjust(0, -0.25, -0.22, 0));
            adrift.getChildren().add(piece);
        }
        int crates = 0;
        for (StorageView hold : ship.getMapStorages().values()) {
            for (GoodView good : hold.getGoods()) {
                crates += good == null ? 0 : good.getValue();
            }
        }
        Node hull = Nodes.of(ship).getValue0();
        StackPane holder = new StackPane(hull);
        holder.setPrefSize(876, 640);
        holder.getTransforms().add(Transform.scale(1.24, 1.24));
        holder.setLayoutX(40);
        holder.setLayoutY(54);
        return rounded(900, sky, holder, adrift, slip(7, 8, 4, crates, lost.length));
    }

    /** The delivery note, with the sums the game does at the end of a second-level flight. */
    private static Node slip(int earned, int first, int looks, int crates, int lost) {
        VBox lines = new VBox(9);
        lines.setAlignment(Pos.TOP_CENTER);
        lines.setStyle("-fx-background-color: #EFE5CB; -fx-background-radius: 10; -fx-padding: 30 36 30 36;");
        lines.setPrefWidth(540);
        Text heading = plain("Delivery note", "Lamiera", 60);
        lines.getChildren().addAll(heading, rule(), line("coin", "Earned on the way", earned), line("flag", "First to arrive", first),
                line("star", "Best looking ship", looks), line("yellowCargo", "Crates on board", crates), line("wreck", "Parts lost", -lost), rule());
        Text word = plain("To be paid", "Lamiera", 48), sum = plain(String.valueOf(earned + first + looks + crates - lost), "Lamiera", 72);
        Region between = new Region();
        HBox.setHgrow(between, Priority.ALWAYS);
        ImageView coin = art("/image/misc/coin.png", 66);
        HBox total = new HBox(12, word, between, coin, sum);
        total.setAlignment(Pos.CENTER);

        Text words = new Text("DELIVERED, MOSTLY");
        words.setFont(Font.font("Lamiera", 46));
        words.setFill(Color.web("#C4342B"));
        StackPane stamp = new StackPane(words);
        stamp.setStyle("-fx-border-color: #C4342B; -fx-border-width: 6; -fx-border-radius: 12; -fx-padding: 8 20 8 20;");
        stamp.setRotate(-5);
        stamp.setOpacity(0.86);
        lines.getChildren().addAll(total, new Group(stamp));

        Group note = new Group(lines);
        note.setLayoutX(1202);
        note.setLayoutY(26);
        note.setScaleX(0.93);
        note.setScaleY(0.93);
        note.setRotate(2.2);
        note.setEffect(new DropShadow(40, 0, 12, Color.color(0, 0, 0.05, 0.75)));
        return note;
    }

    private static Node line(String icon, String says, int coins) {
        Region between = new Region();
        HBox.setHgrow(between, Priority.ALWAYS);
        Text amount = plain((coins < 0 ? "\u2212" : "+") + Math.abs(coins), "Lamiera", 50);
        if (coins < 0) {
            amount.setFill(Color.web("#C4342B"));
        }
        HBox line = new HBox(18, art("/image/misc/" + icon + ".png", 58), plain(says, "Barlow Semi Condensed", 38), between, amount);
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }

    private static Text plain(String words, String face, double size) {
        Text text = new Text(words);
        text.setFont(face.equals("Lamiera") ? Font.font(face, size) : Font.font(face, FontWeight.BOLD, size));
        text.setFill(Color.web("#1C1840"));
        return text;
    }

    private static Node rule() {
        Region rule = new Region();
        rule.setMinHeight(4);
        rule.setStyle("-fx-background-color: #1C1840;");
        return rule;
    }

    /** One of the game's own buttons, twice as large as it is shown. */
    private static void button(String says, String style, File file) throws Exception {
        Button button = new Button(says);
        button.getStyleClass().add(style);
        button.setPrefSize(230, 60);
        Group root = new Group(button);
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Showcase.class.getResource("/css/theme.css").toExternalForm());
        root.applyCss();
        root.layout();
        SnapshotParameters frame = new SnapshotParameters();
        frame.setFill(Color.TRANSPARENT);
        frame.setTransform(Transform.scale(2, 2));
        save(root.snapshot(frame, null), file);
    }

    // The parts of them --------------------------------------------------------------------------

    private static Node player(String colour, String name, double x, double y) {
        ImageView face = art("/image/players/" + colour + ".png", 290);
        face.setX(x - 145);
        face.setY(y - 165);
        face.setEffect(new DropShadow(30, Color.color(0, 0, 0.05, 0.9)));
        Text label = title(name, 44);
        centre(label, x, y + 165);
        return new Group(face, label);
    }

    /** A message in some chat, with the corner it was sent from left square. */
    private static Node message(double x, double y, double wide, Color back, Color front, boolean mine, String says, String code) {
        VBox lines = new VBox(4, said(says, 34, front), code(code, front));
        lines.setAlignment(Pos.CENTER_LEFT);
        lines.setStyle("-fx-padding: 18 30 20 30; -fx-background-color: " + hex(back) + "; -fx-background-radius: "
                + (mine ? "30 30 30 6" : "30 30 6 30") + ";");
        lines.setPrefWidth(wide);
        lines.setMinHeight(Region.USE_PREF_SIZE);
        lines.setLayoutX(x);
        lines.setLayoutY(y);
        lines.setEffect(new DropShadow(26, 0, 6, Color.color(0, 0, 0.05, 0.75)));
        return lines;
    }

    private static Text code(String code, Color colour) {
        Text text = new Text(code);
        text.setFont(Font.font("Menlo", 27));
        text.setFill(colour.deriveColor(0, 1, 1, 0.75));
        return text;
    }

    /** A length of the same pipe the ships are held together with. */
    private static Node pipe(double from, double to, double y) {
        Group pipe = new Group();
        pipe.getChildren().add(bar(from, to, y, 44, Color.web("#141233")));
        LinearGradient metal = new LinearGradient(0, y - 17, 0, y + 17, false, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#E9EDF7")),
                new Stop(0.35, Color.web("#C3CADC")), new Stop(1, Color.web("#5C6486")));
        Line body = bar(from, to, y, 34, null);
        body.setStroke(metal);
        pipe.getChildren().add(body);
        for (double x = from + 90; x < to; x += 160) {
            Rectangle collar = new Rectangle(x - 15, y - 28, 30, 56);
            collar.setArcWidth(10);
            collar.setArcHeight(10);
            collar.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#FFE0A0")), new Stop(1, Color.web("#B9782E"))));
            collar.setStroke(Color.web("#141233"));
            collar.setStrokeWidth(5);
            pipe.getChildren().add(collar);
        }
        return pipe;
    }

    private static Line bar(double from, double to, double y, double thick, Color colour) {
        Line bar = new Line(from, y, to, y);
        bar.setStrokeWidth(thick);
        bar.setStrokeLineCap(StrokeLineCap.BUTT);
        bar.setStroke(colour);
        return bar;
    }

    private static Text title(String words, double size) {
        Text text = new Text(words.toUpperCase());
        text.setFont(Font.font("Lamiera", size));
        text.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#FFE27A")), new Stop(1, Color.web("#FF9D1E"))));
        text.setEffect(new DropShadow(10, 0, 3, Color.color(0, 0, 0.05, 0.95)));
        return text;
    }

    private static Text said(String words, double size, Color colour) {
        Text text = new Text(words);
        text.setFont(Font.font("Barlow Semi Condensed", FontWeight.BOLD, size));
        text.setFill(colour);
        if (colour == Color.WHITE) {
            text.setEffect(new DropShadow(12, 0, 2, Color.color(0, 0, 0.05, 0.9)));
        }
        return text;
    }

    private static void centre(Text text, double x, double y) {
        text.setTextOrigin(VPos.CENTER);
        text.setX(x - text.getLayoutBounds().getWidth() / 2);
        text.setY(y);
    }

    private static ImageView art(String path, double wide) {
        ImageView view = new ImageView(new Image(Showcase.class.getResource(path).toExternalForm()));
        view.setFitWidth(wide);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return view;
    }

    private static ImageView photograph(String name, double wide, double high) {
        ImageView view = new ImageView(new Image(photographs.resolve(name).toUri().toString()));
        view.setFitWidth(wide);
        view.setFitHeight(high);
        view.setSmooth(true);
        return view;
    }

    private static Node rounded(double high, Node... parts) {
        Pane pane = new Pane(parts);
        Rectangle edge = new Rectangle(WIDE, high);
        edge.setArcWidth(56);
        edge.setArcHeight(56);
        pane.setClip(edge);
        return pane;
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }

    private static void write(Node picture, int high, File file) throws Exception {
        Group root = new Group(picture);
        new Scene(root, WIDE, high);
        root.applyCss();
        root.layout();
        shoot(root, high, file);
    }

    private static void shoot(Node root, int high, File file) throws Exception {
        SnapshotParameters frame = new SnapshotParameters();
        frame.setFill(Color.TRANSPARENT);
        frame.setViewport(new Rectangle2D(0, 0, WIDE, high));
        save(root.snapshot(frame, null), file);
    }

    private static void save(WritableImage shot, File file) throws Exception {
        int wide = (int) shot.getWidth(), high = (int) shot.getHeight();
        BufferedImage image = new BufferedImage(wide, high, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = shot.getPixelReader();
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                image.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        ImageIO.write(image, "png", file);
        System.out.println("  drawn   " + file.getName());
    }
}
