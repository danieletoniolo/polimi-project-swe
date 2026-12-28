package it.polimi.ingsw.view.gui.controllers.board;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.controllers.components.StorageController;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.controllers.misc.Players;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What is written in the middle of the route, and how far ahead of a ship it looks.
 * <p>
 * The printed route says everything it knows all the time, in the space it has: what things are
 * worth, what stops what, who starts where. On a screen that is a great deal of very small print,
 * of which one line matters at any moment. So the middle holds one thing, the one being decided.
 *
 * @param key     the same for two that differ only in their numbers, so one can take the other's place unnoticed
 * @param content what to show in the middle
 * @param whose   the ship to look ahead of, or nothing
 * @param ahead   how many steps it is about to move, back if less than nothing
 * @param grid    whether the places the ships start from are marked
 */
public record Briefing(String key, Node content, MarkerView whose, int ahead, boolean grid) {
    /** The room a briefing is laid out for; it is then drawn as large as the middle allows. */
    static final double WIDTH = 214;
    static final double HEIGHT = 112;

    private static final String GOOD = "gt-route-good";
    private static final String BAD = "gt-route-bad";
    private static final String EVEN = "gt-route-even";

    /** How a comparison is going. */
    public enum Odds {
        WINNING(GOOD, "route.winning"),
        TIED(EVEN, "route.tied"),
        LOSING(BAD, "route.losing");

        private final String style;
        private final String caption;

        Odds(String style, String caption) {
            this.style = style;
            this.caption = caption;
        }
    }

    /** Before the flight: where the ships start from, and what there is to win. */
    public static Briefing launch(LevelView level) {
        int worth = level.getValue();
        HBox order = row(10, icon("flag", 30), number(places(level), ""));
        HBox rest = row(8, icon("star", 28), number(String.valueOf(2 * worth), ""), gap(8), icon("wreck", 28), number("−1", BAD));
        return new Briefing("launch", stack(5, order, rest, goods(24)), null, 0, true);
    }

    /** What arriving first, second and so on is worth. */
    public static Briefing arrival(LevelView level) {
        return new Briefing("arrival", stack(4, row(12, icon("flag", 44), number(places(level), "")), caption(I18n.get("route.arrival"))), null, 0, false);
    }

    /** What each of the goods is worth. */
    public static Briefing worth() {
        return new Briefing("worth", stack(8, goods(36), caption(I18n.get("route.worth"))), null, 0, false);
    }

    /**
     * How far the engines take a ship.
     *
     * @param steps what is running is worth
     * @param most  what it would be worth with everything on
     */
    public static Briefing thrust(MarkerView whose, int steps, int most) {
        String caption = most > steps ? I18n.get("route.stepsUpTo", most) : I18n.get("route.steps");
        return new Briefing("thrust", stack(2, row(10, icon("thrust", 46), figure("+" + steps, GOOD)), caption(caption)), whose, steps, false);
    }

    /** What it costs in time to take what the card offers. */
    public static Briefing days(MarkerView whose, int days) {
        return new Briefing("days", stack(2, figure("−" + days, BAD), caption(I18n.get("route.days"))), whose, -days, false);
    }

    /**
     * A ship's cannons against an enemy's.
     *
     * @param mine   what is running is worth
     * @param theirs what has to be beaten
     */
    public static Briefing duel(float mine, int theirs) {
        Odds odds = mine > theirs ? Odds.WINNING : mine == theirs ? Odds.TIED : Odds.LOSING;
        HBox sides = row(12, icon("firepower", 42), figure(PlayerPlate.number(mine), odds.style), label(I18n.get("route.against"), "gt-route-caption"), figure(String.valueOf(theirs), ""));
        return new Briefing("duel", stack(2, sides, caption(I18n.get(odds.caption), odds.style)), null, 0, false);
    }

    /**
     * What stops what is coming.
     *
     * @param coming what the card has, in any order
     * @param now    what is on its way, or nothing if it is not known
     * @param which  which one it is, counting from one, or nothing
     */
    public static Briefing hits(Collection<HitTypeView> coming, HitTypeView now, int which) {
        HBox kinds = row(26);
        for (HitTypeView type : HitTypeView.values()) {
            if (!coming.contains(type)) {
                continue;
            }
            HBox stops = row(4);
            for (String stop : switch (type) {
                case SMALLMETEOR -> List.of("smooth", "shield");
                case LARGEMETEOR -> List.of("firepower");
                case LIGHTFIRE -> List.of("shield");
                case HEAVYFIRE -> List.of("never");
            }) {
                stops.getChildren().add(icon(stop, 32));
            }
            Region arrow = new Region();
            arrow.getStyleClass().add("gt-route-arrow");
            VBox kind = stack(3, icon(picture(type), 40), arrow, stops);
            kind.setOpacity(now == null || now == type ? 1 : 0.32);
            kinds.getChildren().add(kind);
        }
        return new Briefing("hits", which > 0 ? stack(3, kinds, caption(I18n.get("route.hitOf", which, coming.size()))) : kinds, null, 0, false);
    }

    /**
     * The one with the least of something pays for it.
     *
     * @param what   the picture of what is counted
     * @param counts how much of it each ship has
     * @param price  what the least pays
     */
    public static Briefing least(String what, Map<MarkerView, Float> counts, String price) {
        double fewest = counts.values().stream().mapToDouble(Float::doubleValue).min().orElse(0);
        HBox ships = row(12);
        new EnumMap<>(counts).forEach((marker, count) -> {
            Label value = number(PlayerPlate.number(count), count == fewest ? BAD : "");
            ships.getChildren().add(stack(1, Players.face(marker, 36), value));
        });
        return new Briefing("least-" + what, stack(4, row(8, icon(what, 30), ships), caption(price)), null, 0, false);
    }

    private static String places(LevelView level) {
        int worth = level.getValue();
        return 4 * worth + "  " + 3 * worth + "  " + 2 * worth + "  " + worth;
    }

    private static HBox goods(double size) {
        HBox goods = row(size / 4);
        for (GoodView good : List.of(GoodView.RED, GoodView.YELLOW, GoodView.GREEN, GoodView.BLUE)) {
            goods.getChildren().add(row(3, PlayerPlate.icon(StorageController.crate(good), size), number(String.valueOf(value(good)), "")));
        }
        return goods;
    }

    private static int value(GoodView good) {
        return switch (good) {
            case RED -> 4;
            case YELLOW -> 3;
            case GREEN -> 2;
            case BLUE -> 1;
        };
    }

    private static String picture(HitTypeView type) {
        return switch (type) {
            case SMALLMETEOR -> "meteorSmall";
            case LARGEMETEOR -> "meteorLarge";
            case LIGHTFIRE -> "fireLight";
            case HEAVYFIRE -> "fireHeavy";
        };
    }

    private static Node icon(String name, double size) {
        return PlayerPlate.icon("/image/misc/" + name + ".png", size);
    }

    private static Label number(String text, String style) {
        return label(text, "gt-route-number", style);
    }

    private static Label figure(String text, String style) {
        return label(text, "gt-route-figure", style);
    }

    private static Label caption(String text, String... styles) {
        Label caption = label(text, "gt-route-caption", styles);
        caption.setWrapText(true);
        // It goes below what it is about, where the ring is already closing in.
        caption.setMinWidth(0);
        caption.setMaxWidth(WIDTH * 0.82);
        // Whole, even when the numbers above leave it a little less than its two lines.
        caption.setMinHeight(Region.USE_PREF_SIZE);
        caption.setAlignment(Pos.CENTER);
        return caption;
    }

    private static Label label(String text, String style, String... more) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        for (String another : more) {
            if (!another.isEmpty()) {
                label.getStyleClass().add(another);
            }
        }
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    private static Region gap(double width) {
        Region gap = new Region();
        gap.setMinWidth(width);
        return gap;
    }

    private static HBox row(double spacing, Node... children) {
        HBox row = new HBox(spacing, children);
        row.setAlignment(Pos.CENTER);
        row.setMaxHeight(Region.USE_PREF_SIZE);
        return row;
    }

    private static VBox stack(double spacing, Node... children) {
        VBox stack = new VBox(spacing, children);
        stack.setAlignment(Pos.CENTER);
        return stack;
    }
}
