import org.jline.utils.WCWidth;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * A photograph of a terminal, so that a text screen can be looked at the way the JavaFX ones are.
 *
 * A terminal's look depends on its size, and the only way to see a layout at 60 columns and at
 * 200 is to have both terminals. This paints a grid of cells into a PNG instead: one per size,
 * from a script, with nobody resizing a window by hand.
 */
final class TermShot {
    /** One character cell. A wide character takes two, and the second one is {@code null}. */
    record Cell(String text, Color foreground, Color background, boolean bold) {
    }

    static final Color FOREGROUND = new Color(0xD4D4D4);
    static final Color BACKGROUND = new Color(0x0F1222);

    private static final int[] ANSI = {
            0x1E1E1E, 0xCD3131, 0x0DBC79, 0xE5E510, 0x2472C8, 0xBC3FBC, 0x11A8CD, 0xE5E5E5,
            0x666666, 0xF14C4C, 0x23D18B, 0xF5F543, 0x3B8EEA, 0xD670D6, 0x29B8DB, 0xFFFFFF
    };

    private TermShot() {
    }

    /** The colour a terminal would show for one of its 256 indexed colours. */
    static Color indexed(int index) {
        if (index < 16) {
            return new Color(ANSI[index]);
        }
        if (index < 232) {
            int i = index - 16;
            int[] steps = {0, 95, 135, 175, 215, 255};
            return new Color(steps[i / 36], steps[(i / 6) % 6], steps[i % 6]);
        }
        int grey = 8 + 10 * (index - 232);
        return new Color(grey, grey, grey);
    }

    /**
     * Lays lines of ANSI text into a grid of that size, the way a terminal would: SGR colours and
     * bold, inverse, wide characters, and anything past the edge cut off.
     */
    static Cell[][] fromAnsi(List<String> lines, int width, int height) {
        Cell[][] grid = blank(width, height);
        for (int row = 0; row < Math.min(height, lines.size()); row++) {
            String line = lines.get(row);
            Color fg = FOREGROUND;
            Color bg = BACKGROUND;
            boolean bold = false;
            boolean inverse = false;
            int col = 0;
            for (int i = 0; i < line.length() && col < width; ) {
                char c = line.charAt(i);
                if (c == '\033' && i + 1 < line.length() && line.charAt(i + 1) == '[') {
                    int end = i + 2;
                    while (end < line.length() && (line.charAt(end) < 0x40 || line.charAt(end) > 0x7E)) {
                        end++;
                    }
                    if (end < line.length() && line.charAt(end) == 'm') {
                        String[] codes = line.substring(i + 2, end).split(";", -1);
                        for (int k = 0; k < codes.length; k++) {
                            int code = codes[k].isEmpty() ? 0 : Integer.parseInt(codes[k]);
                            switch (code) {
                                case 0 -> { fg = FOREGROUND; bg = BACKGROUND; bold = false; inverse = false; }
                                case 1 -> bold = true;
                                case 22 -> bold = false;
                                case 7 -> inverse = true;
                                case 27 -> inverse = false;
                                case 39 -> fg = FOREGROUND;
                                case 49 -> bg = BACKGROUND;
                                case 38, 48 -> {
                                    Color colour;
                                    if (codes[k + 1].equals("5")) {
                                        colour = indexed(Integer.parseInt(codes[k + 2]));
                                        k += 2;
                                    } else {
                                        colour = new Color(Integer.parseInt(codes[k + 2]),
                                                Integer.parseInt(codes[k + 3]), Integer.parseInt(codes[k + 4]));
                                        k += 4;
                                    }
                                    if (code == 38) fg = colour; else bg = colour;
                                }
                                default -> {
                                    if (code >= 30 && code <= 37) fg = indexed(code - 30);
                                    else if (code >= 40 && code <= 47) bg = indexed(code - 40);
                                    else if (code >= 90 && code <= 97) fg = indexed(code - 90 + 8);
                                    else if (code >= 100 && code <= 107) bg = indexed(code - 100 + 8);
                                }
                            }
                        }
                    }
                    i = end + 1;
                    continue;
                }
                int point = line.codePointAt(i);
                i += Character.charCount(point);
                int cells = Math.max(0, WCWidth.wcwidth(point));
                if (cells == 0 || col + cells > width) {
                    continue;
                }
                Color front = inverse ? bg : fg;
                Color back = inverse ? fg : bg;
                grid[row][col] = new Cell(new String(Character.toChars(point)), front, back, bold);
                if (cells == 2) {
                    grid[row][col + 1] = new Cell(null, front, back, bold);
                }
                col += cells;
            }
        }
        return grid;
    }

    static Cell[][] blank(int width, int height) {
        Cell[][] grid = new Cell[height][width];
        for (Cell[] row : grid) {
            java.util.Arrays.fill(row, new Cell(" ", FOREGROUND, BACKGROUND, false));
        }
        return grid;
    }

    /** Paints the grid, one monospaced cell per character, into a PNG at that path. */
    static void png(Cell[][] grid, Path out) throws IOException {
        Font plain = new Font(Font.MONOSPACED, Font.PLAIN, Integer.getInteger("size", 15));
        Font bold = plain.deriveFont(Font.BOLD);
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        FontMetrics metrics = probe.createGraphics().getFontMetrics(plain);
        int cellWidth = metrics.charWidth('M');
        int cellHeight = metrics.getAscent() + metrics.getDescent();
        int margin = 12;

        int columns = grid.length == 0 ? 0 : grid[0].length;
        BufferedImage image = new BufferedImage(columns * cellWidth + 2 * margin,
                grid.length * cellHeight + 2 * margin, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());

        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < columns; col++) {
                Cell cell = grid[row][col];
                int x = margin + col * cellWidth;
                int y = margin + row * cellHeight;
                g.setColor(cell.background());
                g.fillRect(x, y, cellWidth, cellHeight);
                if (cell.text() != null && !cell.text().isBlank()) {
                    g.setColor(cell.foreground());
                    g.setFont(cell.bold() ? bold : plain);
                    g.drawString(cell.text(), x, y + metrics.getAscent());
                }
            }
        }
        g.dispose();
        ImageIO.write(image, "png", out.toFile());
    }
}
