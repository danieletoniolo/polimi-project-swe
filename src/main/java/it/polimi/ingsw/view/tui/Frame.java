package it.polimi.ingsw.view.tui;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.frame.Text;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import org.jline.terminal.Attributes;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.utils.AttributedString;
import org.jline.utils.Display;
import org.jline.utils.InfoCmp.Capability;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole terminal, drawn as one frame.
 * <p>
 * Each screen used to print its own rows at row numbers it had counted, and pad them with spaces
 * it had counted too; nothing checked that the terminal had that many rows or columns, and a
 * resize left whatever had been printed where it was. Now the screen only says what it shows and
 * what it asks. The frame builds the whole screen at the size the terminal has right now, and
 * jline's {@link Display} sends only the cells that changed. A resize is one more redraw.
 * <pre>
 *  GALAXY TRUCKER   Costruzione                           Daniele  7 crediti
 *
 *  the screen's body, drawn for the width there is
 *
 * ───────────────────────────────────────────────────────────────────────────
 *  the last message
 *  the question
 *  ▸ the options, in as many columns as fit
 *  which keys do what
 * </pre>
 *
 * @author Daniele Toniolo
 */
public final class Frame {
    private static final String BAR = "\033[48;5;236m";
    private static final String SELECTED = "\033[48;5;24m";
    private static final String MESSAGE = "\033[33m";
    private static final String ERROR = "\033[31m";
    private static final Object LOCK = new Object();

    /** Below this there is no frame to speak of, whatever the screen. */
    private static final int MIN_WIDTH = 40;
    private static final int MIN_HEIGHT = 10;

    private static Terminal terminal;
    private static Display display;
    private static Attributes saved;
    private static TuiScreenView shown;
    private static Runnable redraw = () -> draw(shown);
    private static volatile int commandRows = 1;

    private Frame() {
    }

    /**
     * Takes over the terminal: its own screen, keys read one at a time, no cursor. Whatever
     * happens next, the terminal is given back as it was when the program ends.
     *
     * @param terminal the terminal to draw on
     */
    public static void open(Terminal terminal) {
        synchronized (LOCK) {
            Frame.terminal = terminal;
            saved = terminal.enterRawMode();
            terminal.puts(Capability.enter_ca_mode);
            terminal.puts(Capability.keypad_xmit);
            terminal.puts(Capability.cursor_invisible);
            bracketPastes(true);
            terminal.flush();
            display = new Display(terminal, true);
        }
        // A resize is just another reason to draw the frame, at the new size.
        terminal.handle(Terminal.Signal.WINCH, _ -> {
            synchronized (LOCK) {
                if (display != null) {
                    display.clear();
                }
            }
            requestRedraw();
        });
        // jline takes Ctrl-C for itself, and its default ends the process without the shutdown
        // hooks: the terminal would be left raw, on the frame's screen. Leaving properly runs them.
        terminal.handle(Terminal.Signal.INT, _ -> System.exit(130));
        Runtime.getRuntime().addShutdownHook(new Thread(Frame::close, "tui-restore"));
    }

    /**
     * Who draws when something asks for a redraw. Once the game is running that is the drawing
     * thread, which holds the model still while it reads it; before that, the frame itself.
     */
    public static void onRedraw(Runnable redraw) {
        Frame.redraw = redraw;
    }

    /** Asks for the frame to be drawn again, by whoever draws it. */
    public static void requestRedraw() {
        redraw.run();
    }

    /** How many rows the options took the last time they were drawn. */
    public static int commandRows() {
        return commandRows;
    }

    /**
     * Draws that screen at the terminal's current size.
     *
     * @param screen what to show
     */
    public static void draw(TuiScreenView screen) {
        synchronized (LOCK) {
            if (terminal == null || screen == null) {
                return;
            }
            shown = screen;
            Size size = terminal.getSize();
            // A terminal that cannot say how big it is gets the size every terminal starts at.
            int width = size.getColumns() > 0 ? size.getColumns() : 80;
            int height = size.getRows() > 0 ? size.getRows() : 24;
            display.resize(height, width);
            List<AttributedString> lines = new ArrayList<>();
            for (String line : compose(screen, Parser.asking(), width, height)) {
                lines.add(AttributedString.fromAnsi(line));
            }
            display.update(lines, -1);
            terminal.flush();
        }
    }

    /**
     * Gives the terminal back, then leaves what the screen says there, where it will stay after
     * the program is gone: "connection lost" is no use on a screen that is about to vanish.
     *
     * @param screen the last screen, or {@code null}
     */
    public static void closeWith(TuiScreenView screen) {
        List<String> last = new ArrayList<>();
        if (screen != null) {
            last.addAll(screen.body(80, 20).lines());
            if (screen.message() != null) {
                last.add(screen.message());
            }
        }
        Terminal closing = terminal;
        close();
        if (closing != null) {
            for (String line : last) {
                closing.writer().println(line);
            }
            closing.writer().flush();
        }
    }

    /** Gives the terminal back as it was found. Safe to call more than once. */
    public static void close() {
        synchronized (LOCK) {
            if (terminal == null) {
                return;
            }
            bracketPastes(false);
            terminal.puts(Capability.cursor_visible);
            terminal.puts(Capability.keypad_local);
            terminal.puts(Capability.exit_ca_mode);
            terminal.setAttributes(saved);
            terminal.flush();
            terminal = null;
            display = null;
        }
    }

    /** Has the terminal say where a paste begins and ends, so a line break in one is not an Enter. */
    private static void bracketPastes(boolean on) {
        if (!Terminal.TYPE_DUMB.equals(terminal.getType())) {
            terminal.writer().write(on ? "\033[?2004h" : "\033[?2004l");
        }
    }

    /**
     * The frame for that screen and that question at that size: exactly {@code height} lines of
     * exactly {@code width} columns. Nothing here touches a terminal, so this is what the tests
     * and the screenshots look at.
     */
    public static List<String> compose(TuiScreenView screen, Parser.Ask ask, int width, int height) {
        if (width < MIN_WIDTH || height < MIN_HEIGHT) {
            return tooSmall(width, height, MIN_WIDTH, MIN_HEIGHT);
        }
        // Roomy first. When the screen does not fit, a tight frame: no rule over the commands,
        // no blank lines, and the options on a single line, chosen with up and down.
        Fit roomy = attempt(screen, ask, width, height, false);
        if (roomy.lines() != null) {
            return roomy.lines();
        }
        Fit tight = attempt(screen, ask, width, height, true);
        if (tight.lines() != null) {
            return tight.lines();
        }
        return tooSmall(width, height, Math.max(width, tight.width()), Math.max(height, tight.height()));
    }

    /** A frame that fits, or the size it would have needed. */
    private record Fit(List<String> lines, int width, int height) {
    }

    private static Fit attempt(TuiScreenView screen, Parser.Ask ask, int width, int height, boolean tight) {
        List<String> dock = new ArrayList<>();
        if (!tight) {
            dock.add(Text.DIM + "─".repeat(width) + Text.RESET);
        }
        String message = screen.message();
        if (message != null && !Text.strip(message).isBlank()) {
            // A message from the server can be longer than the terminal is wide: broken between
            // words rather than cut, up to three lines, or two when room is short.
            List<String> lines = Text.width(message) <= width - 2 ? List.of(message) : Text.wrap(message, width - 2);
            for (String line : lines.subList(0, Math.min(tight ? 2 : 3, lines.size()))) {
                dock.add(" " + MESSAGE + line + Text.RESET);
            }
        }
        String question = screen.lineBeforeInput();
        if (question != null && !Text.strip(question).isBlank() && !(ask instanceof Parser.Field)) {
            dock.add(" " + Text.BOLD + question + Text.RESET);
        }
        Block commands = tight && ask instanceof Parser.Choice choice ? selector(choice, width - 2) : commands(ask, width - 2);
        for (String line : commands.lines()) {
            dock.add(" " + line);
        }
        String hints = hints(ask);
        if (!hints.isEmpty()) {
            dock.add(" " + Text.DIM + hints + Text.RESET);
        }

        // Roomy: the title and a blank line above the body, a blank line between it and the dock.
        int chrome = tight ? 1 : 3;
        int bodyHeight = height - chrome - dock.size();
        Block body = bodyHeight > 0 ? screen.body(width - 2, bodyHeight, ask) : Block.EMPTY;
        if (bodyHeight <= 0 || body.height() > bodyHeight || body.width() > width - 2) {
            return new Fit(null, body.width() + 2, body.height() + chrome + dock.size());
        }

        List<String> lines = new ArrayList<>();
        lines.add(titleBar(screen.title(), width));
        if (!tight) {
            lines.add("");
        }
        lines.addAll(body.indent(1).lines());
        while (lines.size() < height - dock.size()) {
            lines.add("");
        }
        lines.addAll(dock);

        List<String> fitted = new ArrayList<>();
        for (String line : lines) {
            fitted.add(Text.pad(line, width));
        }
        return new Fit(fitted, width, height);
    }

    /**
     * The options on one line: the one chosen, and how far through them it is. Up and down move
     * through them; left and right have no columns to jump between.
     */
    private static Block selector(Parser.Choice choice, int width) {
        List<String> options = choice.options();
        if (options.isEmpty()) {
            commandRows = 1;
            return Block.EMPTY;
        }
        commandRows = options.size();
        String counter = Text.DIM + "  " + (choice.selected() + 1) + "/" + options.size() + Text.RESET;
        String option = Text.fit("▸ " + Text.BOLD + options.get(choice.selected()), Math.max(4, width - Text.width(counter)));
        return Block.of(Text.lit(option, SELECTED) + counter);
    }

    private static String titleBar(String title, int width) {
        String left = Text.BOLD + " GALAXY TRUCKER " + Text.RESET + BAR + "  " + title;
        String right = who() + " ";
        int room = width - Text.width(left) - Text.width(right);
        String line = room >= 2 ? left + " ".repeat(room) + right : left;
        return Text.lit(Text.pad(line, width), BAR);
    }

    /**
     * The player, once there is one: name in their colour, and their credits once in a game. And
     * where this program is hosting, if it is: that is the address the others have to be given.
     */
    private static String who() {
        MiniModel model = MiniModel.getInstance();
        PlayerDataView player = model.getClientPlayer();
        String hosting = ClientBoot.hostedAt().map(address -> "  ·  " + I18n.get("host.hostingAt", address)).orElse("");
        if (player != null) {
            return Text.BOLD + player.drawLineTui(0) + Text.RESET + "  " + I18n.get("tui.coins", player.getCoins()) + hosting;
        }
        String nickname = model.getNickname();
        return (nickname == null ? "" : Text.BOLD + nickname + Text.RESET) + hosting;
    }

    /** The options in as many columns as fit, filled top to bottom, or the line being typed. */
    private static Block commands(Parser.Ask ask, int width) {
        return switch (ask) {
            case Parser.Choice choice -> choices(choice, width);
            case Parser.Field field -> {
                // Too long for the line, like a pasted code, it shows its end: that is where the cursor is.
                int room = Math.max(1, width - Text.width(field.prompt()) - 2);
                String text = Text.width(field.text()) <= room ? field.text()
                        : "…" + field.text().substring(Math.max(0, field.text().length() - room + 1));
                String typed = field.prompt() + " " + text + "\033[7m \033[27m";
                yield field.error() == null ? Block.of(Text.fit(typed, width))
                        : Block.of(Text.fit(typed, width), ERROR + Text.fit(field.error(), width) + Text.RESET);
            }
            case Parser.Cursor _, Parser.Nothing _ -> Block.EMPTY;
        };
    }

    private static Block choices(Parser.Choice choice, int width) {
        List<String> options = choice.options();
        int count = options.size();
        if (count == 0) {
            commandRows = 1;
            return Block.EMPTY;
        }
        int cell = options.stream().mapToInt(Text::width).max().orElse(0) + 4;
        int columns = Math.max(1, Math.min(count, width / cell));
        int rows = (count + columns - 1) / columns;
        // As few columns as those rows need, so the last one is not left nearly empty.
        columns = (count + rows - 1) / rows;
        commandRows = rows;
        // One column takes the room it needs, so the selection is a bar under the option, not
        // a stripe across the terminal.
        int cellWidth = Math.min(width, cell);

        List<String> lines = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < columns; c++) {
                int i = c * rows + r;
                if (i >= count) {
                    break;
                }
                boolean selected = i == choice.selected();
                String option = Text.fit((selected ? "▸ " + Text.BOLD : "  ") + options.get(i), cellWidth - 2);
                line.append(selected ? Text.lit(option, SELECTED) : option).append("  ");
            }
            lines.add(line.toString());
        }
        return new Block(lines);
    }

    private static String hints(Parser.Ask ask) {
        return switch (ask) {
            case Parser.Choice choice when choice.options().isEmpty() -> "";
            // Fewer rows than options means more than one column, and left and right do something.
            case Parser.Choice choice -> I18n.get(commandRows < choice.options().size() ? "tui.hint.grid" : "tui.hint.list");
            case Parser.Field _ -> I18n.get("tui.hint.type");
            case Parser.Cursor _ -> I18n.get("tui.hint.cursor");
            case Parser.Nothing _ -> "";
        };
    }

    private static List<String> tooSmall(int width, int height, int needWidth, int needHeight) {
        String[] text = {
                I18n.get("tui.tooSmall"),
                I18n.get("tui.tooSmallNeed", needWidth, needHeight, width, height),
                I18n.get("tui.tooSmallHint")};
        List<String> lines = new ArrayList<>();
        int top = Math.max(0, (height - text.length) / 2);
        for (int row = 0; row < height; row++) {
            int k = row - top;
            lines.add(Text.center(k >= 0 && k < text.length ? text[k] : "", width));
        }
        return lines;
    }
}
