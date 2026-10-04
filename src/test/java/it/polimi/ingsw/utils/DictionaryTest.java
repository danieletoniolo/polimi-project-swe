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
        // key — which is exactly how five of them survived the whole dictionary pass, sitting in
        // displayMessageInfo calls on one screen.
        Pattern shown = Pattern.compile(
                "(?:displayMessageInfo|showInfoMessage|showErrorMessage|setPromptText"
                        + "|setText|new Label|new Button|new Text)\\(\\s*\"([^\"]{8,})\"");

        List<String> prose = new ArrayList<>();
        for (Path root : List.of(Path.of("src/main/java/it/polimi/ingsw/view"))) {
            try (Stream<Path> files = Files.walk(root)) {
                files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                    try {
                        Matcher matcher = shown.matcher(Files.readString(path));
                        while (matcher.find()) {
                            String text = matcher.group(1);
                            // Two words of three letters or more is prose; "0/4", ": " and the
                            // like are not.
                            if (text.split("\\s+").length >= 2
                                    && text.replaceAll("[^A-Za-z ]", "").trim().split("\\s+").length >= 2
                                    && text.matches(".*[a-z]{3,}.*")) {
                                prose.add(root.relativize(path) + ": \"" + text + "\"");
                            }
                        }
                    } catch (IOException e) {
                        throw new IllegalStateException("Could not read " + path, e);
                    }
                });
            } catch (IOException e) {
                throw new IllegalStateException("Could not walk " + root, e);
            }
        }
        assertEquals(List.of(), prose, "these belong in the dictionary, not in the code");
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
