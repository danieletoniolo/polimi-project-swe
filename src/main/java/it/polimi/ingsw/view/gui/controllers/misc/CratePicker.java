package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.controllers.components.StorageController;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import javafx.geometry.Pos;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Objects;

/**
 * Goods laid out to be picked by hand: click a crate and it is chosen, click again and it is not.
 * <p>
 * It was a column of check boxes labelled with the names of the enum's constants.
 */
public final class CratePicker extends HBox {
    /**
     * @param goods what there is to choose from; empty places are skipped
     */
    public CratePicker(List<GoodView> goods) {
        super(12);
        setAlignment(Pos.CENTER);
        setMinHeight(92);
        for (GoodView good : goods.stream().filter(Objects::nonNull).toList()) {
            ToggleButton crate = new ToggleButton(null, picture(good, 60));
            crate.setUserData(good);
            crate.getStyleClass().setAll("gt-crate");
            getChildren().add(crate);
        }
    }

    /**
     * A good as a picture of its crate.
     *
     * @param good what is in it
     * @param size how wide
     */
    public static ImageView picture(GoodView good, double size) {
        ImageView picture = new ImageView(StorageController.crate(good));
        picture.setFitWidth(size);
        picture.setPreserveRatio(true);
        picture.setSmooth(true);
        return picture;
    }

    /** @return the goods picked so far, in the order they are laid out */
    public List<GoodView> picked() {
        return getChildren().stream()
                .filter(node -> ((ToggleButton) node).isSelected())
                .map(node -> (GoodView) node.getUserData())
                .toList();
    }
}
