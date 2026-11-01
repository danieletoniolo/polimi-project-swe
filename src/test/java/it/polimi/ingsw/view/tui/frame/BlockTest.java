package it.polimi.ingsw.view.tui.frame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that blocks put side by side and one under the other keep their shape.
 *
 * @author Daniele Toniolo
 */
class BlockTest {
    @Test
    @DisplayName("Side by side, the shorter block is filled so the next one stays in its column")
    void row() {
        Block ship = Block.of("AAA", "AAA", "AAA");
        Block side = Block.of("\033[31mb\033[0m");
        Block decks = Block.of("CC", "CC");

        Block row = Block.row(2, ship, side, decks);

        assertEquals(3, row.height());
        assertEquals(List.of("AAA  b  CC", "AAA     CC", "AAA     "),
                row.lines().stream().map(Text::strip).toList());
        assertEquals(10, row.width());
    }

    @Test
    @DisplayName("An empty block takes no room, and leaves no gap behind")
    void emptyTakesNoRoom() {
        assertEquals(Block.of("A", "", "B").lines(),
                Block.column(1, Block.of("A"), Block.EMPTY, Block.of("B")).lines());
        assertEquals(Block.of("A B").lines(),
                Block.row(1, Block.of("A"), Block.EMPTY, Block.of("B")).lines());
    }

    @Test
    @DisplayName("A box fits its content and its title")
    void boxed() {
        Block box = Block.of("Daniele", "Vittorio").boxed("Lobby");
        assertEquals(List.of(
                "╭─ Lobby ──╮",
                "│ Daniele  │",
                "│ Vittorio │",
                "╰──────────╯"), box.lines());

        Block wide = Block.of("ab").boxed("Una lobby lunga");
        assertEquals(wide.lines().getFirst().length(), wide.lines().getLast().length(),
                "a title wider than the content widens the box instead of breaking it");
    }

    @Test
    @DisplayName("Cutting to a height keeps the top")
    void top() {
        assertEquals(List.of("1", "2"), Block.of("1", "2", "3").top(2).lines());
        assertEquals(3, Block.of("1", "2", "3").top(10).height());
    }
}
