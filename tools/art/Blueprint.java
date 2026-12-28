import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws the plan a ship is built on: the squares of the hull and nothing else, so the sky is the
 * sky and not a photograph of cardboard. Squares of 124, with room
 * around them for the numbers. The two layouts in fxml/ship have the same measures.
 *
 *   java tools/art/Blueprint.java src/main/resources/image/cardboard src/main/resources/font/Lamiera-Regular.ttf
 */
public class Blueprint {
    private static final int W = 948, H = 692, CELL = 124, LEFT = 40, TOP = 36;
    /** The places off the ship: as far from the hull as from each other, and level with its top. */
    private static final int SPARE = 112, APART = 12;
    private static final String[] LEARNING = {"...x...", "..xxx..", ".xxxxx.", ".xxxxx.", ".xx.xx."};
    private static final String[] SECOND = {"..x.x..", ".xxxxx.", "xxxxxxx", "xxxxxxx", "xxx.xxx"};

    public static void main(String[] args) throws Exception {
        Font face = Font.createFont(Font.TRUETYPE_FONT, new File(args[1]));
        ImageIO.write(plan(LEARNING, new Color(0x6FC4FF), face), "png", new File(args[0], "ship_I.png"));
        ImageIO.write(plan(SECOND, new Color(0xB9A2FF), face), "png", new File(args[0], "ship_II.png"));
        System.out.println("plans in " + args[0]);
    }

    private static BufferedImage plan(String[] hull, Color line, Font face) {
        BufferedImage image = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(2, 2);

        Area outline = new Area();
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 7; c++) {
                if (hull[r].charAt(c) == 'x') outline.add(new Area(new Rectangle2D.Double(LEFT + c * CELL - 4, TOP + r * CELL - 4, CELL + 8, CELL + 8)));
            }
        }
        // The hull's own edge, glowing outwards.
        for (int i = 9; i > 0; i--) {
            g.setStroke(new BasicStroke(i * 1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(line, 7));
            g.draw(outline);
        }
        g.setPaint(new GradientPaint(0, TOP, new Color(16, 14, 52, 120), 0, H, new Color(8, 8, 30, 165)));
        g.fill(outline);
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(alpha(line, 170));
        g.draw(outline);

        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 7; c++) {
                if (hull[r].charAt(c) == 'x') cell(g, LEFT + c * CELL, TOP + r * CELL, line);
            }
        }
        spare(g, line);

        g.setFont(face.deriveFont(17f));
        FontMetrics m = g.getFontMetrics();
        for (int c = 0; c < 7; c++) {
            // A small ship has no first and no last column.
            if (hull[3].charAt(c) != 'x') continue;
            for (int y : new int[]{18, H - 4}) label(g, m, String.valueOf(4 + c), LEFT + c * CELL + CELL / 2.0, y, line);
        }
        int first = hull[3].indexOf('x'), last = hull[3].lastIndexOf('x') + 1;
        double left = LEFT + first * CELL - 26, right = LEFT + last * CELL + 26;
        for (int r = 0; r < 5; r++) {
            double y = TOP + r * CELL + CELL / 2.0 + 6;
            label(g, m, String.valueOf(5 + r), left, y, line);
            // Beside a small ship, the first row has the places off the ship where its number would go.
            if (r > 0 || right > W - 30) label(g, m, String.valueOf(5 + r), right, y, line);
        }
        g.dispose();
        return image;
    }

    private static void label(Graphics2D g, FontMetrics m, String text, double x, double y, Color line) {
        float at = (float) (x - m.stringWidth(text) / 2.0);
        g.setColor(new Color(0, 0, 0, 170));
        g.drawString(text, at + 1, (float) y + 1.5f);
        g.setColor(alpha(line, 205));
        g.drawString(text, at, (float) y);
    }

    private static void cell(Graphics2D g, double x, double y, Color line) {
        double p = 5, s = CELL - 2 * p;
        RoundRectangle2D square = new RoundRectangle2D.Double(x + p, y + p, s, s, 10, 10);
        g.setPaint(new GradientPaint((float) x, (float) y, alpha(line, 34), (float) x, (float) (y + CELL), alpha(line, 12)));
        g.fill(square);
        g.setStroke(new BasicStroke(1));
        g.setColor(alpha(line, 60));
        g.draw(square);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(line, 150));
        double k = 13;
        for (int i = 0; i < 4; i++) {
            AffineTransform was = g.getTransform();
            g.rotate(Math.PI / 2 * i, x + CELL / 2.0, y + CELL / 2.0);
            Path2D corner = new Path2D.Double();
            corner.moveTo(x + p + 5, y + p + 5 + k);
            corner.lineTo(x + p + 5, y + p + 5);
            corner.lineTo(x + p + 5 + k, y + p + 5);
            g.draw(corner);
            g.setTransform(was);
        }
        g.setStroke(new BasicStroke(1));
        g.setColor(alpha(line, 55));
        g.draw(new Line2D.Double(x + CELL / 2.0 - 5, y + CELL / 2.0, x + CELL / 2.0 + 5, y + CELL / 2.0));
        g.draw(new Line2D.Double(x + CELL / 2.0, y + CELL / 2.0 - 5, x + CELL / 2.0, y + CELL / 2.0 + 5));
    }

    /** Two places off the ship: for tiles put aside, and later for the ones shot off it. */
    private static void spare(Graphics2D g, Color line) {
        for (int i = 1; i <= 2; i++) {
            double x = LEFT + 7 * CELL + 4 - i * SPARE - (i - 1) * APART, y = TOP - 4;
            RoundRectangle2D place = new RoundRectangle2D.Double(x, y, SPARE, SPARE, 14, 14);
            g.setPaint(new GradientPaint(0, (float) y, new Color(2, 3, 12, 190), 0, (float) y + SPARE, new Color(12, 14, 40, 150)));
            g.fill(place);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{8, 6}, 0));
            g.setColor(alpha(line, 150));
            g.draw(place);
        }
    }

    private static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}
