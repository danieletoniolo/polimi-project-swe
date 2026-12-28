package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.spaceship.ManageCrewMember;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.gui.controllers.misc.OtherPlayerOverlay;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Highlight;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.crewmembers.CrewView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.javatuples.Pair;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Putting people on board: click a cabin, choose who lives in it.
 */
public class CrewController implements MiniModelObserver, Initializable {
    private static final double DIALOG_WIDTH = 720;

    /** What the server calls the things that can be done to a cabin, and to all the empty ones. */
    private static final int ADD = 0;
    private static final int REMOVE = 1;
    private static final int FILL = 2;

    /** Who can live in a cabin. The model knows a fourth kind, which only its drawings use. */
    private static final List<CrewView> KINDS = List.of(CrewView.HUMAN, CrewView.BROWALIEN, CrewView.PURPLEALIEN);

    @FXML private StackPane parent;
    @FXML private Group resizeGroup;
    @FXML private Pane hud;
    @FXML private HBox players;
    @FXML private StackPane ship;
    @FXML private VBox manifest;
    @FXML private StackPane board;
    @FXML private HBox lowerHBox;

    private final MiniModel mm = MiniModel.getInstance();

    private final Button fill = new Button(I18n.get("crew.fillEmpty"));
    private final Button ready = new Button(I18n.get("crew.confirmShip"));

    /**
     * The ship whose crew is in its place, and said so: there is only to wait. It outlives the screen,
     * which is made again when the language changes, and the next game has another ship.
     */
    private static SpaceShipView confirmed;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        Backdrop.apply(parent, Backdrop.DOCK);
        Scaling.attach(parent, resizeGroup);

        for (PlayerDataView player : mm.getOtherPlayers()) {
            players.getChildren().add(PlayerPlate.small(player,
                    () -> OtherPlayerOverlay.show(parent, hud, player, overlay -> Dialogs.dismiss(parent, overlay))));
        }

        // Humans go nearly everywhere: whoever wants an alien places that one, and this does the rest.
        fill.getStyleClass().add("gt-button");
        fill.setOnAction(_ -> manage(FILL, CrewView.HUMAN, -1));

        ready.getStyleClass().add("gt-button-confirm");
        SpaceShipView mine = mm.getClientPlayer().getShip();
        ready.setOnMouseClicked(_ -> Requests.send(
                () -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                () -> {
                    confirmed = mine;
                    MessageController.showInfoMessage(I18n.get("crew.waitingOthers"));
                    react();
                }));
        ActionBar.fill(lowerHBox, List.of(fill, ready));
    }

    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            try {
                boolean done = confirmed == mm.getClientPlayer().getShip();
                ready.setDisable(done);
                fill.setDisable(done || mm.getClientPlayer().getShip().getMapCabins().values().stream()
                        .noneMatch(cabin -> cabin.getCrewNumber() == 0));
                for (ComponentView[] row : mm.getClientPlayer().getShip().getSpaceShip()) {
                    for (ComponentView component : row) {
                        if (component == null) {
                            continue;
                        }
                        Node node = Nodes.of(component).getValue0();
                        if (component instanceof CabinView cabin && !done) {
                            // An empty one is still waiting for somebody; a full one can wait.
                            node.setEffect(Highlight.glow(cabin.getCrewNumber() == 0 ? Color.web("#FECD0A") : Color.web("#5B8CFF")));
                            node.setOnMouseClicked(_ -> choose(cabin));
                        } else {
                            node.setEffect(null);
                            node.setOnMouseClicked(null);
                        }
                    }
                }

                Pair<Node, SpaceShipController> mine = Nodes.of(mm.getClientPlayer().getShip());
                ship.getChildren().setAll(mine.getValue0());
                board.getChildren().setAll(Nodes.of(mm.getBoardView()).getValue0());

                manifest.getChildren().clear();
                for (CrewView type : KINDS) {
                    manifest.getChildren().add(entry(type));
                }
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("CrewController.react() failed: " + e, true);
            }
        });
    }

    /** One line of the list of who is on board. */
    private HBox entry(CrewView type) {
        int aboard = mm.getClientPlayer().getShip().getMapCabins().values().stream()
                .filter(cabin -> cabin.getCrewNumber() > 0 && cabin.getCrewType() == type)
                .mapToInt(CabinView::getCrewNumber).sum();

        Label name = new Label(name(type));
        name.getStyleClass().add("gt-heading");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        Label count = new Label(String.valueOf(aboard));
        count.getStyleClass().add("gt-count");

        HBox entry = new HBox(16, portrait(type, 58), name, gap, count);
        entry.setAlignment(Pos.CENTER_LEFT);
        entry.setOpacity(aboard == 0 ? 0.45 : 1);
        return entry;
    }

    /** Asks who goes in a cabin; or, when somebody is in it already, whether they are to leave. */
    private void choose(CabinView cabin) {
        boolean empty = cabin.getCrewNumber() == 0;
        Label title = new Label(I18n.get(empty ? "crew.addMember" : "crew.removeMembers"));
        title.getStyleClass().add("gt-title-small");
        HBox choices = new HBox(18);
        choices.setAlignment(Pos.CENTER);
        Button cancel = new Button(I18n.get("common.cancel"));
        cancel.getStyleClass().add("gt-outline");

        StackPane overlay = Dialogs.show(parent, Dialogs.panel(DIALOG_WIDTH, title, choices, cancel), true);
        cancel.setOnAction(_ -> Dialogs.dismiss(parent, overlay));

        // A cabin holds one kind of crew, so a full one can only be emptied.
        for (CrewView type : empty ? KINDS : List.of(cabin.getCrewType())) {
            Button choice = new Button(name(type), portrait(type, 96));
            choice.setContentDisplay(ContentDisplay.TOP);
            choice.setGraphicTextGap(8);
            choice.setPrefSize(192, 172);
            choice.getStyleClass().add(empty ? "gt-button" : "gt-button-danger");
            choice.setOnAction(_ -> {
                Dialogs.dismiss(parent, overlay);
                manage(empty ? ADD : REMOVE, type, cabin.getID());
            });
            choices.getChildren().add(choice);
        }
    }

    private void manage(int mode, CrewView type, int cabin) {
        Requests.send(() -> ManageCrewMember.requester(Client.transceiver, new Object())
                .request(new ManageCrewMember(mm.getUserID(), mode, type.getValue(), cabin)));
    }

    private static String name(CrewView type) {
        return I18n.get(switch (type) {
            case HUMAN -> "crew.human";
            case BROWALIEN -> "crew.brownAlien";
            case PURPLEALIEN, UNCOLOREDALIEN -> "crew.purpleAlien";
        });
    }

    private static ImageView portrait(CrewView type, double size) {
        return PlayerPlate.icon(switch (type) {
            case HUMAN -> "/image/misc/human.png";
            case BROWALIEN -> "/image/misc/brownAlien.png";
            case PURPLEALIEN, UNCOLOREDALIEN -> "/image/misc/purpleAlien.png";
        }, size);
    }
}
