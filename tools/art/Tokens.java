import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws the signs the route and the players' plates explain themselves with: what can hit a ship,
 * what stops it, what is worth something. What stands on the modules is drawn with them instead, by
 * tools/art/cards/tiles.py.
 *
 * Each has an ink outline, one light from the upper left, a hot highlight and a coloured shade, and
 * is cut out like a sticker, with a pale rim outside the ink, so that it reads on any sky.
 *
 *   java tools/art/Tokens.java src/main/resources/image/misc
 */
public class Tokens {
    private static final int SIZE = 192, OVER = 4;
    private static final Color INK = new Color(0x120C1C);
    private static final Color RIM = new Color(0xF2F6FF);

    private interface Drawing {
        void on(Graphics2D g);
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        save(out, "coin", Tokens::coin);
        save(out, "firepower", Tokens::firepower);
        save(out, "thrust", Tokens::thrust);
        save(out, "meteorSmall", g -> meteor(g, 0.70));
        save(out, "meteorLarge", g -> meteor(g, 1));
        save(out, "fireLight", g -> fire(g, false));
        save(out, "fireHeavy", g -> fire(g, true));
        save(out, "shield", Tokens::shield);
        save(out, "smooth", Tokens::smooth);
        save(out, "flag", Tokens::flag);
        save(out, "star", Tokens::star);
        save(out, "wreck", Tokens::wreck);
        save(out, "never", Tokens::never);
        System.out.println("tokens in " + out);
    }

    private static void save(File dir, String name, Drawing drawing) throws Exception {
        BufferedImage big = new BufferedImage(SIZE * OVER, SIZE * OVER, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(SIZE * OVER / 100.0, SIZE * OVER / 100.0);
        // The rim takes a little room outside the figure.
        g.translate(50, 50);
        g.scale(0.94, 0.94);
        g.translate(-50, -50);
        drawing.on(g);
        g.dispose();
        BufferedImage half = big;
        for (int s = SIZE * OVER / 2; s >= SIZE; s /= 2) {
            BufferedImage next = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D n = next.createGraphics();
            n.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            n.drawImage(half, 0, 0, s, s, null);
            n.dispose();
            half = next;
        }
        ImageIO.write(half, "png", new File(dir, name + ".png"));
    }

    static Color mix(int rgb, int with, double t) {
        int r = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            r |= (int) ((rgb >> shift & 255) * (1 - t) + (with >> shift & 255) * t) << shift;
        }
        return new Color(r);
    }

    private static void inked(Graphics2D g, Shape shape, Paint paint, float ink) {
        g.setPaint(paint);
        g.fill(shape);
        g.setColor(INK);
        g.setStroke(new BasicStroke(ink, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private static Path2D poly(double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.closePath();
        return path;
    }

    /** Galactic credits. */
    private static void coin(Graphics2D g) {
        Shape rim = new Ellipse2D.Double(8, 8, 84, 84);
        halo(g, rim);
        inked(g, rim, new GradientPaint(20, 8, new Color(0xFFF3A6), 76, 92, new Color(0xC26E08)), 3.4f);
        Shape face = new Ellipse2D.Double(19, 19, 62, 62);
        inked(g, face, new GradientPaint(24, 19, new Color(0xF2A30F), 70, 84, new Color(0xFFD94D)), 2.4f);
        g.setColor(new Color(0x7A3C04));
        g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(36, 35, 30, 30, 50, 260, Arc2D.OPEN));
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(50, 27, 50, 73));
        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(13.5, 13.5, 73, 73, 100, 55, Arc2D.OPEN));
    }

    /** The cannon the tiles carry, boiled down to its spike. */
    private static void firepower(Graphics2D g) {
        Shape spike = poly(50, 8, 66, 60, 34, 60), base = new RoundRectangle2D.Double(20, 56, 60, 37, 16, 16), tip = new Ellipse2D.Double(43, 4, 14, 14);
        halo(g, spike, base, tip);
        inked(g, spike, new GradientPaint(38, 10, new Color(0xFF9BF2), 64, 60, new Color(0xB01596)), 3.4f);
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(new Line2D.Double(41, 38, 57, 30));
        g.draw(new Line2D.Double(37, 53, 61, 43));
        inked(g, tip, new Color(0xFFD23A), 3f);
        inked(g, base, new GradientPaint(24, 56, new Color(0xE05BD8), 76, 93, new Color(0x6A1070)), 3.4f);
        inked(g, new RoundRectangle2D.Double(33, 65, 34, 15, 9, 9), new GradientPaint(33, 65, new Color(0xF4F7FF), 66, 80, new Color(0x7D88A8)), 2.6f);
    }

    /** A nozzle, lit. */
    private static void thrust(Graphics2D g) {
        Path2D flame = new Path2D.Double();
        flame.moveTo(32, 52);
        flame.curveTo(22, 72, 40, 76, 50, 97);
        flame.curveTo(60, 76, 78, 72, 68, 52);
        flame.closePath();
        Shape bell = poly(36, 26, 64, 26, 78, 58, 22, 58), neck = new RoundRectangle2D.Double(32, 7, 36, 22, 10, 10);
        halo(g, flame, bell, neck);
        inked(g, flame, new GradientPaint(50, 52, new Color(0xFFF6B0), 50, 97, new Color(0xFF4A12)), 3.2f);
        inked(g, bell, new LinearGradientPaint(22, 0, 78, 0, new float[]{0, 0.35f, 1}, new Color[]{new Color(0xC27A22), new Color(0xFFD98A), new Color(0x7A3E0A)}), 3.4f);
        inked(g, neck, new GradientPaint(32, 7, new Color(0xF4F7FF), 68, 29, new Color(0x7D88A8)), 3.4f);
    }

    /** A rock on its way down, burning. */
    private static void meteor(Graphics2D g, double size) {
        g.translate(50, 60);
        g.scale(size, size);
        g.translate(-50, -60);
        Path2D tail = new Path2D.Double();
        tail.moveTo(16, 60);
        tail.curveTo(14, 40, 26, 34, 25, 16);
        tail.curveTo(34, 20, 38, 26, 40, 32);
        tail.curveTo(46, 24, 47, 15, 55, 8);
        tail.curveTo(58, 18, 60, 24, 64, 30);
        tail.curveTo(68, 26, 72, 20, 80, 16);
        tail.curveTo(76, 36, 87, 42, 84, 62);
        tail.closePath();
        Path2D rock = poly(20, 60, 27, 41, 45, 33, 66, 37, 81, 52, 82, 72, 68, 90, 46, 94, 27, 83);
        halo(g, tail, rock);
        inked(g, tail, new GradientPaint(50, 4, new Color(0xFF4A12), 50, 58, new Color(0xFFE27A)), 3.2f);
        inked(g, rock, new RadialGradientPaint(new Point2D.Double(40, 50), 56, new float[]{0, 0.5f, 1},
                new Color[]{new Color(0xE0A27A), new Color(0x9A5136), new Color(0x4A1F1C)}), 3.6f);
        for (double[] hole : new double[][]{{38, 56, 13}, {60, 68, 16}, {44, 78, 9}, {65, 48, 8}}) {
            inked(g, new Ellipse2D.Double(hole[0] - hole[2] / 2, hole[1] - hole[2] / 2, hole[2], hole[2] * 0.85),
                    new GradientPaint(0, (float) hole[1] - 6, new Color(0x4A1F1C), 0, (float) hole[1] + 6, new Color(0xB96A48)), 2f);
        }
    }

    /** A shot from somebody else's cannon. */
    private static void fire(Graphics2D g, boolean heavy) {
        double w = heavy ? 1 : 0.62;
        Path2D bolt = new Path2D.Double();
        bolt.moveTo(50, 4);
        bolt.curveTo(50 + 10 * w, 26, 50 + 40 * w, 44, 50 + 34 * w, 68);
        bolt.curveTo(50 + 30 * w, 88, 50 + 14 * w, 96, 50, 96);
        bolt.curveTo(50 - 14 * w, 96, 50 - 30 * w, 88, 50 - 34 * w, 68);
        bolt.curveTo(50 - 40 * w, 44, 50 - 10 * w, 26, 50, 4);
        bolt.closePath();
        halo(g, bolt);
        inked(g, bolt, new GradientPaint(50, 6, new Color(0x8A2BE8), 50, 92, new Color(0xFF6A2A)), 3.4f);
        Shape clip = g.getClip();
        g.clip(bolt);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 72), (float) (34 * w + 6), new float[]{0, 0.45f, 1},
                new Color[]{Color.WHITE, new Color(0xFFE27A), new Color(0xFF, 0xB0, 0x40, 0)}));
        g.fill(new Ellipse2D.Double(50 - 40 * w, 38, 80 * w, 60));
        g.setClip(clip);
    }

    /** A shield that is up. */
    private static void shield(Graphics2D g) {
        Path2D plate = new Path2D.Double();
        plate.moveTo(50, 5);
        plate.curveTo(62, 14, 76, 18, 88, 18);
        plate.curveTo(90, 56, 76, 82, 50, 96);
        plate.curveTo(24, 82, 10, 56, 12, 18);
        plate.curveTo(24, 18, 38, 14, 50, 5);
        plate.closePath();
        halo(g, plate);
        inked(g, plate, new GradientPaint(20, 10, new Color(0xD8FFB0), 80, 90, new Color(0x0E8A28)), 3.6f);
        AffineTransform in = AffineTransform.getTranslateInstance(50, 49);
        in.scale(0.70, 0.70);
        in.translate(-50, -49);
        inked(g, in.createTransformedShape(plate), new GradientPaint(30, 20, new Color(0x4CE04A), 70, 80, new Color(0x0B6B1D)), 2.4f);
        inked(g, poly(56, 24, 36, 53, 48, 53, 43, 76, 65, 46, 52, 46), new GradientPaint(40, 24, Color.WHITE, 60, 76, new Color(0xE6FFB0)), 2.4f);
    }

    /** A side of a module with nothing sticking out of it: what hits it bounces off. */
    private static void smooth(Graphics2D g) {
        Shape block = new RoundRectangle2D.Double(10, 54, 80, 40, 10, 10);
        Path2D bounce = new Path2D.Double();
        bounce.moveTo(20, 8);
        bounce.lineTo(44, 40);
        bounce.lineTo(66, 18);
        Shape head = poly(58, 10, 84, 4, 77, 31);
        g.setStroke(new BasicStroke(21, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(RIM);
        g.draw(bounce);
        halo(g, block, head);
        g.setColor(INK);
        g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(bounce);
        g.setColor(new Color(0xFF9A2E));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(bounce);
        inked(g, head, new Color(0xFF9A2E), 3f);
        inked(g, block, new GradientPaint(10, 54, new Color(0xF4F7FF), 80, 94, new Color(0x6C789C)), 3.4f);
        inked(g, new RoundRectangle2D.Double(10, 54, 80, 12, 8, 8), new Color(0xFFFFFF), 2.6f);
        g.setColor(new Color(0x4A5478));
        for (int x = 20; x <= 80; x += 20) g.fill(new Ellipse2D.Double(x - 3, 77, 6, 6));
    }

    /** The end of the flight. */
    private static void flag(Graphics2D g) {
        Shape pole = new RoundRectangle2D.Double(16, 6, 8, 88, 6, 6);
        Path2D cloth = new Path2D.Double();
        cloth.moveTo(24, 12);
        cloth.curveTo(42, 2, 60, 24, 90, 12);
        cloth.lineTo(90, 56);
        cloth.curveTo(60, 68, 42, 46, 24, 56);
        cloth.closePath();
        halo(g, pole, cloth);
        inked(g, cloth, Color.WHITE, 3.4f);
        Shape clip = g.getClip();
        g.clip(cloth);
        g.setColor(INK);
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++) {
                if ((row + col) % 2 == 0) g.fill(new Rectangle2D.Double(24 + col * 13.2, 1 + row * 13.4 + Math.sin(col * 1.4) * -3, 13.2, 13.4));
            }
        }
        g.setClip(clip);
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(cloth);
        inked(g, pole, new GradientPaint(16, 0, new Color(0xFFE08A), 24, 0, new Color(0xB5700E)), 3f);
    }

    /** The ship everybody would rather have built. */
    private static void star(Graphics2D g) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? 46 : 21, a = -Math.PI / 2 + i * Math.PI / 5;
            if (i == 0) star.moveTo(50 + r * Math.cos(a), 53 + r * Math.sin(a));
            else star.lineTo(50 + r * Math.cos(a), 53 + r * Math.sin(a));
        }
        star.closePath();
        halo(g, star);
        inked(g, star, new GradientPaint(30, 8, new Color(0xFFF6B4), 70, 92, new Color(0xF08A0A)), 3.6f);
        g.setColor(new Color(255, 255, 255, 170));
        g.fill(poly(50, 17, 57, 39, 50, 53, 43, 39));
    }

    /** A module that is not there any more. */
    private static void wreck(Graphics2D g) {
        Path2D burst = new Path2D.Double();
        double[] reach = {46, 24, 40, 20, 47, 25, 38, 22, 46, 20, 42, 24, 47, 21, 39, 23};
        for (int i = 0; i < reach.length; i++) {
            double a = -1.35 + i * 2 * Math.PI / reach.length;
            if (i == 0) burst.moveTo(50 + reach[i] * Math.cos(a), 50 + reach[i] * Math.sin(a));
            else burst.lineTo(50 + reach[i] * Math.cos(a), 50 + reach[i] * Math.sin(a));
        }
        burst.closePath();
        halo(g, burst);
        inked(g, burst, new RadialGradientPaint(new Point2D.Double(50, 50), 46, new float[]{0, 0.4f, 1},
                new Color[]{new Color(0xFFF9C8), new Color(0xFFB52A), new Color(0xE8360C)}), 3.4f);
        inked(g, poly(38, 40, 56, 34, 66, 48, 58, 64, 42, 62, 34, 52), new GradientPaint(36, 36, new Color(0xE8ECF8), 64, 64, new Color(0x59648A)), 3f);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D crack = new Path2D.Double();
        crack.moveTo(47, 37);
        crack.lineTo(52, 47);
        crack.lineTo(46, 52);
        crack.lineTo(52, 63);
        g.draw(crack);
    }

    /** Nothing will stop it. */
    private static void never(Graphics2D g) {
        Path2D cross = poly(22, 8, 50, 36, 78, 8, 92, 22, 64, 50, 92, 78, 78, 92, 50, 64, 22, 92, 8, 78, 36, 50, 8, 22);
        halo(g, cross);
        inked(g, cross, new GradientPaint(20, 8, new Color(0xFF9A86), 80, 92, new Color(0xC2160C)), 3.6f);
    }

    /** The ink runs thicker around the whole figure than inside it, and the pale rim is outside the ink. */
    private static void halo(Graphics2D g, Shape... parts) {
        for (int rim = 0; rim < 2; rim++) {
            g.setColor(rim == 0 ? RIM : INK);
            g.setStroke(new BasicStroke(rim == 0 ? 13 : 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (Shape part : parts) g.draw(part);
        }
    }
}
