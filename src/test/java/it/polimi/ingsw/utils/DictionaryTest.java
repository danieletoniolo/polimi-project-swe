package it.polimi.ingsw.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps the two dictionaries from drifting apart.
 * <p>
 * Nothing else would notice: a key missing from a translation falls back to English, a key that
 * nothing asks for stays there forever, and a mistyped key shows up as {@code !key!} in the
 * middle of a game. These checks are cheap and catch all of it at build time.
 *
 * @author Daniele Toniolo
 */
class DictionaryTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d");
    private static final Pattern LOOKUP = Pattern.compile("I18n\\.get\\(\\s*\"([^\"]+)\"");
    private static final Pattern TITLE_LOOKUP = Pattern.compile("titleTui\\(\\s*\"([^\"]+)\"");
    private static final Pattern FXML_KEY = Pattern.compile("\"%([A-Za-z0-9_.]+)\"");
    private static final Pattern ANY_STRING = Pattern.compile("\"(%?[a-zA-Z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+)\"");

    private static Properties read(String suffix) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = DictionaryTest.class.getResourceAsStream("/i18n/messages" + suffix + ".properties")) {
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    private static Set<String> keysAskedFor() {
        Set<String> asked = new LinkedHashSet<>();
        collect(Path.of("src/main/java"), ".java", LOOKUP, asked);
        collect(Path.of("src/main/java"), ".java", TITLE_LOOKUP, asked);
        collect(Path.of("src/main/resources/fxml"), ".fxml", FXML_KEY, asked);
        return asked;
    }

    @Test
    @DisplayName("Both dictionaries hold exactly the same keys")
    void sameKeys() throws IOException {
        Set<String> english = new TreeSet<>(read("").stringPropertyNames());
        Set<String> italian = new TreeSet<>(read("_it").stringPropertyNames());

        Set<String> untranslated = new TreeSet<>(english);
        untranslated.removeAll(italian);
        Set<String> orphaned = new TreeSet<>(italian);
        orphaned.removeAll(english);

        assertEquals(Set.of(), untranslated, "keys with no Italian");
        assertEquals(Set.of(), orphaned, "Italian keys nothing else has");
    }

    @Test
    @DisplayName("Apostrophes are escaped where MessageFormat would eat them, and nowhere else")
    void apostrophes() throws IOException {
        List<String> wrong = new ArrayList<>();
        for (String suffix : List.of("", "_it")) {
            Properties dictionary = read(suffix);
            for (String key : new TreeSet<>(dictionary.stringPropertyNames())) {
                String value = dictionary.getProperty(key);
                boolean formatted = PLACEHOLDER.matcher(value).find();
                // A value with placeholders goes through MessageFormat, where a lone apostrophe
                // quotes what follows and silently swallows it.
                if (formatted && value.replace("''", "").contains("'")) {
                    wrong.add("messages" + suffix + ": " + key + " has a lone apostrophe");
                }
                // A value without them is used as written, so a doubled apostrophe would show.
                if (!formatted && value.contains("''")) {
                    wrong.add("messages" + suffix + ": " + key + " has a doubled apostrophe");
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    @DisplayName("Every key the code asks for exists")
    void noMissingKeys() throws IOException {
        Set<String> asked = keysAskedFor();
        Set<String> missing = new TreeSet<>(asked);
        missing.removeAll(read("").stringPropertyNames());

        assertEquals(Set.of(), missing, "keys asked for that the dictionary does not have");
        assertTrue(asked.size() > 200, "the scan found almost nothing, so it is not scanning");
    }

    @Test
    @DisplayName("The error sentences and the error codes match, one for one")
    void everyErrorHasASentence() throws IOException {
        Set<String> fromCode = new TreeSet<>();
        for (GameError error : GameError.values()) {
            fromCode.add(error.key());
        }
        Set<String> fromDictionary = new TreeSet<>(read("").stringPropertyNames());
        fromDictionary.removeIf(key -> !key.startsWith("error."));

        assertEquals(fromCode, fromDictionary,
                "a GameError with no sentence, or a sentence with no GameError");
    }

    @Test
    @DisplayName("Every key in the dictionary is used")
    void noOrphanKeys() throws IOException {
        // Not keysAskedFor(): a key picked by a ternary — I18n.get(x ? "a" : "b") — is used just
        // as much, so what counts here is the key appearing as a literal at all.
        Set<String> literals = new LinkedHashSet<>();
        collect(Path.of("src/main/java"), ".java", ANY_STRING, literals);
        collect(Path.of("src/main/resources/fxml"), ".fxml", ANY_STRING, literals);

        Set<String> unused = new TreeSet<>(read("").stringPropertyNames());
        for (GameError error : GameError.values()) {
            literals.add(error.key());
        }
        unused.removeIf(key -> literals.contains(key) || literals.contains("%" + key));
        assertEquals(Set.of(), unused, "keys nothing asks for");
    }

    @Test
    @DisplayName("No sentence is written straight into the interface")
    void noProseOutsideTheDictionary() {
        // The other tests check the keys. None of them can see a sentence that never became a
        // key. Looking only at the calls that put text on a window let a dozen more through: a
        // view's own drawing, an option in a list, a message built with +. So every literal in
        // the interface is read, and the ones that are not text for a player are let go by kind.
        Pattern literal = Pattern.compile("\"((?:[^\"\\\\\n]|\\\\.)*)\"");
        List<String> notForPlayers = List.of("Exception(", "System.err", "requireNonNull", "Logger", "logError",
                "logInfo", "logWarning", "new Thread(", "Thread.ofPlatform", "getResource");

        List<String> prose = new ArrayList<>();
        Path root = Path.of("src/main/java/it/polimi/ingsw/view");
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                List<String> lines;
                try {
                    lines = Files.readAllLines(path);
                } catch (IOException e) {
                    throw new IllegalStateException("Could not read " + path, e);
                }
                for (int n = 0; n < lines.size(); n++) {
                    String line = withoutComment(lines.get(n));
                    String code = line.strip();
                    if (code.startsWith("*") || code.startsWith("/") || notForPlayers.stream().anyMatch(line::contains)) {
                        continue;
                    }
                    Matcher matcher = literal.matcher(line);
                    while (matcher.find()) {
                        String text = matcher.group(1);
                        if (looksLikeProse(text)) {
                            prose.add(root.relativize(path) + ":" + (n + 1) + ": \"" + text + "\"");
                        }
                    }
                }
            });
        } catch (IOException e) {
            throw new IllegalStateException("Could not walk " + root, e);
        }
        assertEquals(List.of(), prose, "these belong in the dictionary, not in the code");
    }

    /** The line up to a {@code //} that is not inside a string. */
    private static String withoutComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length() - 1; i++) {
            char c = line.charAt(i);
            if (c == '\\' && quoted) {
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '/' && line.charAt(i + 1) == '/') {
                return line.substring(0, i);
            }
        }
        return line;
    }

    /**
     * Two words of three letters or more, one of them in lower case, is a sentence; a resource
     * path, a CSS rule, a key, colour escapes and box drawing are not. The game's own name is a
     * name in every language.
     */
    private static boolean looksLikeProse(String text) {
        String words = text.replaceAll("\\\\0?33\\[[0-9;]*m|\\\\u[0-9a-fA-F]{4}|\\\\[nt]", " ");
        if (words.startsWith("/") || words.contains("-fx-") || words.contains("rgba(") || words.equals("Galaxy Trucker")
                || words.strip().matches("[A-Za-z0-9_.%-]+")) {
            return false;
        }
        long longWords = Arrays.stream(words.replaceAll("[^A-Za-z]", " ").trim().split("\\s+"))
                .filter(word -> word.length() >= 3).count();
        return longWords >= 2 && words.matches("(?s).*[a-z]{3,}.*");
    }

    @Test
    @DisplayName("A language the game does not speak falls back to English")
    void unknownLanguageFallsBack() {
        Locale was = I18n.getLocale();
        try {
            I18n.setLocale(Locale.JAPANESE);
            assertEquals(Locale.ENGLISH, I18n.getLocale());
            assertEquals("Close", I18n.get("common.close"));
        } finally {
            I18n.setLocale(was);
        }
    }

    @Test
    @DisplayName("A key that does not exist shows itself instead of throwing")
    void missingKeyIsVisible() {
        assertEquals("!no.such.key!", I18n.get("no.such.key"));
    }

    private static void collect(Path root, String extension, Pattern pattern, Set<String> into) {
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(path -> path.toString().endsWith(extension)).forEach(path -> {
                try {
                    Matcher matcher = pattern.matcher(Files.readString(path));
                    while (matcher.find()) {
                        into.add(matcher.group(1));
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Could not read " + path, e);
                }
            });
        } catch (IOException e) {
            throw new IllegalStateException("Could not walk " + root, e);
        }
    }
}
