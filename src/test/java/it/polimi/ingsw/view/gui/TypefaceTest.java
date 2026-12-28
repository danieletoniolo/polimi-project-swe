package it.polimi.ingsw.view.gui;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Rectangle2D;
import java.io.InputStream;
import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the typeface of the titles, which is made by a script of this project and by nobody else.
 *
 * @author Daniele Toniolo
 */
class TypefaceTest {
    private static final FontRenderContext PAGE = new FontRenderContext(null, true, true);
    private static Font lamiera;

    @BeforeAll
    static void load() throws Exception {
        try (InputStream in = TypefaceTest.class.getResourceAsStream("/font/Lamiera-Regular.ttf")) {
            assertNotNull(in, "The typeface is not among the resources");
            lamiera = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(1000f);
        }
    }

    @Test
    @DisplayName("The style sheet asks for it by the name it has")
    void itsNameIsTheOneAskedFor() throws Exception {
        assertEquals("Lamiera", lamiera.getFamily());
        try (InputStream in = TypefaceTest.class.getResourceAsStream("/css/theme.css")) {
            assertTrue(new String(in.readAllBytes()).contains("-fx-font-family: \"Lamiera\""));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "it"})
    @DisplayName("It can write whatever the game says")
    void everyLetterIsThere(String language) {
        ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(language));
        for (String key : messages.keySet()) {
            if (key.startsWith("tui.")) {
                continue; // the terminal has its own
            }
            messages.getString(key).codePoints().filter(Character::isLetterOrDigit).forEach(letter ->
                    assertTrue(lamiera.canDisplay(letter), key + ": no " + Character.toString(letter)));
        }
    }

    @Test
    @DisplayName("Capitals and digits stand in the middle of their line")
    void theyAreInTheMiddle() {
        LineMetrics line = lamiera.getLineMetrics("0", PAGE);
        double middle = (line.getDescent() - line.getAscent()) / 2;
        for (String text : new String[]{"H", "0", "46"}) {
            Rectangle2D drawn = lamiera.createGlyphVector(PAGE, text).getVisualBounds();
            assertEquals(middle, drawn.getCenterY(), 5, text);
        }
    }
}
