package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.client.Online;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.lobby.clientToServer.SetNickname;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Scaling;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.fxml.Initializable;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller for the login screen in the GUI.
 * Implements the observer pattern to react to changes in the MiniModel and handles initialization logic for the login view.
 */
public class LogInController implements MiniModelObserver, Initializable {

    /**
     * The StackPane that serves as the parent container for the login screen.
     */
    @FXML private StackPane parent;

    /**
     * The VBox that contains the login box elements.
     */
    @FXML private VBox loginBox;

    /** Everything drawn against the design canvas, scaled as one piece. */
    @FXML private Group resizeGroup;

    /**
     * The ImageView that displays the title image of the login screen.
     */
    @FXML private ImageView titleImage;

    /**
     * The TextField where the user can input their username.
     */
    @FXML private TextField usernameField;


    /**
     * Initializes the login screen components and binds their properties.
     * Sets up event handlers and default values for the view.
     *
     * @param url The location used to resolve relative paths for the root object, or null if not known.
     * @param resourceBundle The resources used to localize the root object, or null if not localized.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.setDefaultValue();

        usernameField.setOnAction(_ -> {
            String username = usernameField.getText().trim();
            if (!username.isEmpty()) {
                Requests.send(() -> enter(username));
            }
        });

    }

    /** Takes that name and, for whoever was invited, the seat that goes with it. */
    private static StatusEvent enter(String username) {
        StatusEvent named = SetNickname.requester(Client.transceiver, new Object())
                .request(new SetNickname(MiniModel.getInstance().getUserID(), username));
        if (named instanceof Pota) {
            return named;
        }
        StatusEvent seated = Online.takeSeat().orElse(named);
        if (seated instanceof Pota) {
            // The seat went to somebody else, or the game did. There may be others.
            GuiManager.showGames();
        }
        return seated;
    }

    /**
     * Sets the default values for the login screen.
     * Loads the background image and calculates the initial width and height ratios
     * for the login box relative to its parent container.
     */
    private void setDefaultValue() {
        Backdrop.apply(parent, Backdrop.TITLE);
        // One way of scaling, the same as every other screen: the layout is drawn against a fixed
        // canvas and the whole thing is scaled to the window, rather than every property bound to
        // a ratio of it and the font sizes recomputed by hand.
        Scaling.attach(parent, resizeGroup);
    }

    /**
     * Reacts to changes in the MiniModel.
     * This method is called when the observed MiniModel notifies its observers.
     * Currently, this implementation does nothing.
     */
    @Override
    public void react() {
    }
}
