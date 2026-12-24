package it.polimi.ingsw.view.gui.controllers.components;

import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.utils.Logger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;

import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Controller class for managing the visual representation of storage components in the GUI.
 * This class extends ComponentController and implements JavaFX Initializable to handle
 * the display and interaction of storage areas that contain goods represented by colored cargo images.
 *
 * The StorageController is responsible for:
 * - Initializing and configuring the storage pane layout
 * - Reacting to model changes and updating the visual representation
 * - Managing the display of goods as colored cargo images within the storage area
 * - Binding storage pane dimensions to the component image for proper scaling
 */
public class StorageController extends ComponentController implements Initializable {

    /**
     * What covers the tile and holds the visual representation of goods in the storage.
     */
    @FXML private Pane storagePane;

    /**
     * What a good looks like, wherever it is shown.
     *
     * @param good the good
     * @return its crate
     */
    public static Image crate(GoodView good) {
        return Assets.image(switch (good) {
            case RED -> "/image/misc/redCargo.png";
            case YELLOW -> "/image/misc/yellowCargo.png";
            case GREEN -> "/image/misc/greenCargo.png";
            case BLUE -> "/image/misc/blueCargo.png";
        });
    }

    /**
     * Initializes the storage controller by setting up the storage pane properties
     * and binding its dimensions to the component image.
     *
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        super.initialize(location, resources);

        // Ensure the cabinPane can resize properly
        storagePane.setMinSize(0, 0);
        storagePane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Bind the cabinPane to the componentImage's width
        storagePane.prefWidthProperty().bind(componentImage.fitWidthProperty());
        storagePane.prefHeightProperty().bind(componentImage.fitHeightProperty());
    }

    /**
     * Sets the model for this storage controller and registers it as an observer.
     * This method establishes the connection between the controller and the storage view model,
     * enabling the controller to react to changes in the storage state.
     *
     * @param componentView The ComponentView to be set as the model for this controller
     */
    @Override
    public void setModel(ComponentView componentView){
        super.componentView = componentView;
        super.componentView.registerObserver(this);
        this.react();
    }

    /**
     * Reacts to changes in the storage model by updating the visual representation.
     * This method is called whenever the observed storage model changes state.
     * It updates the storage pane by clearing existing goods and adding new ImageViews
     * for each good currently stored, with appropriate colors and sizing.
     */
    @Override
    public void react() {
        super.react();

        Platform.runLater(() -> {
            try {
                // Update the storage pane based on the model's state
                StorageView storage = ((StorageView) super.componentView);

                List<Image> goods = Arrays.stream(storage.getGoods())
                        .filter(Objects::nonNull)
                        .map(StorageController::crate)
                        .toList();
                Sockets.fill(storagePane, componentImage, Sockets.HOLD, true, goods, Sockets.holds(storage.getCapacity()),
                        storage.getCapacity() == 1 ? 0.54 : 0.45, storage.getClockWise());
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("StorageController.react() failed: " + e, true);
            }
        });
    }
}
