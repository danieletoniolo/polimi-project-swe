package it.polimi.ingsw.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What the game says, in the language it is being played in.
 * <p>
 * There was no mechanism at all: every sentence was a literal, in English, in whichever file
 * happened to say it. {@code ResourceBundle} appeared forty-two times, but only ever as the
 * parameter of {@code initialize(URL, ResourceBundle)} that no controller used — which is the
 * channel {@code FXMLLoader} fills, so it was the one piece already in place.
 * <p>
 * The dictionary is loaded by hand rather than through {@link ResourceBundle#getBundle}: that
 * falls back to the <em>default</em> locale's bundle before the base one, so asking for English
 * on an Italian machine would have returned Italian. Here English is the base and a translation
 * is laid over it, so a key missing from a translation shows in English instead of throwing.
 *
 * @author Daniele Toniolo
 */
public final class I18n {
    /** English first: it is the base the others are laid over. */
    private static final List<Locale> SUPPORTED = List.of(Locale.ENGLISH, Locale.ITALIAN);

    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile Locale locale;
    private static volatile ResourceBundle bundle;

    static {
        set(closest(Locale.getDefault()));
    }

    private I18n() {
    }

    /**
     * @return the languages the game can be played in
     */
    public static List<Locale> supported() {
        return SUPPORTED;
    }

    /**
     * @return the language in use
     */
    public static Locale getLocale() {
        return locale;
    }

    /**
     * Changes the language, and tells whoever is showing text to say it again.
     *
     * @param wanted the language to switch to; the nearest supported one is used
     */
    public static void setLocale(Locale wanted) {
        Locale target = closest(wanted);
        if (target.equals(locale)) {
            return;
        }
        set(target);
        LISTENERS.forEach(Runnable::run);
    }

    /**
     * Registers something to redraw when the language changes.
     *
     * @param listener what to run
     */
    public static void onChange(Runnable listener) {
        LISTENERS.add(listener);
    }

    /**
     * @return the dictionary, for {@code FXMLLoader} to resolve the {@code %key} in a layout
     */
    public static ResourceBundle bundle() {
        return bundle;
    }

    /**
     * Looks up a sentence.
     * <p>
     * A missing key comes back as {@code !key!} rather than as an exception: a typo should show
     * up in the interface, not close the game. The parity test is what keeps it from happening.
     *
     * @param key  what to say
     * @param args what to put in its placeholders
     * @return the sentence, in the language in use
     */
    public static String get(String key, Object... args) {
        if (!bundle.containsKey(key)) {
            return "!" + key + "!";
        }
        String text = bundle.getString(key);
        // Only a sentence with placeholders goes through MessageFormat: it treats an apostrophe
        // as its own quoting character, and Italian is full of them.
        return args.length == 0 ? text : MessageFormat.format(text, args);
    }

    /**
     * Reads {@code --lang=it} or {@code --lang=en} off the command line.
     *
     * @param args the arguments the program was started with
     */
    public static void fromArguments(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--lang=")) {
                setLocale(Locale.forLanguageTag(arg.substring("--lang=".length())));
            }
        }
    }

    /**
     * @param wanted any locale
     * @return the supported language closest to it, English when none matches
     */
    private static Locale closest(Locale wanted) {
        return SUPPORTED.stream()
                .filter(supported -> supported.getLanguage().equals(wanted.getLanguage()))
                .findFirst()
                .orElse(Locale.ENGLISH);
    }

    private static void set(Locale target) {
        Map<String, String> entries = new LinkedHashMap<>(read(""));
        if (!target.equals(Locale.ENGLISH)) {
            entries.putAll(read("_" + target.getLanguage()));
        }
        locale = target;
        bundle = new Dictionary(entries);
    }

    private static Map<String, String> read(String suffix) {
        Map<String, String> entries = new LinkedHashMap<>();
        String path = "/i18n/messages" + suffix + ".properties";
        try (InputStream in = I18n.class.getResourceAsStream(path)) {
            if (in == null) {
                Logger.getInstance().logWarning("No dictionary at " + path, false);
                return entries;
            }
            Properties properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            properties.stringPropertyNames().forEach(key -> entries.put(key, properties.getProperty(key)));
        } catch (IOException e) {
            Logger.getInstance().logError("Could not read " + path + ": " + e, false);
        }
        return entries;
    }

    /** A translation laid over the English base, as one bundle. */
    private static final class Dictionary extends ResourceBundle {
        private final Map<String, String> entries;

        private Dictionary(Map<String, String> entries) {
            this.entries = entries;
        }

        @Override
        protected Object handleGetObject(String key) {
            return entries.get(key);
        }

        @Override
        public Enumeration<String> getKeys() {
            return Collections.enumeration(entries.keySet());
        }
    }
}
