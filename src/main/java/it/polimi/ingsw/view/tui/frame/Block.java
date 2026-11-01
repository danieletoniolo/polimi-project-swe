package it.polimi.ingsw.view.tui.frame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

/**
 * A rectangle of terminal text that knows its own size.
 * <p>
 * The old screens were one string per terminal row, each built by appending the ship's row, then
 * so many spaces, then a row of the reserved pile, then a row of the timer if this was the right
 * line for it. Nothing could move, because nothing knew where anything else ended. A block is one
 * piece of drawing; putting blocks beside or under each other is all the layout there is.
 *
 * @param lines the rows, top to bottom, as they would be printed
 * @author Daniele Toniolo
 */
public record Block(List<String> lines) {
    public static final Block EMPTY = new Block(List.of());

    public Block {
        lines = List.copyOf(lines);
    }

    public static Block of(String... lines) {
        return new Block(Arrays.asList(lines));
    }

    /** A block from anything that draws itself one row at a time. */
    public static Block drawn(int rows, IntFunction<String> row) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            lines.add(row.apply(i));
        }
        return new Block(lines);
    }

    public int width() {
        return lines.stream().mapToInt(Text::width).max().orElse(0);
    }

    public int height() {
        return lines.size();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** Blocks side by side, top-aligned, {@code gap} columns apart. Empty ones take no room. */
    public static Block row(int gap, Block... blocks) {
        List<Block> shown = Arrays.stream(blocks).filter(b -> !b.isEmpty()).toList();
        int height = shown.stream().mapToInt(Block::height).max().orElse(0);
        List<String> lines = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < shown.size(); c++) {
                Block block = shown.get(c);
                boolean last = c == shown.size() - 1;
                String cell = r < block.height() ? block.lines.get(r) : "";
                // The last one is not padded: trailing spaces are just bytes to send.
                line.append(last ? cell : Text.pad(cell, block.width()) + " ".repeat(gap));
            }
            lines.add(line.toString());
        }
        return new Block(lines);
    }

    /** Blocks one under the other, {@code gap} blank lines apart. Empty ones take no room. */
    public static Block column(int gap, Block... blocks) {
        List<String> lines = new ArrayList<>();
        for (Block block : blocks) {
            if (block.isEmpty()) {
                continue;
            }
            if (!lines.isEmpty()) {
                for (int i = 0; i < gap; i++) {
                    lines.add("");
                }
            }
            lines.addAll(block.lines);
        }
        return new Block(lines);
    }

    /** Every line pushed right by that many columns. */
    public Block indent(int columns) {
        String margin = " ".repeat(columns);
        return new Block(lines.stream().map(line -> line.isEmpty() ? line : margin + line).toList());
    }

    /** At most that many lines: the ones past the bottom are dropped. */
    public Block top(int rows) {
        return rows >= height() ? this : new Block(lines.subList(0, Math.max(0, rows)));
    }

    /** In a rounded box, with an optional title set into the top border. */
    public Block boxed(String title) {
        int inner = Math.max(width(), title == null ? 0 : Text.width(title) + 2);
        List<String> boxed = new ArrayList<>();
        String head = title == null || title.isEmpty() ? "─".repeat(inner + 2)
                : "─ " + title + " " + "─".repeat(inner - Text.width(title) - 1);
        boxed.add("╭" + head + "╮");
        for (String line : lines) {
            boxed.add("│ " + Text.pad(line, inner) + " │");
        }
        boxed.add("╰" + "─".repeat(inner + 2) + "╯");
        return new Block(boxed);
    }
}
