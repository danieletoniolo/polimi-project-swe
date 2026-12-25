package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.gui.utils.Picture;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;

/**
 * A player at a glance: whose colour, how rich, how strong.
 * <p>
 * The numbers decide most choices in flight — whether the pirates will go for you, who the combat
 * zone will pick on — and the window never showed them. It showed a button to go and look at each
 * ship in turn instead, which is still what clicking a plate does.
 */
public final class PlayerPlate {
    private PlayerPlate() {
    }

    /**
     * The whole plate, for the flight.
     *
     * @param player  whose
     * @param turn    whether everybody is waiting for them
     * @param onClick what clicking it does, or null for the player's own
     */
    public static Region full(PlayerDataView player, boolean turn, Runnable onClick) {
        Label name = name(player);
        HBox readings = new HBox(12,
                reading("/image/misc/firepower.png", range(player.getCannonsStrength(), player.getMaxPotentialCannonsStrength())),
                reading("/image/misc/thrust.png", range(player.getEnginesStrength(), player.getMaxPotentialEnginesStrength())),
                reading("/image/misc/human.png", String.valueOf(crew(player))));
        VBox middle = new VBox(3, name, readings);
        middle.setAlignment(Pos.CENTER_LEFT);
        middle.setMinWidth(0);
        HBox.setHgrow(middle, Priority.ALWAYS);

        Label coins = new Label(String.valueOf(player.getCoins()));
        coins.getStyleClass().add("gt-count");
        coins.setMinWidth(Region.USE_PREF_SIZE);
        HBox purse = new HBox(6, icon("/image/misc/coin.png", 28), coins);
        purse.setAlignment(Pos.CENTER_RIGHT);

        return dress(new HBox(12, marker(player.getMarkerView(), 50), middle, purse), turn, onClick);
    }

    /**
     * Name and colour only, for the screens where there are no numbers yet.
     *
     * @param player  whose
     * @param onClick what clicking it does
     */
    public static Region small(PlayerDataView player, Runnable onClick) {
        return dress(new HBox(10, marker(player.getMarkerView(), 30), name(player)), false, onClick);
    }

    private static Region dress(HBox plate, boolean turn, Runnable onClick) {
        plate.setAlignment(Pos.CENTER_LEFT);
        plate.setPadding(new Insets(4, 8, 4, 6));
        plate.getStyleClass().add(turn ? "gt-plate-turn" : "gt-plate");
        if (onClick != null) {
            plate.getStyleClass().add("gt-plate-open");
            plate.setOnMouseClicked(_ -> onClick.run());
        }
        return plate;
    }

    private static Label name(PlayerDataView player) {
        Label name = new Label(player.getUsername());
        name.getStyleClass().add("gt-reading");
        return name;
    }

    /**
     * A colour's ship, to say who something belongs to.
     *
     * @param marker the colour
     * @param size   how wide
     */
    public static ImageView marker(MarkerView marker, double size) {
        return icon(image(marker), size);
    }

    private static HBox reading(String picture, String value) {
        Label label = new Label(value);
        label.getStyleClass().add("gt-reading");
        label.setMinWidth(Region.USE_PREF_SIZE);
        HBox reading = new HBox(4, icon(picture, 22), label);
        reading.setAlignment(Pos.CENTER_LEFT);
        return reading;
    }

    /** The picture a player's ship goes by. */
    public static Image image(MarkerView marker) {
        return Assets.image(switch (marker) {
            case RED -> "/image/misc/redMarker.png";
            case YELLOW -> "/image/misc/yellowMarker.png";
            case GREEN -> "/image/misc/greenMarker.png";
            case BLUE -> "/image/misc/blueMarker.png";
        });
    }

    public static ImageView icon(String picture, double size) {
        ImageView icon = icon((Image) null, size);
        new Picture(icon, Picture.TOKEN).show(picture);
        return icon;
    }

    /** A picture in a square of that size. */
    public static ImageView icon(Image picture, double size) {
        ImageView icon = new ImageView(picture);
        icon.setFitWidth(size);
        icon.setFitHeight(size);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        return icon;
    }

    /** How many are aboard. */
    public static int crew(PlayerDataView player) {
        return player.getShip().getMapCabins().values().stream().mapToInt(CabinView::getCrewNumber).sum();
    }

    /** What the ship is worth now, and what it could be worth if that is any different. */
    static String range(float now, float most) {
        return most > now ? number(now) + "–" + number(most) : number(now);
    }

    /** A number without the decimals it does not have. */
    public static String number(float value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }
}
