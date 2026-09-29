package it.polimi.ingsw.view.miniModel.cards;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that a card still fits its box, in every language.
 * <p>
 * The terminal draws a card in a frame exactly {@link CardView#getColsToDraw()} columns wide. The
 * titles used to be padded by hand — {@code "│      SLAVERS      │"} — so a translation of a
 * different length would have pushed the right border out of line, or, worse, past the end, where
 * the code stops adding the border at all and the frame silently opens.
 * <p>
 * This is the test that makes it safe to touch those strings.
 *
 * @author Daniele Toniolo
 */
class CardBoxTest {
    private static final int WIDTH = CardView.getColsToDraw();
    private static final int HEIGHT = CardView.getRowsToDraw();

    /** Colours do not take up columns, so they do not count towards the width. */
    private static String visible(String line) {
        return line.replaceAll("\033\\[[0-9;]*m", "");
    }

    private static List<HitView> hits(int count) {
        List<HitView> hits = new ArrayList<>();
        HitTypeView[] types = HitTypeView.values();
        HitDirectionView[] directions = HitDirectionView.values();
        for (int i = 0; i < count; i++) {
            hits.add(new HitView(types[i % types.length], directions[i % directions.length]));
        }
        return hits;
    }

    private static List<CardView> everyCard() {
        List<GoodView> goods = List.of(GoodView.RED, GoodView.YELLOW, GoodView.GREEN);
        return List.of(
                new SlaversView(0, false, 2, 6, 5, 3, 2),
                new SmugglersView(1, false, 2, 8, 2, 2, goods),
                new PiratesView(2, false, 2, 7, 8, 2, hits(3)),
                new StarDustView(3, false, 2),
                new OpenSpaceView(4, false, 2),
                new MeteorSwarmView(8, false, 2, hits(5)),
                new PlanetsView(11, false, 2, 3, List.of(goods, goods, goods, goods)),
                new CombatZoneView(15, false, 2, 3, 4, hits(4)),
                new AbandonedShipView(16, false, 2, 4, 6, 2),
                new AbandonedStationView(18, false, 2, 8, 2, goods),
                new EpidemicView(24, false, 2));
    }

    @AfterEach
    void restoreLanguage() {
        I18n.setLocale(Locale.getDefault());
    }

    @Test
    @DisplayName("Every card fills its box exactly, in every language")
    void everyCardFitsTheBox() {
        List<String> wrong = new ArrayList<>();
        for (Locale locale : I18n.supported()) {
            I18n.setLocale(locale);
            for (CardView card : everyCard()) {
                for (int row = 0; row < HEIGHT; row++) {
                    String drawn = visible(card.drawLineTui(row));
                    if (drawn.length() != WIDTH) {
                        wrong.add("%s row %d in %s is %d columns, not %d: %s".formatted(
                                card.getClass().getSimpleName(), row, locale, drawn.length(), WIDTH, drawn));
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    @DisplayName("A card face down fits its box too")
    void coveredCardsFitTheBox() {
        List<String> wrong = new ArrayList<>();
        for (Locale locale : I18n.supported()) {
            I18n.setLocale(locale);
            for (int level : new int[]{1, 2}) {
                CardView covered = new SlaversView(0, true, level, 6, 5, 3, 2);
                for (int row = 0; row < HEIGHT; row++) {
                    String drawn = visible(covered.drawLineTui(row));
                    if (drawn.length() != WIDTH) {
                        wrong.add("covered level %d row %d in %s is %d columns: %s".formatted(
                                level, row, locale, drawn.length(), drawn));
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }
}
