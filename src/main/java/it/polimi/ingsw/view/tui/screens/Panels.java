package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.board.BoardView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.deck.DeckView;
import it.polimi.ingsw.view.miniModel.logIn.LogInView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;

import java.util.ArrayList;
import java.util.List;

/**
 * The pieces several screens draw: a ship and whose it is, the board, a deck, a heap of tiles.
 * <p>
 * Five screens drew the ship with the player's data beside it, each with its own copy of the
 * arithmetic that decided on which row of the ship the coins went, and how many spaces before them.
 *
 * @author Daniele Toniolo
 */
public final class Panels {
    /** Columns between things side by side. */
    public static final int GAP = 3;

    /** The tile under the cursor. */
    private static final String CURSOR = "\033[48;5;24m";

    private Panels() {
    }

    public static Block ship(SpaceShipView ship) {
        return Block.drawn(ship.getRowsToDraw(), ship::drawLineTui);
    }

    /**
     * A ship with one cell lit, the one a cursor is on.
     *
     * @param row the cell's row in the ship's grid, counted from 0
     * @param col the cell's column in the ship's grid, counted from 0
     */
    public static Block ship(SpaceShipView ship, int row, int col) {
        List<String> lines = new ArrayList<>(ship(ship).lines());
        // One line of column numbers above the tiles, and the row number and two spaces before them.
        int top = 1 + row * ComponentView.getRowsToDraw();
        int left = 3 + col * tileWidth();
        for (int i = 0; i < ComponentView.getRowsToDraw(); i++) {
            lines.set(top + i, Text.litColumns(lines.get(top + i), left, left + tileWidth(), CURSOR));
        }
        return new Block(lines);
    }

    /** The cell a cursor index is on, in a ship's grid, or {@code null} if it is on none. */
    public static int[] cell(SpaceShipView ship, Parser.Ask ask) {
        if (!(ask instanceof Parser.Cursor cursor) || cursor.at() < 0) {
            return null;
        }
        return new int[]{cursor.at() / ship.getCols(), cursor.at() % ship.getCols()};
    }

    /** Name, credits and strengths. */
    public static Block player(PlayerDataView player) {
        Block lines = Block.drawn(player.getRowsToDraw(), player::drawLineTui);
        List<String> bold = new ArrayList<>(lines.lines());
        bold.set(0, Text.BOLD + bold.getFirst() + Text.RESET);
        return new Block(bold);
    }

    /** Name, credits and strengths on one line, for when there is no room for them beside the ship. */
    public static String playerLine(PlayerDataView player) {
        StringBuilder line = new StringBuilder(Text.BOLD + player.drawLineTui(0) + Text.RESET);
        for (int i = 1; i < player.getRowsToDraw(); i++) {
            line.append(Text.DIM).append("  ·  ").append(Text.RESET).append(player.drawLineTui(i));
        }
        return line.toString();
    }

    /** A card on one line: what is written on it, row after row, without the frame round it. */
    public static String cardLine(CardView card) {
        if (card == null) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < CardView.getRowsToDraw(); i++) {
            String row = card.drawLineTui(i).replaceAll("[│╭╮╰╯─]", "").trim();
            if (!Text.strip(row).isBlank()) {
                parts.add(row);
            }
        }
        return String.join(Text.DIM + "  ·  " + Text.RESET, parts);
    }

    /** The reserved or discarded tiles beside a ship. */
    public static Block reserved(SpaceShipView ship) {
        return Block.drawn(ship.getDiscardReservedPile().getRowsToDraw(), ship.getDiscardReservedPile()::drawLineTui);
    }

    /**
     * The first of these layouts that fits, from the most spread out to the most compact. If none
     * does, the shortest one that is narrow enough, and the frame says how much room it needs.
     */
    public static Block first(int width, int height, Block... layouts) {
        Block best = null;
        for (Block layout : layouts) {
            if (layout.width() <= width && layout.height() <= height) {
                return layout;
            }
            boolean better = best == null
                    || (layout.width() <= width && (best.width() > width || layout.height() < best.height()))
                    || (best.width() > width && layout.width() < best.width());
            if (better) {
                best = layout;
            }
        }
        return best == null ? Block.EMPTY : best;
    }

    /**
     * A ship with whose it is and what is set aside beside it, or under it when there is no room.
     *
     * @param ship the ship to draw, which may be a copy being edited
     * @param player whose ship it is
     * @param reservedOf the ship whose reserved tiles to show
     */
    public static Block shipWithPlayer(SpaceShipView ship, PlayerDataView player, SpaceShipView reservedOf,
                                       int width, int height) {
        Block drawn = ship(ship);
        Block info = player(player);
        Block reserved = reserved(reservedOf);
        return first(width, height,
                Block.row(GAP, drawn, Block.column(1, info, reserved)),
                Block.column(1, drawn, Block.row(GAP, info, reserved)),
                Block.column(1, drawn, info, reserved),
                Block.column(0, Block.of(Text.fit(playerLine(player), Math.max(drawn.width(), Math.min(width, 120)))), drawn));
    }

    /** The name of the game in big letters, or in small ones when the big ones do not fit. */
    public static Block banner(int width) {
        LogInView art = MiniModel.getInstance().getLogInView();
        Block big = Block.drawn(LogInView.getRowsToDraw(), art::drawLineTui);
        Block title = big.width() <= width ? big : Block.of(Text.BOLD + "GALAXY TRUCKER" + Text.RESET);
        return Block.column(1, title, Block.of(I18n.get("tui.welcomeGame")));
    }

    /**
     * A code to send to somebody, under what to do with it. Its lines have nothing around them, so
     * that selecting them with the mouse takes the code and nothing else.
     */
    public static Block code(String instruction, String code, int width) {
        List<String> lines = new ArrayList<>(Text.wrap(instruction, width));
        lines.add("");
        for (int from = 0; from < code.length(); from += width) {
            lines.add(Text.BOLD + code.substring(from, Math.min(code.length(), from + width)) + Text.RESET);
        }
        return new Block(lines);
    }

    public static Block board(BoardView board) {
        return Block.drawn(board.getRowsToDraw(), board::drawLineTui);
    }

    public static Block deck(DeckView deck) {
        return Block.drawn(DeckView.getRowsToDraw(), deck::drawLineTui);
    }

    /** One tile, as it is drawn on a ship. */
    public static Block tile(ComponentView tile) {
        return tile == null ? Block.EMPTY : Block.drawn(ComponentView.getRowsToDraw(), tile::drawLineTui);
    }

    /** Columns one tile takes. */
    public static int tileWidth() {
        return Text.width(ComponentView.Up0);
    }

    /** How many tiles side by side fit in that width; never fewer than one. */
    public static int tilesPerRow(int width) {
        return Math.max(1, width / tileWidth());
    }

    /** Rows of tiles that many tiles take at that width. */
    public static int tileRows(int count, int width) {
        return Math.max(1, (count + tilesPerRow(width) - 1) / tilesPerRow(width));
    }

    /**
     * Tiles laid out in as many columns as the width holds, rows {@code first} to
     * {@code first + rows} only, with the one at {@code cursor} lit. A cursor of -1 lights none.
     */
    public static Block tiles(List<ComponentView> tiles, int width, int first, int rows, int cursor) {
        int perRow = tilesPerRow(width);
        List<String> lines = new ArrayList<>();
        int last = Math.min(first + rows, tileRows(tiles.size(), width));
        for (int row = first; row < last; row++) {
            for (int part = 0; part < ComponentView.getRowsToDraw(); part++) {
                StringBuilder line = new StringBuilder();
                for (int k = row * perRow; k < Math.min(tiles.size(), (row + 1) * perRow); k++) {
                    String drawn = tiles.get(k).drawLineTui(part);
                    line.append(k == cursor ? Text.lit(drawn, CURSOR) : drawn);
                }
                lines.add(line.toString());
            }
        }
        return new Block(lines);
    }
}
