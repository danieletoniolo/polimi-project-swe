package it.polimi.ingsw.view.gui.controllers.cards;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.gui.effects.Particles;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Transform;
import javafx.stage.Window;

import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;
import javafx.scene.paint.Color;

/**
 * Controller class for managing card display and interactions in the GUI.
 *
 * This controller handles the visual representation of cards, including:
 * - Loading and displaying card images (both covered and uncovered states)
 * - Implementing drag and drop functionality for card movement
 * - Responding to changes in the underlying CardView model
 * - Managing responsive UI scaling and layout
 *
 * The controller implements MiniModelObserver to receive updates when the
 * associated CardView changes, and Initializable to set up the UI components
 * after FXML loading.
 */
public class CardController implements MiniModelObserver, Initializable {
    /**
     * The StackPane that serves as the parent container for the card image.
     */
    /** How round a card's corners are, against its width. */
    private static final double CORNER = 0.09;

    /** How tall the pictures of the cards are. */
    private static final int PICTURE = 1104;

    @FXML private StackPane parent;

    /**
     * The ImageView that displays the card image.
     */
    @FXML
    private ImageView cardImage;

    /**
     * The CardView model associated with this controller.
     * It is set via the setModel method after the FXML has been loaded.
     */
    private CardView cardView;
    
    /**
     * Initializes the controller after its root element has been completely processed.
     * This method sets up the UI components and configures drag and drop functionality for the card image.
     *
     * @param location  The location used to resolve relative paths for the root object, or null if the location is not known
     * @param resources The resources used to localize the root object, or null if the root object was not localized
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Configure parent container sizing to allow flexible resizing
        parent.setMinSize(0, 0);
        parent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Bind card image dimensions to parent container for responsive scaling
        cardImage.fitWidthProperty().bind(parent.widthProperty());
        cardImage.fitHeightProperty().bind(parent.heightProperty());

        // Cards have round corners, and a JPEG cannot be cut to them.
        Rectangle corners = new Rectangle();
        cardImage.layoutBoundsProperty().addListener((_, _, now) -> {
            corners.setWidth(now.getWidth());
            corners.setHeight(now.getHeight());
            corners.setArcWidth(now.getWidth() * CORNER);
            corners.setArcHeight(now.getWidth() * CORNER);
            draw();
        });
        cardImage.localToSceneTransformProperty().addListener((_, _, _) -> draw());
        cardImage.setClip(corners);

       // Drag & drop setup for the card image
       cardImage.setOnDragDetected(event -> {
           // Start drag operation with MOVE transfer mode
           Dragboard db = cardImage.startDragAndDrop(TransferMode.MOVE);
           ClipboardContent content = new ClipboardContent();

           // Store the card ID as drag data for identification during drop
           content.putString(String.valueOf(cardView.getID()));
           db.setContent(content);

           // Set visual feedback during drag using a snapshot of the card image
           db.setDragView(cardImage.snapshot(null, null),
                          event.getX(), event.getY());

           // Consume the event to prevent further processing
           event.consume();
       });
    }

   /**
    * Sets the {@link CardView} model for this controller and registers it as an observer.
    *
    * @param   cardView the CardView model to set
    * @apiNote This method should be called after the FXML has been loaded
    *          to ensure that the cardImage ImageView is initialized.
    */
    public void setModel(CardView cardView) {
       this.cardView = cardView;
       this.cardView.registerObserver(this);
       this.react();
    }

    /**
     * Reacts to changes in the CardView model.
     * This method updates the card image based on the current state of the card.
     */


    /** The face currently on show, so a redraw is told apart from a turn. */
    private String shown;

    /** The picture to draw: the face on show, or the one before while the card is still turning. */
    private String picture;

    /**
     * Draws the picture from a copy near the size it has on the screen. A card is anything from a
     * thumbnail in a pile to a third of the window, and the window itself can be any size.
     */
    private void draw() {
        if (picture == null) {
            return;
        }
        // Measured downwards: a card that turns gets narrower, not shorter.
        Transform placed = cardImage.getLocalToSceneTransform();
        double scale = Math.hypot(placed.getMxy(), placed.getMyy());
        Window window = cardImage.getScene() == null ? null : cardImage.getScene().getWindow();
        double pixels = window == null ? 1 : window.getOutputScaleY();
        Image image = Assets.image(picture, PICTURE, cardImage.getLayoutBounds().getHeight() * scale * pixels);
        if (image != cardImage.getImage()) {
            cardImage.setImage(image);
        }
    }

    private void draw(String path) {
        picture = path;
        draw();
    }

    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                String path;
                // Update the image based on the card model
                if (cardView.isCovered()) {
                    path = switch (cardView.getLevel()) {
                        case 1 -> "/image/card/covered_1.jpg";
                        case 2 -> "/image/card/covered_2.jpg";
                        default -> throw new IllegalStateException("Unexpected value: " + cardView.getLevel());
                    };
                } else {
                    // The titles are painted into the artwork, so each language has its own forty
                    // images. Only the backs are shared, since they carry no text.
                    path = "/image/card/" + I18n.getLocale().getLanguage() + "/" + cardView.getID() + ".jpg";
                }
                // react() runs on every model change, so only an actual change of face is a turn.
                if (shown != null && !shown.equals(path)) {
                    Animations.flip(cardImage, () -> draw(path));
                    // Turned face up, not face down: that is the moment the table looks at.
                    if (!path.contains("covered")) {
                        Animations.highlight(cardImage);
                        Particles.over(cardImage).ifPresent(layer -> layer.sparkle(
                                layer.local(cardImage.localToScene(cardImage.getBoundsInLocal())), Color.web("#FFD54A")));
                    }
                } else {
                    draw(path);
                }
                shown = path;
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("CardController.react() failed: " + e, true);
            }
        });
    }
}
