package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.controllers.components.ComponentController;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.ViewablePileView;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.Nodes;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.TilePane;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for a viewable pile in the GUI.
 * Implements the observer pattern to react to changes in the mini model and initializes
 * the related JavaFX components.
 */
public class ViewablePileController implements MiniModelObserver, Initializable {

    /**
     * The StackPane that contains the viewable pile.
     */
    @FXML private StackPane parent;

    /**
     * The ScrollPane that allows scrolling through the viewable pile.
     */
    @FXML private ScrollPane scrollPane;

    /** The tiles themselves, five to a row. */
    @FXML private TilePane tiles;

    /**
     * The ViewablePileView that represents the viewable pile.
     */
    private ViewablePileView viewablePileView;

    /**
     * Initializes the controller after its root element has been completely processed.
     * Binds the width and height of the scroll pane to the parent StackPane,
     * and binds the height of the HBox to the height of the scroll pane.
     *
     * @param url The location used to resolve relative paths for the root object, or null if not known.
     * @param resourceBundle The resources used to localize the root object, or null if not localized.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        scrollPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
    }

    /**
     * Sets the model for this controller and registers it as an observer.
     * Triggers an initial update of the view.
     *
     * @param viewablePileView The ViewablePileView model to be associated with this controller.
     */
    public void setModel(ViewablePileView viewablePileView) {
        this.viewablePileView = viewablePileView;
        this.viewablePileView.registerObserver(this);
        this.react();
    }


    /**
     * Reacts to changes in the observed mini model.
     * Updates the GUI components on the JavaFX Application Thread.
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                tiles.getChildren().clear();
                for (ComponentView component : viewablePileView.getViewableComponents()) {
                    Node tile = Nodes.of(component).getValue0();
                    // It may have been put back from a ship or a hand, which still holds it.
                    if (tile.getParent() instanceof Pane before) {
                        before.getChildren().remove(tile);
                    }
                    tiles.getChildren().add(tile);
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("ViewablePileController.react() failed: " + e, true);
            }
        });
    }

    /**
     * Returns a list of ComponentController instances associated with the components
     * in the current ViewablePileView.
     *
     * @return a list of ComponentController objects for each component in the pile
     */
    public List<ComponentController> getComponentControllers() {
        List<ComponentController> componentControllers = new ArrayList<>();
        for (ComponentView tile : viewablePileView.getViewableComponents()) {
            componentControllers.add(Nodes.of(tile).getValue1());
        }
        return componentControllers;
    }

}
