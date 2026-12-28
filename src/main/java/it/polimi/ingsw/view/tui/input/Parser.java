package it.polimi.ingsw.view.tui.input;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.Frame;
import org.jline.keymap.BindingReader;
import org.jline.keymap.KeyMap;
import org.jline.terminal.Terminal;
import org.jline.utils.InfoCmp.Capability;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Predicate;

/**
 * Reads what the player types, and says what they are being asked so the frame can draw it.
 * <p>
 * The old parser printed its own menu at a row the screen had counted for it, and started a new
 * thread to read keys every time it asked anything. A thread blocked on the terminal does not stop
 * when interrupted, so every question left one behind, all of them reading the same keyboard.
 * Here one thread reads keys for the whole game and queues them; asking something only says what
 * is being asked, and waits on the queue.
 *
 * @author Daniele Toniolo
 */
public class Parser {
    /** What the player is being asked, which is what the bottom of the frame shows. */
    public sealed interface Ask permits Nothing, Choice, Field, Cursor {
    }

    /** Nothing: the screen is only being looked at. */
    public record Nothing() implements Ask {
    }

    /** One of these options; {@code selected} is the one under the cursor. */
    public record Choice(List<String> options, int selected) implements Ask {
    }

    /** A line of text, typed so far, and why the last one was refused. */
    public record Field(String prompt, String text, String error) implements Ask {
    }

    /** One of {@code count} things laid out in a grid the screen draws, like the tiles in the pile. */
    public record Cursor(int count, int at) implements Ask {
    }

    private static final Ask NOTHING = new Nothing();

    /** Read by the frame on the drawing thread, written on the reading one. */
    private static volatile Ask asking = NOTHING;

    /** How many tiles the grid under a {@link Cursor} has per row, as last drawn. */
    private static volatile int cursorColumns = 1;

    enum Kind {UP, DOWN, LEFT, RIGHT, ENTER, BACK, ERASE, TYPED, PASTE, PASTED, OTHER, CHANGED}

    record Key(Kind kind, String text) {
    }

    private static final Key CHANGED = new Key(Kind.CHANGED, "");

    private final BlockingQueue<Key> keys = new LinkedBlockingQueue<>();

    /**
     * Starts reading the keyboard, for good.
     *
     * @param terminal the terminal the frame is drawn on
     */
    public Parser(Terminal terminal) {
        KeyMap<Kind> map = new KeyMap<>();
        map.bind(Kind.TYPED, KeyMap.range(" -~"));
        map.setUnicode(Kind.TYPED);
        map.setNomatch(Kind.OTHER);
        map.setAmbiguousTimeout(100);
        map.bind(Kind.UP, "\033[A", "\033OA");
        map.bind(Kind.DOWN, "\033[B", "\033OB");
        map.bind(Kind.RIGHT, "\033[C", "\033OC");
        map.bind(Kind.LEFT, "\033[D", "\033OD");
        bind(map, terminal, Kind.UP, Capability.key_up);
        bind(map, terminal, Kind.DOWN, Capability.key_down);
        bind(map, terminal, Kind.RIGHT, Capability.key_right);
        bind(map, terminal, Kind.LEFT, Capability.key_left);
        map.bind(Kind.ENTER, "\r", "\n");
        map.bind(Kind.ERASE, "\177", "\b");
        map.bind(Kind.BACK, "\033");
        map.bind(Kind.PASTE, "\033[200~");
        map.bind(Kind.PASTED, "\033[201~");

        BindingReader reader = new BindingReader(terminal.reader());
        Thread thread = new Thread(() -> {
            boolean pasting = false;
            while (true) {
                Kind kind = reader.readBinding(map);
                if (kind == null) {
                    // The keyboard is gone: input closed, or the terminal with it. Nobody will
                    // ever answer, so there is nothing to wait for.
                    System.exit(0);
                }
                if (kind == Kind.PASTE || kind == Kind.PASTED) {
                    pasting = kind == Kind.PASTE;
                } else if (pasting && kind == Kind.ENTER) {
                    // A code copied off a terminal comes in as many lines as it took there. The
                    // first break would have sent the first line alone.
                    keys.add(new Key(Kind.TYPED, " "));
                } else {
                    keys.add(new Key(kind, reader.getLastBinding()));
                }
            }
        }, "tui-keys");
        thread.setDaemon(true);
        thread.start();
    }

    private static void bind(KeyMap<Kind> map, Terminal terminal, Kind kind, Capability capability) {
        String sequence = KeyMap.key(terminal, capability);
        if (sequence != null && !sequence.isEmpty()) {
            map.bind(kind, sequence);
        }
    }

    /** What the player is being asked right now. */
    public static Ask asking() {
        return asking;
    }

    /** Tells the parser how many tiles a row of the cursor's grid holds, as the frame drew it. */
    public static void cursorColumns(int columns) {
        cursorColumns = Math.max(1, columns);
    }

    private static void ask(Ask ask) {
        asking = ask;
        Frame.requestRedraw();
    }

    /**
     * Waits for the next key. A screen changed from outside ends whatever was being asked.
     */
    private Key next() {
        try {
            Key key = keys.take();
            if (key == CHANGED) {
                asking = NOTHING;
                throw new ScreenChanged();
            }
            return key;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            asking = NOTHING;
            throw new ScreenChanged();
        }
    }

    /** Forgets keys pressed before the question was asked, but not a change of screen. */
    private void forgetTypeAhead() {
        keys.removeIf(key -> key != CHANGED);
    }

    /**
     * Shows the options and waits for one. Up and down move through them, left and right jump a
     * column when the frame lays them out in more than one, and Enter picks.
     *
     * @param options what can be chosen
     * @return the index of the chosen option, or -4 for the cheat key
     */
    public int getCommand(List<String> options) {
        forgetTypeAhead();
        int count = options.size();
        int selected = 0;
        ask(new Choice(List.copyOf(options), selected));
        while (true) {
            Key key = next();
            int rows = Frame.commandRows();
            switch (key.kind()) {
                case UP -> selected = count == 0 ? 0 : Math.floorMod(selected - 1, count);
                case DOWN -> selected = count == 0 ? 0 : Math.floorMod(selected + 1, count);
                case LEFT -> selected = selected - rows >= 0 ? selected - rows : selected;
                case RIGHT -> selected = selected + rows < count ? selected + rows : selected;
                case ENTER -> {
                    asking = NOTHING;
                    return selected;
                }
                case TYPED -> {
                    switch (key.text()) {
                        case "w" -> selected = count == 0 ? 0 : Math.floorMod(selected - 1, count);
                        case "s" -> selected = count == 0 ? 0 : Math.floorMod(selected + 1, count);
                        case "p" -> {
                            asking = NOTHING;
                            return -4;
                        }
                        default -> {
                        }
                    }
                }
                default -> {
                }
            }
            ask(new Choice(List.copyOf(options), selected));
        }
    }

    /**
     * Moves a cursor over a grid of {@code count} things the screen draws, and waits for one.
     *
     * @param count how many there are
     * @return the index of the chosen one, or -1 if the player went back
     */
    public int pick(int count) {
        return pick(count, 0);
    }

    /**
     * The same, with the cursor starting on {@code start}: on a ship, the middle is nearer to
     * everything than a corner.
     */
    public int pick(int count, int start) {
        forgetTypeAhead();
        if (count == 0) {
            return -1;
        }
        int at = Math.clamp(start, 0, count - 1);
        ask(new Cursor(count, at));
        while (true) {
            Key key = next();
            int columns = cursorColumns;
            switch (key.kind()) {
                case LEFT -> at = Math.max(0, at - 1);
                case RIGHT -> at = Math.min(count - 1, at + 1);
                case UP -> at = at - columns >= 0 ? at - columns : at;
                case DOWN -> at = at + columns < count ? at + columns : at;
                case ENTER -> {
                    asking = NOTHING;
                    return at;
                }
                case BACK, ERASE -> {
                    asking = NOTHING;
                    return -1;
                }
                default -> {
                }
            }
            ask(new Cursor(count, at));
        }
    }

    /**
     * Waits for a line of text the validator accepts.
     *
     * @param prompt what is being asked
     * @param initial what the line starts with, ready to be accepted or edited
     * @param validator what makes the line acceptable
     * @param errorMessage what is said when it is not
     * @return the accepted line, trimmed
     */
    public String readText(String prompt, String initial, Predicate<String> validator, String errorMessage) {
        forgetTypeAhead();
        StringBuilder text = new StringBuilder(initial == null ? "" : initial);
        String error = null;
        ask(new Field(prompt, text.toString(), null));
        while (true) {
            Key key = next();
            switch (key.kind()) {
                case ENTER -> {
                    String entered = text.toString().trim();
                    if (validator.test(entered)) {
                        asking = NOTHING;
                        return entered;
                    }
                    error = errorMessage;
                }
                case ERASE -> {
                    if (!text.isEmpty()) {
                        text.deleteCharAt(text.length() - 1);
                    }
                }
                case TYPED -> text.append(key.text());
                default -> {
                }
            }
            ask(new Field(prompt, text.toString(), error));
        }
    }

    /**
     * Reads a nickname: letters, digits and dots.
     *
     * @param prompt what is being asked
     * @return the nickname
     */
    public String readNickname(String prompt) {
        return readText(prompt, "", s -> s.matches("^[a-zA-Z0-9.]+$"), I18n.get("tui.invalidNickname"));
    }

    /**
     * Ends whatever is being asked, because the screen it belonged to was replaced from outside.
     */
    public void changeScreen() {
        keys.add(CHANGED);
    }
}
