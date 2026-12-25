import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;

/**
 * Puts a frame, a title and the numbers over the drawings that {@code draw.swift} makes.
 * <p>
 * Run by {@code deck.py}, which reads what each card is worth from Cards.json and passes it here
 * one card per line, fields separated by tabs:
 * <pre>  drawing.png  card.jpg  KIND  TITLE  key=value  key=value ...</pre>
 * Everything on a card but its title is a picture, so the two languages differ in that alone.
 */
public class Card {
    private static final int W = 720, H = 1104;
    /** How tall an icon stands in a row: what is drawn of it, not the image around it. */
    private static final int ROW = 64;
    private static final float QUALITY = 0.86f;

    private static final int COIN = 4, CANNON = 5, CREW = 6, DAYS = 7, LIGHT = 8, HEAVY = 9, ENGINE = 10, GOODS = 12, PIPE = 13;
    private static final Color INK = new Color(0x0F0A1C), GIVEN = new Color(0xFFE27A), PLAIN = Color.WHITE,
            BAD = new Color(0xFF9A7A), GOOD = new Color(0x9CF08A);

    private static final BufferedImage[] ICONS = new BufferedImage[14];
    private static final Rectangle[] DRAWN = new Rectangle[ICONS.length];
    private static Font anton;

    private final Map<String, String> values = new HashMap<>();
    private final Color hue, light, dark;
    private Graphics2D g;

    private Card(int hue, int light, int dark) {
        this.hue = new Color(hue);
        this.light = new Color(light);
        this.dark = new Color(dark);
    }

    /** {@code java Card.java cards.tsv iconDirectory Anton-Regular.ttf} */
    public static void main(String[] args) throws Exception {
        anton = Font.createFont(Font.TRUETYPE_FONT, new File(args[2]));
        for (int i = 0; i < ICONS.length; i++) {
            File icon = new File(args[1], i + ".png");
            ICONS[i] = icon.exists() ? ImageIO.read(icon) : null;
        }
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] f = line.split("\t", -1);
            Card card = of(f[2]);
            for (int i = 4; i < f.length; i++) {
                String[] pair = f[i].split("=", 2);
                card.values.put(pair[0], pair[1]);
            }
            write(card.paint(ImageIO.read(new File(f[0])), f[2], f[3]), new File(f[1]));
        }
    }

    private static Card of(String kind) {
        return switch (kind) {
            case "Pirates", "Slavers", "Smugglers" -> new Card(0x7B3FC4, 0xC79BFF, 0x3A1A6B);
            case "AbandonedShip" -> new Card(0x7488A4, 0xD4E2F2, 0x2A384C);
            case "AbandonedStation" -> new Card(0xA0764A, 0xF0D0A0, 0x4A3220);
            case "MeteorSwarm" -> new Card(0xE0701C, 0xFFC078, 0x7A2E0C);
            case "Planets" -> new Card(0x2F9A5E, 0x9CF0B4, 0x0E4A34);
            case "CombatZone" -> new Card(0xC8302A, 0xFF9C86, 0x5E1216);
            case "OpenSpace", "Back1" -> new Card(0x2A78D8, 0xA4DCFF, 0x12366E);
            case "Back2" -> new Card(0x8A3FD0, 0xE2B0FF, 0x3E1870);
            case "StarDust" -> new Card(0xD69A1E, 0xFFE58C, 0x6E4A0C);
            case "Epidemic" -> new Card(0x8FA024, 0xE6F07A, 0x434E10);
            default -> throw new IllegalArgumentException("No such card: " + kind);
        };
    }

    private BufferedImage paint(BufferedImage drawing, String kind, String title) {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(INK);
        g.fillRect(0, 0, W, H);
        g.drawImage(drawing, 0, 0, null);
        frame();
        if (!title.isEmpty()) { // a back has none
            title(title);
        }
        switch (kind) {
            case "Pirates" -> {
                badge(CANNON, "cannons");
                verdict(true, 846);
                spoils(item(172, 900, COIN, text("credits"), PLAIN) + 40, 900);
                verdict(false, 956);
                shots(172, 1010, 30);
            }
            case "Slavers" -> {
                badge(CANNON, "cannons");
                verdict(true, 846);
                spoils(item(172, 900, COIN, text("credits"), PLAIN) + 40, 900);
                verdict(false, 956);
                item(172, 1010, CREW, lost("crew"), BAD);
            }
            case "Smugglers" -> {
                badge(CANNON, "cannons");
                verdict(true, 846);
                spoils(goods(172, 900) + 26, 900);
                verdict(false, 956);
                item(172, 1010, GOODS, lost("loss"), BAD);
            }
            case "AbandonedShip" -> {
                row(956);
                int x = item(84, 1010, CREW, lost("crew"), BAD);
                arrow(x + 58, 1010, 3, 20);
                spoils(item(x + 112, 1010, COIN, text("credits"), PLAIN) + 48, 1010);
            }
            case "AbandonedStation" -> {
                badge(CREW, "crew");
                row(956);
                spoils(goods(84, 1010) + 40, 1010);
            }
            case "Planets" -> {
                planets();
                corner();
            }
            case "MeteorSwarm" -> {
                row(956);
                meteors();
            }
            case "CombatZone" -> war();
            case "OpenSpace" -> each(ENGINE, "+1", GOOD);
            case "StarDust" -> each(PIPE, "−1", BAD);
            case "Epidemic" -> {
                row(956);
                cabins(72, 1010);
                arrow(318, 1010, 3, 20);
                item(item(368, 1010, CREW, "−1", BAD) + 24, 1010, CREW, "−1", BAD);
            }
            default -> { }
        }
        g.dispose();
        return out;
    }

    private static void write(BufferedImage image, File to) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam how = writer.getDefaultWriteParam();
        how.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        how.setCompressionQuality(QUALITY);
        to.delete();
        try (var stream = ImageIO.createImageOutputStream(to)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), how);
        } finally {
            writer.dispose();
        }
    }

    // ---- what a card says

    private String text(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing " + key + " in " + values);
        }
        return value;
    }

    private String lost(String key) {
        return "−" + text(key);
    }

    /** The days a reward costs. */
    private void spoils(int x, double cy) {
        item(x, cy, DAYS, lost("days"), BAD);
    }

    /** The crates of a reward, by colour. Returns where the next thing goes. */
    private int goods(int x, double cy) {
        for (char c : text("goods").toCharArray()) {
            put(crate(c), x + 32, cy, ROW);
            x += 80;
        }
        return x;
    }

    private static int crate(char c) {
        return "RYGB".indexOf(c);
    }

    /** Side 0 is north, then clockwise: what comes from there travels the other way. */
    private static int side(char c) {
        return "NESW".indexOf(c);
    }

    private void shots(int x, double cy, int gap) {
        for (String shot : text("fires").split(" ")) {
            int bolt = shot.charAt(0) == 'H' ? HEAVY : LIGHT;
            double tall = bolt == HEAVY ? 72 : 52, wide = wide(bolt, tall);
            put(bolt, x + wide / 2, cy, tall);
            arrow(x + wide + 22, cy, side(shot.charAt(1)), 13);
            x += (int) wide + 35 + gap;
        }
    }

    private void meteors() {
        String[] hits = text("meteors").split(" ");
        for (int i = 0; i < hits.length; i++) {
            double x = W / 2.0 + (i - (hits.length - 1) / 2.0) * 119;
            meteor(x, 1010, hits[i].charAt(0) == 'L' ? 40 : 28, side(hits[i].charAt(1)));
            if (i > 0) {
                g.setColor(new Color(255, 255, 255, 60));
                g.fill(new Ellipse2D.Double(x - 63, 1006, 8, 8));
            }
        }
    }

    /** The crates of each planet, beside it. {@code at} is where the planets were drawn. */
    private void planets() {
        String[] rows = text("planets").split(","), at = text("at").split(";");
        for (int i = 0; i < rows.length; i++) {
            String[] p = at[i].split(",");
            double x = Double.parseDouble(p[0]), y = Double.parseDouble(p[1]), r = Double.parseDouble(p[2]);
            boolean right = x > 0;
            double edge = W / 2.0 + 360 * (right ? x - r : x + r) + (right ? -8 : 12);
            double room = right ? edge - 40 : W - 40 - edge;
            int n = rows[i].length();
            double pitch = Math.min(80, (room - 52) / n), wide = n * pitch + 52;
            double left = right ? edge - wide : edge, cy = H / 2.0 - 360 * y;
            plate(left, cy - 54, wide, 108, 24);
            for (int k = 0; k < n; k++) {
                put(crate(rows[i].charAt(k)), left + 26 + pitch * (k + 0.5), cy, Math.min(ROW, pitch * 0.86));
            }
        }
    }

    /** Three lines, each paid by whoever has the least of something. The two levels order them differently. */
    private void war() {
        String[] order = text("order").split(" ");
        for (int i = 0; i < 3; i++) {
            String[] line = order[i].split(">");
            int y = 736 + i * 110;
            least(y, switch (line[0]) {
                case "crew" -> CREW;
                case "engines" -> ENGINE;
                default -> CANNON;
            });
            switch (line[1]) {
                case "days" -> item(326, y + 54, DAYS, lost("days"), BAD);
                case "crew" -> item(326, y + 54, CREW, lost("lost"), BAD);
                case "goods" -> item(326, y + 54, GOODS, lost("lost"), BAD);
                default -> shots(326, y + 54, 21);
            }
        }
    }

    /** One of this is worth that many days. */
    private void each(int icon, String days, Color colour) {
        plate(120, 956, W - 240, 108, 22);
        int x = item((int) (W / 2.0 - 118 - wide(icon, ROW)), 1010, icon, "1", PLAIN);
        arrow(x + 58, 1010, 3, 20);
        item(x + 116, 1010, DAYS, days, colour);
    }

    // ---- how it says it

    private void row(double y) {
        plate(40, y, W - 80, 108, 22);
    }

    private void badge(int icon, String key) {
        plate(38, 174, 236, 124, 26);
        put(icon, 100, 236, Math.min(78, 78 / wide(icon, 1)));
        write(text(key), 178, 236, 74, GIVEN);
    }

    private void corner() {
        plate(W - 250, H - 144, 206, 104, 24);
        put(DAYS, W - 196, H - 92, 62);
        write(lost("days"), W - 154, H - 92, 56, BAD);
    }

    /** An icon and its number. Returns where the number ends. */
    private int item(int x, double cy, int icon, String number, Color colour) {
        double wide = wide(icon, ROW), at = x + wide + 18;
        put(icon, x + wide / 2, cy, ROW);
        return (int) (at + write(number, at, cy, 58, colour));
    }

    /** A row that says what happens to who wins, or to who loses. */
    private void verdict(boolean win, double y) {
        row(y);
        Shape tab = cut(60, y + 20, 78, 68, 15);
        g.setColor(win ? new Color(0x3CC85A) : new Color(0xE23A2C));
        g.fill(tab);
        ink(tab, 4.5);
        Path2D mark = new Path2D.Double();
        if (win) {
            mark.moveTo(81, y + 55);
            mark.lineTo(94, y + 69);
            mark.lineTo(117, y + 40);
        } else {
            mark.moveTo(84, y + 39);
            mark.lineTo(114, y + 69);
            mark.moveTo(114, y + 39);
            mark.lineTo(84, y + 69);
        }
        ink(mark, 16);
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        g.draw(mark);
    }

    /** A row for whoever has the least of something: three columns, the shortest in red. */
    private void least(double y, int icon) {
        row(y);
        double[] tall = {50, 36, 18};
        for (int k = 0; k < 3; k++) {
            Shape bar = new RoundRectangle2D.Double(64 + k * 25, y + 80 - tall[k], 19, tall[k], 5, 5);
            ink(bar, 6);
            g.setColor(k == 2 ? new Color(0xF0402E) : new Color(0x7C76A6));
            g.fill(bar);
        }
        arrow(123.5, y + 42, 0, 11);
        put(icon, 192, y + 54, Math.min(ROW + 4, 66 / wide(icon, 1)));
        arrow(272, y + 54, 3, 20);
    }

    /** Two cabins that touch, somebody in each. */
    private void cabins(double x, double cy) {
        Shape tube = new Rectangle2D.Double(x + 76, cy - 13, 60, 26);
        ink(tube, 7);
        g.setColor(new Color(0x9CC43A));
        g.fill(tube);
        g.setColor(new Color(0xC98630));
        for (int k = 0; k < 3; k++) {
            g.fill(new Rectangle2D.Double(x + 88 + k * 14, cy - 15, 6, 30));
        }
        for (int k = 0; k < 2; k++) {
            double cx = x + 42 + k * 126;
            Shape rim = disc(cx, cy, 42), glass = disc(cx, cy, 33);
            g.setColor(new Color(0xE8842A));
            g.fill(rim);
            g.setColor(new Color(0x7E9A3A));
            g.fill(glass);
            ink(glass, 4);
            ink(rim, 6);
            put(CREW, cx, cy, 48);
        }
    }

    private void meteor(double cx, double cy, double r, int from) {
        Shape rock = disc(cx, cy, r), was = g.getClip();
        g.setColor(new Color(0x8E140A));
        g.fill(rock);
        g.setColor(new Color(0xF0601A));
        g.fill(disc(cx, cy, r * 0.84));
        g.setColor(new Color(0xFFB02A));
        g.clip(rock);
        g.fill(new Ellipse2D.Double(cx - r * 0.95, cy - r * 1.05, 1.5 * r, 1.4 * r));
        g.setClip(was);
        ink(rock, 5);
        arrow(cx, cy, from, r * 0.55);
    }

    /** Points away from the side it comes from. */
    private void arrow(double cx, double cy, int from, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(0, r);
        p.lineTo(r, 0);
        p.lineTo(r * 0.42, 0);
        p.lineTo(r * 0.42, -r);
        p.lineTo(-r * 0.42, -r);
        p.lineTo(-r * 0.42, 0);
        p.lineTo(-r, 0);
        p.closePath();
        AffineTransform t = AffineTransform.getTranslateInstance(cx, cy);
        t.rotate(from * Math.PI / 2);
        Shape s = t.createTransformedShape(p);
        ink(s, 7);
        g.setColor(GIVEN);
        g.fill(s);
    }

    // ---- icons and lettering, both measured on what is drawn

    /** The part of an icon that is drawn, glow aside: what the eye measures. */
    private static Rectangle drawn(int i) {
        if (DRAWN[i] == null) {
            BufferedImage m = ICONS[i];
            for (int y = 0; y < m.getHeight(); y++) {
                for (int x = 0; x < m.getWidth(); x++) {
                    if ((m.getRGB(x, y) >>> 24) > 200) {
                        Rectangle dot = new Rectangle(x, y, 1, 1);
                        DRAWN[i] = DRAWN[i] == null ? dot : DRAWN[i].union(dot);
                    }
                }
            }
        }
        return DRAWN[i];
    }

    private static double wide(int icon, double tall) {
        return drawn(icon).width * tall / drawn(icon).height;
    }

    private void put(int icon, double cx, double cy, double tall) {
        Rectangle r = drawn(icon);
        double k = tall / r.height;
        int w = (int) Math.round(ICONS[icon].getWidth() * k), h = (int) Math.round(ICONS[icon].getHeight() * k);
        g.drawImage(ICONS[icon].getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING),
                (int) Math.round(cx - r.getCenterX() * k), (int) Math.round(cy - r.getCenterY() * k), null);
    }

    private double write(String text, double x, double cy, float size, Color colour) {
        Font f = anton.deriveFont(size);
        Rectangle2D digit = f.createGlyphVector(g.getFontRenderContext(), "0").getOutline().getBounds2D();
        Shape s = AffineTransform.getTranslateInstance(x, cy - digit.getCenterY())
                .createTransformedShape(f.createGlyphVector(g.getFontRenderContext(), text).getOutline());
        ink(s, size * 0.20);
        g.setColor(colour);
        g.fill(s);
        return f.getStringBounds(text, g.getFontRenderContext()).getWidth();
    }

    // ---- the frame

    private static Shape disc(double cx, double cy, double r) {
        return new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
    }

    /** A plate with its corners cut off. */
    private static Path2D cut(double x, double y, double w, double h, double c) {
        Path2D p = new Path2D.Double();
        p.moveTo(x + c, y);
        p.lineTo(x + w - c, y);
        p.lineTo(x + w, y + c);
        p.lineTo(x + w, y + h - c);
        p.lineTo(x + w - c, y + h);
        p.lineTo(x + c, y + h);
        p.lineTo(x, y + h - c);
        p.lineTo(x, y + c);
        p.closePath();
        return p;
    }

    private void ink(Shape s, double width) {
        g.setColor(INK);
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
    }

    private void rivet(double x, double y, double r) {
        g.setColor(INK);
        g.fill(disc(x, y, r + 2.4));
        g.setColor(hue);
        g.fill(disc(x, y, r));
        g.setColor(light);
        g.fill(new Ellipse2D.Double(x - r * 0.75, y - r * 0.8, r, r));
    }

    private void plate(double x, double y, double w, double h, double c) {
        Shape s = cut(x, y, w, h, c), was = g.getClip();
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(cut(x + 3, y + 8, w, h, c));
        g.setColor(new Color(0x1B1638));
        g.fill(s);
        g.clip(s);
        g.setColor(new Color(0x2A2352));
        g.fill(new Rectangle2D.Double(x, y, w, h * 0.42));
        g.setClip(was);
        g.setColor(hue);
        g.setStroke(new BasicStroke(3f));
        g.draw(cut(x + 7, y + 7, w - 14, h - 14, c - 3));
        ink(s, 6);
    }

    private void frame() {
        Polygon upper = new Polygon(new int[]{0, W, 0}, new int[]{0, 0, H}, 3);
        Shape window = cut(20, 20, W - 40, H - 40, 34);
        Area band = new Area(new RoundRectangle2D.Double(0, 0, W, H, 56, 56));
        band.subtract(new Area(window));
        g.setColor(hue);
        g.fill(band);
        Area shine = new Area(new RoundRectangle2D.Double(4, 4, W - 8, H - 8, 52, 52));
        shine.subtract(new Area(new RoundRectangle2D.Double(9, 9, W - 18, H - 18, 46, 46)));
        shine.intersect(new Area(upper));
        g.setColor(light);
        g.fill(shine);
        Area shade = new Area(band);
        shade.subtract(new Area(upper));
        g.setColor(new Color(dark.getRed(), dark.getGreen(), dark.getBlue(), 120));
        g.fill(shade);
        hatch(band);
        ink(window, 5.5);
        ink(new RoundRectangle2D.Double(2, 2, W - 4, H - 4, 54, 54), 5);
        for (int x : new int[]{26, W - 26}) {
            for (int y : new int[]{26, H - 26}) {
                rivet(x, y, 6.5);
            }
        }
    }

    private void hatch(Shape s) {
        Shape was = g.getClip();
        Random r = new Random(3);
        g.clip(s);
        g.setColor(new Color(INK.getRed(), INK.getGreen(), INK.getBlue(), 30));
        g.setStroke(new BasicStroke(2.2f));
        for (int i = -H; i < W; i += 9) {
            if (r.nextFloat() < 0.8) {
                double from = r.nextDouble() * 300;
                g.draw(new Line2D.Double(i + from, from, i + from + 200 + r.nextInt(900), from + 200 + r.nextInt(900)));
            }
        }
        g.setClip(was);
    }

    private void title(String text) {
        double w = W - 96, x = 48, y = 30, h = 100;
        Shape s = cut(x, y, w, h, 26), was = g.getClip();
        g.setColor(new Color(0, 0, 0, 110));
        g.fill(cut(x + 2, y + 9, w, h, 26));
        g.setColor(new Color(0xE9E2D0));
        g.fill(s);
        g.clip(s);
        g.setColor(new Color(0xC9BFA8));
        g.fill(new Rectangle2D.Double(x, y + h * 0.60, w, h));
        g.setColor(new Color(0xFFFBEF));
        g.fill(new Rectangle2D.Double(x, y, w, 9));
        g.setColor(hue);
        g.fill(new Rectangle2D.Double(x, y, 26, h));
        g.fill(new Rectangle2D.Double(x + w - 26, y, 26, h));
        g.setClip(was);
        g.setColor(new Color(0x9A8E74));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x + 70, y + 84, x + 110, y + 79));
        g.draw(new Line2D.Double(x + w - 150, y + 16, x + w - 90, y + 11));
        g.draw(new Line2D.Double(x + w - 110, y + 88, x + w - 80, y + 83));
        ink(new Line2D.Double(x + 26, y, x + 26, y + h), 4);
        ink(new Line2D.Double(x + w - 26, y, x + w - 26, y + h), 4);
        ink(s, 6.5);
        for (double rx : new double[]{x + 46, x + w - 46}) {
            for (double ry : new double[]{y + 20, y + h - 20}) {
                rivet(rx, ry, 5);
            }
        }
        Font f = anton.deriveFont(58f);
        FontMetrics m = g.getFontMetrics(f);
        while (m.stringWidth(text) > w - 130) {
            f = f.deriveFont(f.getSize2D() - 1);
            m = g.getFontMetrics(f);
        }
        Shape o = f.createGlyphVector(g.getFontRenderContext(), text).getOutline();
        Rectangle2D b = o.getBounds2D();
        g.setColor(new Color(0x1B1330));
        g.fill(AffineTransform.getTranslateInstance(W / 2.0 - b.getCenterX(), y + h / 2 - b.getCenterY()).createTransformedShape(o));
    }
}
