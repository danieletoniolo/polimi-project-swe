import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;
import java.util.Arrays;

/**
 * Machines the interface: panels, keys and slots, as metal and glass instead of a colour with a
 * line around it. Each is a small picture the stylesheet stretches from the middle, so the corners,
 * the rivets and the bevel stay the size they were drawn at. Drawn at twice the size they show.
 *
 *   java tools/art/Kit.java src/main/resources/image/ui
 */
public class Kit {
    /** Room around each piece for the shadow or the glow it throws. */
    private static final int AIR = 24;

    static Color mix(int rgb, int with, double t) {
        int r = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            r |= (int) ((rgb >> shift & 255) * (1 - t) + (with >> shift & 255) * t) << shift;
        }
        return new Color(r);
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        save(out, "panel", panel(0x8D9AC6, 0x2B3158, null, 0xD9131838, 0xEB080A1E));
        save(out, "dialog", panel(0xFFD35A, 0x7A4708, new Color(0xFFB21E), 0xF7181D42, 0xFA090B20));
        save(out, "tray", tray());
        save(out, "slot", slot(0x7F8CC4, false));
        save(out, "slot-hot", slot(0xFFC83A, true));
        save(out, "row", row(0x5C689C, 0xC8141A3E, 0xD00B0E26, null));
        save(out, "row-hover", row(0xFFCB45, 0xE0283470, 0xE0131A42, new Color(0xFFB21E)));
        key(out, "primary", 0xFFE36A, 0xFBB012, 0xC9690A, 0xFFF6C8, 0x5B2A03, new Color(0xFFB21E));
        key(out, "confirm", 0x8DF27C, 0x23B236, 0x0A6A2A, 0xDFFFD2, 0x03300F, new Color(0x3CF05A));
        key(out, "danger", 0xFF8F78, 0xD8331F, 0x84120F, 0xFFD9CE, 0x3A0505, new Color(0xFF5038));
        key(out, "steel", 0x6675B4, 0x333E78, 0x1A2150, 0xB9C6FF, 0x070A20, new Color(0x7E9BFF));
        save(out, "key-off", keyFace(0x3C4262, 0x2A2F4A, 0x20243A, 0x565D80, 0x0A0C1A, null, false, 0.9));
        System.out.println("kit in " + out);
    }

    private static void key(File out, String name, int top, int mid, int low, int edge, int ink, Color glow) throws Exception {
        save(out, "key-" + name, keyFace(top, mid, low, edge, ink, null, false, 1));
        save(out, "key-" + name + "-hover", keyFace(lighter(top), lighter(mid), lighter(low), 0xFFFFFF, ink, glow, false, 1));
        save(out, "key-" + name + "-down", keyFace(darker(mid), darker(mid), mid, darker(top), ink, glow, true, 1));
    }

    private static int lighter(int c) {
        return mix(c, 0xFFFFFF, 0.20).getRGB() & 0xFFFFFF;
    }

    private static int darker(int c) {
        return mix(c, 0x0A0418, 0.28).getRGB() & 0xFFFFFF;
    }

    /** A rectangle with its corners cut, the outline everything here shares. */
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

    private static BufferedImage canvas(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    private static BufferedImage premultiplied(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    private static Graphics2D pen(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    private static BufferedImage blurred(Shape shape, Color colour, int w, int h, int r) {
        // Premultiplied, or the blur mixes in the black of the empty pixels and the glow goes grey.
        BufferedImage image = premultiplied(w, h);
        Graphics2D g = pen(image);
        g.setColor(colour);
        g.fill(shape);
        g.dispose();
        float[] k = new float[2 * r + 1];
        double sum = 0;
        for (int i = -r; i <= r; i++) sum += k[i + r] = (float) Math.exp(-i * i / (r * r * 0.36));
        for (int i = 0; i < k.length; i++) k[i] /= (float) sum;
        image = new ConvolveOp(new Kernel(k.length, 1, k), ConvolveOp.EDGE_ZERO_FILL, null).filter(image, premultiplied(w, h));
        return new ConvolveOp(new Kernel(1, k.length, k), ConvolveOp.EDGE_ZERO_FILL, null).filter(image, premultiplied(w, h));
    }

    /** Brushed glass in a bevelled metal rim, a rivet in each corner. */
    private static BufferedImage panel(int bright, int dim, Color lamp, int glassTop, int glassLow) {
        int n = 256, cut = 26, rim = 9;
        BufferedImage image = canvas(n, n);
        Graphics2D g = pen(image);
        double a = AIR, s = n - 2 * AIR;
        Path2D outer = cut(a, a, s, s, cut), inner = cut(a + rim, a + rim, s - 2 * rim, s - 2 * rim, cut - rim * 0.55);
        g.drawImage(blurred(AffineTransform.getTranslateInstance(0, 6).createTransformedShape(outer), new Color(0, 0, 0, 190), n, n, 20), 0, 0, null);
        if (lamp != null) g.drawImage(blurred(outer, new Color(lamp.getRed(), lamp.getGreen(), lamp.getBlue(), 120), n, n, 22), 0, 0, null);
        hollow(g, outer);

        Area metal = new Area(outer);
        metal.subtract(new Area(inner));
        g.setPaint(new LinearGradientPaint(0, (float) a, 0, (float) (a + s), new float[]{0, 0.10f, 0.5f, 0.92f, 1}, new Color[]{
                mix(bright, 0xFFFFFF, 0.45), new Color(bright), mix(bright, dim, 0.55), new Color(dim), mix(dim, 0, 0.35)}));
        g.fill(metal);
        g.setStroke(new BasicStroke(1.4f));
        g.setColor(new Color(4, 5, 16, 230));
        g.draw(outer);

        g.setPaint(new GradientPaint(0, (float) a, new Color(glassTop, true), 0, (float) (a + s), new Color(glassLow, true)));
        g.fill(inner);
        Shape clip = g.getClip();
        g.clip(inner);
        g.setPaint(new GradientPaint(0, (float) a + rim, new Color(255, 255, 255, 34), 0, (float) a + rim + 34, new Color(255, 255, 255, 0)));
        g.fill(inner);
        g.setColor(new Color(0, 0, 0, 200));
        g.setStroke(new BasicStroke(5));
        g.draw(inner);
        g.setClip(clip);
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(new Color(255, 255, 255, 46));
        g.draw(cut(a + rim + 3, a + rim + 3, s - 2 * rim - 6, s - 2 * rim - 6, cut - rim * 0.55 - 1));
        for (int c = 0; c < 4; c++) {
            double x = c % 2 == 0 ? a + 25 : a + s - 25, y = c < 2 ? a + 25 : a + s - 25;
            rivet(g, x, y, bright, dim);
        }
        g.dispose();
        return image;
    }

    private static void rivet(Graphics2D g, double x, double y, int bright, int dim) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fill(new Ellipse2D.Double(x - 5.5, y - 4.5, 11, 11));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x - 1.5, y - 2), 7, new float[]{0, 1}, new Color[]{mix(bright, 0xFFFFFF, 0.6), new Color(dim)}));
        g.fill(new Ellipse2D.Double(x - 4.5, y - 4.5, 9, 9));
    }

    /** Clears what a shadow left inside a shape, so see-through glass is not darkened by it. */
    private static void hollow(Graphics2D g, Shape shape) {
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.Clear);
        g.fill(shape);
        g.setComposite(was);
    }

    /** Sunk into whatever it lies on, for things that hold other things. */
    private static BufferedImage tray() {
        int n = 160;
        BufferedImage image = canvas(n, n);
        Graphics2D g = pen(image);
        Path2D body = cut(4, 4, n - 8, n - 8, 16);
        g.setPaint(new GradientPaint(0, 4, new Color(3, 4, 14, 215), 0, n, new Color(13, 17, 44, 190)));
        g.fill(body);
        Shape clip = g.getClip();
        g.clip(body);
        for (int i = 0; i < 9; i++) {
            g.setColor(new Color(0, 0, 0, 90 - i * 10));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(cut(4, 4 + i * 2, n - 8, n, 16));
        }
        g.setClip(clip);
        g.setStroke(new BasicStroke(2));
        g.setPaint(new GradientPaint(0, 4, new Color(0, 0, 0, 220), 0, n, new Color(140, 156, 210, 130)));
        g.draw(body);
        g.dispose();
        return image;
    }

    /** Four brackets around an empty place. */
    private static BufferedImage slot(int c, boolean hot) {
        int n = 160, k = 34;
        BufferedImage image = canvas(n, n);
        Graphics2D g = pen(image);
        Path2D body = cut(6, 6, n - 12, n - 12, 14);
        if (hot) g.drawImage(blurred(body, new Color(255, 178, 30, 90), n, n, 6), 0, 0, null);
        hollow(g, body);
        g.setPaint(new GradientPaint(0, 0, new Color(hot ? 0x5A4A2A12 : 0x66060818, true), 0, n, new Color(hot ? 0x77603A10 : 0x66182052, true)));
        g.fill(body);
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(new Color(c >> 16 & 255, c >> 8 & 255, c & 255, 110));
        g.draw(body);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(new Color(c));
        for (int i = 0; i < 4; i++) {
            AffineTransform was = g.getTransform();
            g.rotate(Math.PI / 2 * i, n / 2.0, n / 2.0);
            Path2D bracket = new Path2D.Double();
            bracket.moveTo(6, 6 + k);
            bracket.lineTo(6, 20);
            bracket.lineTo(20, 6);
            bracket.lineTo(6 + k, 6);
            g.draw(bracket);
            g.setTransform(was);
        }
        g.dispose();
        return image;
    }

    /** One line of a list: a lit edge on the left, so a column of them has a spine. */
    private static BufferedImage row(int edge, int top, int low, Color glow) {
        int w = 200, h = 120;
        BufferedImage image = canvas(w, h);
        Graphics2D g = pen(image);
        Path2D body = cut(12, 12, w - 24, h - 24, 14);
        g.drawImage(blurred(body, glow == null ? new Color(0, 0, 0, 150) : new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 150), w, h, 10), 0, 0, null);
        hollow(g, body);
        g.setPaint(new GradientPaint(0, 12, new Color(top, true), 0, h, new Color(low, true)));
        g.fill(body);
        g.setPaint(new GradientPaint(0, 12, mix(edge, 0xFFFFFF, 0.35), 0, h, mix(edge, 0x05060F, 0.45)));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(body);
        Shape clip = g.getClip();
        g.clip(body);
        g.setColor(glow == null ? new Color(edge) : glow);
        g.fill(new Rectangle2D.Double(12, 12, 8, h));
        g.setPaint(new GradientPaint(0, 14, new Color(255, 255, 255, 40), 0, 40, new Color(255, 255, 255, 0)));
        g.fill(new Rectangle2D.Double(20, 14, w, 26));
        g.setClip(clip);
        g.dispose();
        return image;
    }

    /** A key: dark socket, coloured cap, light along the top edge, shade along the bottom. */
    private static BufferedImage keyFace(int top, int mid, int low, int edge, int ink, Color glow, boolean down, double shadow) {
        int w = 200, h = 152, cut = 20;
        BufferedImage image = canvas(w, h);
        Graphics2D g = pen(image);
        double a = AIR, cw = w - 2 * a, ch = h - 2 * a;
        Path2D socket = cut(a, a, cw, ch, cut);
        g.drawImage(blurred(AffineTransform.getTranslateInstance(0, down ? 2 : 7).createTransformedShape(socket), new Color(0, 0, 0, (int) (200 * shadow)), w, h, down ? 8 : 14), 0, 0, null);
        if (glow != null) g.drawImage(blurred(socket, new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), down ? 120 : 190), w, h, 20), 0, 0, null);
        g.setPaint(new GradientPaint(0, (float) a, new Color(0x05060F), 0, (float) (a + ch), new Color(ink)));
        g.fill(socket);

        double drop = down ? 5 : 0;
        Path2D side = cut(a + 4, a + 4 + drop, cw - 8, ch - 8 - drop, cut - 2);
        g.setColor(mix(low, 0x05020A, 0.45));
        g.fill(side);
        Path2D cap = cut(a + 4, a + 4 + drop, cw - 8, ch - 15 - (down ? 0 : 1), cut - 2);
        g.setPaint(new LinearGradientPaint(0, (float) (a + 4), 0, (float) (a + ch - 11), new float[]{0, 0.46f, 0.54f, 1},
                new Color[]{new Color(top), new Color(mid), mix(mid, low, 0.35), new Color(low)}));
        g.fill(cap);
        Shape clip = g.getClip();
        g.clip(cap);
        g.setStroke(new BasicStroke(5));
        g.setPaint(new LinearGradientPaint(0, (float) (a + 4), 0, (float) (a + ch - 11), new float[]{0, 0.35f, 1},
                new Color[]{new Color(edge), mix(edge, mid, 0.75), mix(low, 0x05020A, 0.15)}));
        g.draw(cap);
        g.setClip(clip);
        g.dispose();
        return image;
    }

    private static void save(File dir, String name, BufferedImage image) throws Exception {
        ImageIO.write(image, "png", new File(dir, name + ".png"));
    }
}
