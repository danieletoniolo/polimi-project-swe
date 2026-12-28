package it.polimi.ingsw.view.gui.controllers.ship;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.components.ComponentController;
import it.polimi.ingsw.view.gui.effects.Incoming;
import it.polimi.ingsw.view.gui.effects.ShipPower;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.HPos;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;

/**
 * Controller class for managing the graphical user interface of the spaceship view.
 * <p>
 * Implements the {@link MiniModelObserver} interface to react to model updates and
 * the {@link Initializable} interface to initialize the JavaFX components.
 * Handles the layout, scaling, and dynamic updates of the ship and its components,
 * ensuring synchronization between the UI and the underlying {@link SpaceShipView} model.
 */
public class SpaceShipController implements MiniModelObserver, Initializable {

    /**
     * The StackPane that serves as the parent container for the ship area.
     * It is set in the FXML file and is used to display the ship components.
     */
    @FXML StackPane parent;

    /**
     * The ImageView that displays the background image of the ship (the cardboard background).
     * The image is set in the FXML file.
     */
    @FXML ImageView backgroundImage;

    /**
     * The Group that contains the ship components.
     * It is set in the FXML file and is used to group the ship components together.
     */
    @FXML Group shipGroup;

    /**
     * The GridPane that contains the ship components.
     * It is set in the FXML file and is used to display the components of the ship.
     */
    @FXML GridPane shipGrid;

    /**
     * The secondary GridPane for additional UI elements.
     */
    @FXML GridPane reserveLostGrid;

    /** How many tiles can be put aside, each in a box of the plan. */
    private static final int BOXES = 2;

    /** What is in each box, nothing where it is empty. */
    private List<ComponentView> aside = Arrays.asList(new ComponentView[BOXES]);

    /** What the ship has switched on. */
    private ShipPower power;

    /** What is flying at it. */
    private Incoming incoming;

    /**
     * The SpaceShipView model associated with this controller.
     * It is set via the setModel method after the FXML has been loaded.
     */
    private SpaceShipView spaceShipModel;

    // Original dimensions of the background image
    private static int GRID_COLS;
    private static int GRID_ROWS;

    // Original dimensions of the background image
    private static double ORIGINAL_IMAGE_WIDTH;
    private static double ORIGINAL_IMAGE_HEIGHT;

    // Original dimensions and positions for the ship
    private static double ORIGINAL_GRID_X;
    private static double ORIGINAL_GRID_Y;
    private static double ORIGINAL_GRID_WIDTH;
    private static double ORIGINAL_GRID_HEIGHT;

    // Original dimensions and positions for the reserve/lost grid
    private static double ORIGINAL_SECONDARY_X;
    private static double ORIGINAL_SECONDARY_Y;
    private static double ORIGINAL_SECONDARY_WIDTH;
    private static double ORIGINAL_SECONDARY_HEIGHT;


    /**
     * Initializes the layout and bindings of the graphical elements in the ship view.
     * This method prepares the UI components for proper scaling, positioning, and responsiveness
     * when the parent container is resized. It also sets the default values for the components
     * and clears any previous bindings to avoid conflicts.
     * The initialization process includes:
     * <ul>
     *     <li>Setting default dimensions and positions for the components.</li>
     *     <li>Creating and applying scale and translation bindings to the ship group and
     *     background image, ensuring they resize proportionally to the parent container. </li>
     *     <li>Binding dimensions and positions of the ship grid and reserve grid to maintain
     *     cohesion with the scaled background image.</li>
     *     <li>Centering the ship group within the parent container.</li>
     *     <li>Configuring constraints to ensure a uniform and responsive layout for the ship
     *     grid and reserve grid.</li>
     * </ul>
     * Utility methods such as `setDefaultValue()` and `setupShipGridConstraints()` are invoked to
     * aid in initializing specific detailed aspects of the components.
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Set the default value from the FXML
        setDefaultValue();

        shipGroup.setManaged(false);

        // Remove any existing bindings to prevent conflicts
        backgroundImage.fitWidthProperty().unbind();
        backgroundImage.fitHeightProperty().unbind();
        shipGroup.scaleXProperty().unbind();
        shipGroup.scaleYProperty().unbind();
        shipGroup.translateXProperty().unbind();
        shipGroup.translateYProperty().unbind();

        // Reset the scale and translation of the ship group
        shipGroup.setScaleX(1.0);
        shipGroup.setScaleY(1.0);
        shipGroup.setTranslateX(0.0);
        shipGroup.setTranslateY(0.0);

        // Binding for the scale factor based on the parent StackPane size
        DoubleBinding scaleFactorBinding = Bindings.createDoubleBinding(() -> {
            double parentWidth = parent.getWidth();
            double parentHeight = parent.getHeight();

            if (parentWidth <= 0 || parentHeight <= 0) return 1.0;

            double scaleX = parentWidth / ORIGINAL_IMAGE_WIDTH;
            double scaleY = parentHeight / ORIGINAL_IMAGE_HEIGHT;

            return Math.min(scaleX, scaleY);
        }, parent.widthProperty(), parent.heightProperty());

        // Binding for the scale of the background image
        backgroundImage.fitWidthProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_IMAGE_WIDTH)
        );
        backgroundImage.fitHeightProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_IMAGE_HEIGHT)
        );

        // Binding for the scale of the ship grid
        shipGrid.layoutXProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_GRID_X)
        );
        shipGrid.layoutYProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_GRID_Y)
        );
        shipGrid.prefWidthProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_GRID_WIDTH)
        );
        shipGrid.prefHeightProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_GRID_HEIGHT)
        );

        // The two boxes are drawn on the plan, and so is the gap between them.
        reserveLostGrid.hgapProperty().bind(scaleFactorBinding.multiply(reserveLostGrid.getHgap()));

        // Binding for the scale of the reserve grid
        reserveLostGrid.layoutXProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_SECONDARY_X)
        );
        reserveLostGrid.layoutYProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_SECONDARY_Y)
        );
        reserveLostGrid.prefWidthProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_SECONDARY_WIDTH)
        );
        reserveLostGrid.prefHeightProperty().bind(
                scaleFactorBinding.multiply(ORIGINAL_SECONDARY_HEIGHT)
        );


        // Center the ship group within the parent StackPane
        DoubleBinding centerXBinding = Bindings.createDoubleBinding(() -> {
            double scaledWidth = scaleFactorBinding.get() * ORIGINAL_IMAGE_WIDTH;
            double freeSpace = parent.getWidth() - scaledWidth;
            return Math.max(0, freeSpace / 2.0);
        }, parent.widthProperty(), scaleFactorBinding);

        DoubleBinding centerYBinding = Bindings.createDoubleBinding(() -> {
            double scaledHeight = scaleFactorBinding.get() * ORIGINAL_IMAGE_HEIGHT;
            double freeSpace = parent.getHeight() - scaledHeight;
            return Math.max(0, freeSpace / 2.0);
        }, parent.heightProperty(), scaleFactorBinding);

        shipGroup.translateXProperty().bind(centerXBinding);
        shipGroup.translateYProperty().bind(centerYBinding);

        power = new ShipPower(shipGroup, shipGrid);
        incoming = new Incoming(shipGroup);
        DoubleBinding scaled = scaleFactorBinding;
        Runnable follow = () -> {
            double s = scaled.get();
            power.place(ORIGINAL_GRID_X * s, ORIGINAL_GRID_Y * s, ORIGINAL_GRID_WIDTH / GRID_COLS * s, GRID_COLS, GRID_ROWS);
            incoming.place(ORIGINAL_GRID_X * s, ORIGINAL_GRID_Y * s, ORIGINAL_GRID_WIDTH / GRID_COLS * s, GRID_COLS, GRID_ROWS);
        };
        scaled.addListener((_, _, _) -> follow.run());
        follow.run();

        // Initialize the grid constraints to maintain a square layout
        setupShipGridConstraints();
    }

    /**
     * Configures the constraints of the ship grid to ensure consistent layout
     * behavior. The method dynamically calculates the percentage width and height
     * for each column and row in the grid based on the total number of columns
     * and rows. It then applies these constraints to ensure that columns and rows
     * scale proportionally.
     * <p>
     * The column constraints are set to allow horizontal growth, and the row
     * constraints are set to allow vertical growth, ensuring flexibility in
     * resizing. All existing constraints in the grid are cleared before applying
     * new ones to avoid conflicts.
     * <p>
     * The method is designed to maintain a uniform and responsive layout for the
     * ship grid by distributing available space evenly among its rows and columns.
     */
    private void setupShipGridConstraints() {
        double percW = 100.0 / GRID_COLS;
        double percH = 100.0 / GRID_ROWS;

        shipGrid.getColumnConstraints().clear();
        shipGrid.getRowConstraints().clear();

        for (int c = 0; c < GRID_COLS; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(percW);
            cc.setHgrow(Priority.ALWAYS);
            shipGrid.getColumnConstraints().add(cc);
        }

        for (int r = 0; r < GRID_ROWS; r++) {
            RowConstraints rc = new RowConstraints();
            rc.setPercentHeight(percH);
            rc.setVgrow(Priority.ALWAYS);
            shipGrid.getRowConstraints().add(rc);
        }
    }

    /**
     * Sets the default values for various properties related to the ship grid,
     * background image, and reserve grid. The method captures the initial dimensions
     * and positions of UI elements to ensure consistent behavior and layout during
     * resizing or scaling operations. Specifically, it:
     * <ul>
     *   <li>Records the column and row counts of the ship grid.</li>
     *   <li>Stores the original dimensions of the background image.</li>
     *   <li>Captures the initial layout and preferred dimensions of the ship grid.</li>
     *   <li>Records the initial layout and preferred dimensions of the reserve grid.</li>
     * </ul>
     * <p>
     * This method is intended to act as a baseline setup to maintain responsive
     * UI behavior by referencing these default values when recalculating dimensions
     * or positions of the elements.
     */
    private void setDefaultValue() {
        GRID_COLS = shipGrid.getColumnCount();
        GRID_ROWS = shipGrid.getRowCount();

        ORIGINAL_IMAGE_WIDTH = backgroundImage.getFitWidth();
        ORIGINAL_IMAGE_HEIGHT = backgroundImage.getFitHeight();

        ORIGINAL_GRID_X = shipGrid.getLayoutX();
        ORIGINAL_GRID_Y = shipGrid.getLayoutY();
        ORIGINAL_GRID_WIDTH = shipGrid.getPrefWidth();
        ORIGINAL_GRID_HEIGHT = shipGrid.getPrefHeight();

        ORIGINAL_SECONDARY_X = reserveLostGrid.getLayoutX();
        ORIGINAL_SECONDARY_Y = reserveLostGrid.getLayoutY();
        ORIGINAL_SECONDARY_WIDTH = reserveLostGrid.getPrefWidth();
        ORIGINAL_SECONDARY_HEIGHT = reserveLostGrid.getPrefHeight();
    }

    /**
     * Sets the current model for the controller and registers the controller as an observer
     * to the specified model. This method ensures that the controller reacts to changes
     * in the model by invoking the appropriate reactions.
     *
     * @param model the model object to be set, which is expected to be an instance of SpaceShipView.
     */
    public void setModel(Object model) {
        this.spaceShipModel = (SpaceShipView) model;
        this.spaceShipModel.registerObserver(this);
        this.react();
    }

    /**
     * Reacts to changes in the {@code SpaceShipView} model by updating the user interface.
     * <p>
     * This method is invoked when the model notifies its observers of a state change.
     * It begins by clearing the {@code shipGrid} of all existing components. Subsequently, it iterates
     * through the grid cells, retrieving the corresponding {@code ComponentView} from the
     * {@code spaceShipModel}. For each non-null component, its graphical node is configured
     * to expand and fill the cell (by setting the Hrow, Vrow, setFillWidth, and
     * setFillHeight properties) and is centered within it. The node is then added to the
     * {@code shipGrid}.
     * <p>
     * Finally, the method updates the {@code reserveLostGrid} with the last two components
     * from the model's reserved card stack, ensuring that the visual representation
     * of the ship and its components remains synchronized with the model's data.
     */
    @Override
    public void react() {
        Platform.runLater(() -> {
            try {
                shipGrid.getChildren().clear();

                int rowOffset = SpaceShipView.ROW_OFFSET;
                int colOffset = spaceShipModel.getLevel() == LevelView.SECOND ? SpaceShipView.COL_OFFSET : SpaceShipView.COL_OFFSET + 1;

                for (int i = 0; i < GRID_COLS; i++) {
                    for (int j = 0; j < GRID_ROWS; j++) {
                        ComponentView component = spaceShipModel.getComponent(j + rowOffset, i + colOffset);
                        if (component != null) {
                            Node node = Nodes.of(component).getValue0();
                            if (node.getParent() != null) {
                                ((Pane) node.getParent()).getChildren().remove(node);
                            }
                            GridPane.setHgrow(node, Priority.ALWAYS);
                            GridPane.setVgrow(node, Priority.ALWAYS);
                            GridPane.setFillWidth(node, true);
                            GridPane.setFillHeight(node, true);
                            GridPane.setHalignment(node, HPos.CENTER);
                            GridPane.setValignment(node, VPos.CENTER);

                            shipGrid.add(node, i, j);
                        }
                    }
                }

                aside = settle(aside, new ArrayList<>(spaceShipModel.getDiscardReservedPile().getReserved()));
                reserveLostGrid.getChildren().clear();
                for (int box = 0; box < BOXES; box++) {
                    if (aside.get(box) == null) {
                        continue;
                    }
                    Node node = Nodes.of(aside.get(box)).getValue0();
                    if (node.getParent() != null) {
                        ((Pane) node.getParent()).getChildren().remove(node);
                    }
                    reserveLostGrid.add(node, box, 0);
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("SpaceShipController.react() failed: " + e, true);
            }
        });
    }

    /**
     * Which tile goes in which box. Whatever is in one stays there, however many come and go in the
     * other: they used to be laid out again from the first, and moved over under the player's hand.
     *
     * @param before what is in each box now, nothing where it is empty
     * @param pile   the tiles put aside, or lost, the last one last: there is room for the last two
     * @return what is in each box after
     */
    static List<ComponentView> settle(List<ComponentView> before, List<ComponentView> pile) {
        List<ComponentView> last = pile.stream().filter(Objects::nonNull).skip(Math.max(0, pile.stream().filter(Objects::nonNull).count() - BOXES)).toList();
        List<ComponentView> after = new ArrayList<>(before);
        after.replaceAll(tile -> last.contains(tile) ? tile : null);
        for (ComponentView tile : last) {
            if (!after.contains(tile)) {
                after.set(after.indexOf(null), tile);
            }
        }
        return after;
    }

    /**
     * Returns a list of controllers for all components currently present in the spaceship grid.
     * <p>
     * Iterates through the 2D array of {@link ComponentView} objects representing the spaceship,
     * collects their associated {@link ComponentController} instances, and returns them as a list.
     *
     * @return a list of {@link ComponentController} for the components in the ship grid
     */
    public List<ComponentController> getShipComponentControllers() {
        List<ComponentController> controllers = new ArrayList<>();
        for (ComponentView[] row : spaceShipModel.getSpaceShip()) {
            for (ComponentView component : row) {
                if (component != null) {
                    controllers.add(Nodes.of(component).getValue1());
                }
            }
        }
        return controllers;
    }

    /**
     * Returns a list of controllers for the reserved components in the spaceship.
     * <p>
     * Iterates over the reserved components in the discard pile and collects their
     * associated {@link ComponentController} instances.
     *
     * @return a list of {@link ComponentController} for the reserved components
     */
    public List<ComponentController> getReservedComponentControllers() {
        List<ComponentController> controllers = new ArrayList<>();
        for (ComponentView component : spaceShipModel.getDiscardReservedPile().getReserved()) {
            if (component != null) {
                controllers.add(Nodes.of(component).getValue1());
            }
        }
        return controllers;
    }

    /**
     * Where a cell of the ship is on screen, empty or not. A tile that has just been destroyed has
     * no node any more, but the place it was blown off still has a position.
     *
     * @param row the row, as the model numbers it
     * @param col the column, as the model numbers it
     * @return the cell's bounds in the scene
     */
    public Bounds cellBounds(int row, int col) {
        Point2D at = place(row, col);
        double w = shipGrid.getWidth() / GRID_COLS;
        double h = shipGrid.getHeight() / GRID_ROWS;
        return shipGrid.localToScene(new BoundingBox(at.getX() * w, at.getY() * h, w, h));
    }

    /** The column and the row that cell of the model is drawn at. */
    public Point2D place(int row, int col) {
        return new Point2D(col - SpaceShipView.COL_OFFSET - firstCol(), row - SpaceShipView.ROW_OFFSET);
    }

    /** The column and the row a part of the ship is drawn at, if it is on the ship. */
    public Optional<Point2D> place(ComponentView part) {
        return Optional.ofNullable(places().get(part));
    }

    /** The middle of the column or the row something from that side comes along, as the ship is drawn. */
    public double lane(HitDirectionView side, int line) {
        boolean upright = side == HitDirectionView.NORTH || side == HitDirectionView.SOUTH;
        return 0.5 + (upright ? place(0, line).getX() : place(line, 0).getY());
    }

    /** The end of a cannon's barrels, in the scene. */
    public Point2D muzzle(ComponentView cannon) {
        Node tile = Nodes.of(cannon).getValue0();
        Bounds where = tile.getLayoutBounds();
        double turned = Math.toRadians(90 * cannon.getClockWise()), reach = where.getHeight() * 0.38;
        return tile.localToScene(where.getCenterX() + Math.sin(turned) * reach, where.getCenterY() - Math.cos(turned) * reach);
    }

    /** A part of the ship as it looks now, with whatever is on it. */
    public Image picture(ComponentView part) {
        Node tile = Nodes.of(part).getValue0();
        Bounds where = tile.localToParent(tile.getLayoutBounds());
        // Twice what it measures on paper is as much as any screen shows of it.
        SnapshotParameters twice = new SnapshotParameters();
        twice.setFill(Color.TRANSPARENT);
        twice.setTransform(new Scale(2, 2));
        twice.setViewport(new Rectangle2D(where.getMinX() * 2, where.getMinY() * 2, where.getWidth() * 2, where.getHeight() * 2));
        return tile.snapshot(twice, null);
    }

    /** The model keeps only the part of the grid a ship can use, and a small ship does not use the first column of it. */
    private int firstCol() {
        return spaceShipModel.getLevel() == LevelView.SECOND ? 0 : 1;
    }

    /** The column and the row every part of the ship is drawn at. */
    private Map<ComponentView, Point2D> places() {
        Map<ComponentView, Point2D> places = new IdentityHashMap<>();
        ComponentView[][] tiles = spaceShipModel.getSpaceShip();
        for (int row = 0; row < tiles.length; row++) {
            for (int col = 0; col < tiles[row].length; col++) {
                if (tiles[row][col] != null && tiles[row][col].getType() != ComponentTypeView.GENERIC) {
                    places.put(tiles[row][col], new Point2D(col - firstCol(), row));
                }
            }
        }
        return places;
    }

    /** The columns and the rows the ship takes up. */
    public Rectangle2D hull() {
        return around(places().values());
    }

    private static Rectangle2D around(Collection<Point2D> places) {
        double minX = GRID_COLS, minY = GRID_ROWS, maxX = 0, maxY = 0;
        for (Point2D at : places) {
            minX = Math.min(minX, at.getX());
            maxX = Math.max(maxX, at.getX() + 1);
            minY = Math.min(minY, at.getY());
            maxY = Math.max(maxY, at.getY() + 1);
        }
        return new Rectangle2D(minX, minY, Math.max(0, maxX - minX), Math.max(0, maxY - minY));
    }

    /**
     * Returns the GridPane used for displaying reserved and lost components.
     *
     * @return the reserveLostGrid GridPane
     */
    public GridPane getReserveLostGrid() {
        return reserveLostGrid;
    }

    /**
     * Switches modules on, and off all those not named.
     *
     * @param wanted how strongly each should run, from nothing to one
     * @return what they run on, to let it go
     */
    public ShipPower power(Map<ComponentView, Double> wanted) {
        Map<ComponentView, Point2D> places = places();
        power.want(wanted, places, around(places.values()));
        return power;
    }

    /** What is flying at the ship. */
    public Incoming incoming() {
        return incoming;
    }

    /** What is running aboard. */
    public ShipPower currentPower() {
        return power;
    }
}
