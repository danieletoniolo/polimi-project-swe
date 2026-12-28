package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.game.clientToServer.player.EndTurn;
import it.polimi.ingsw.event.game.clientToServer.player.PlaceMarker;
import it.polimi.ingsw.event.game.clientToServer.spaceship.ChooseFragment;
import it.polimi.ingsw.event.game.clientToServer.spaceship.DestroyComponents;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.misc.Dialogs;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import it.polimi.ingsw.view.gui.controllers.misc.OtherPlayerOverlay;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.gui.controllers.misc.StartPositions;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.utils.ActionBar;
import it.polimi.ingsw.view.gui.utils.Backdrop;
import it.polimi.ingsw.view.gui.utils.Highlight;
import it.polimi.ingsw.view.gui.utils.Requests;
import it.polimi.ingsw.view.gui.utils.Scaling;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.javatuples.Pair;

import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Putting right what was built wrong: the tiles that cannot stay glow red, and are clicked away.
 */
public class ValidationController implements MiniModelObserver, Initializable {
    /** Far enough apart to tell which piece is which, and no more of them than a ship can break into. */
    private static final List<Color> PIECES = List.of(
            Color.web("#FF4D4D"), Color.web("#4DFF88"), Color.web("#4DA6FF"), Color.web("#FFE14D"),
            Color.web("#FF9A3D"), Color.web("#C77DFF"), Color.web("#FF7AC6"), Color.web("#5CF2F2"));

    @FXML private StackPane parent;
    @FXML private Group resizeGroup;
    @FXML private Pane hud;
    @FXML private HBox players;
    @FXML private StackPane clientShip;
    @FXML private Label verdict;
    @FXML private Label hint;
    @FXML private StackPane board;
    @FXML private HBox lowerHBox;

    private final MiniModel mm = MiniModel.getInstance();

    /** The tiles picked to be thrown away, as the server counts rows and columns. */
    private final List<Pair<Integer, Integer>> componentsToDestroy = new ArrayList<>();

    private boolean placedMarker = true;
    private boolean found;

    /**
     * The ship said to be ready, with nothing left to put right: there is only to wait. It outlives
     * the screen, which is made again when the language changes.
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
    }

    @Override
    public void react() {
        GuiManager.redraw(this, () -> {
            try {
                // Tiles set aside during the building are on this screen too, and clicking them
                // must no longer pick them up.
                mm.getClientPlayer().getShip().getDiscardReservedPile().getReserved().forEach(this::rest);

                List<List<Pair<Integer, Integer>>> fragments = mm.getClientPlayer().getShip().getFragments();
                List<Button> bar = new ArrayList<>();
                if (fragments != null && fragments.size() > 1) {
                    askForPiece(fragments);
                } else {
                    askForTiles(bar);
                }

                boolean broken = fragments != null && fragments.size() > 1;
                boolean done = confirmed == mm.getClientPlayer().getShip()
                        && !broken && placedMarker && tiles().stream().noneMatch(ComponentView::getIsWrong);
                if (!done) {
                    confirmed = null;
                }
                if (done) {
                    hint.setText(I18n.get("crew.waitingOthers"));
                }
                Button confirm = new Button(I18n.get("validation.confirmChanges"));
                // One piece has to be chosen before there is anything to confirm.
                confirm.setDisable(broken || done);
                confirm.getStyleClass().add("gt-button-confirm");
                confirm.setOnMouseClicked(_ -> confirm());
                bar.add(confirm);
                ActionBar.fill(lowerHBox, bar);

                board.getChildren().setAll(Nodes.of(mm.getBoardView()).getValue0());
                Pair<Node, SpaceShipController> mine = Nodes.of(mm.getClientPlayer().getShip());
                clientShip.getChildren().setAll(mine.getValue0());
            } catch (Exception e) {
                // These wrap a whole react(): swallowing them made every
                // rendering failure invisible, including the ones worth fixing.
                Logger.getInstance().logError("ValidationController.react() failed: " + e, true);
            }
        });
    }

    /** The ship came apart: each piece in a colour, and the one clicked is the one that stays. */
    private void askForPiece(List<List<Pair<Integer, Integer>>> fragments) {
        verdict.setText(I18n.get("validation.broken"));
        hint.setText(I18n.get("tui.fragmentsPrompt"));
        tiles().forEach(this::rest);
        for (int i = 0; i < fragments.size(); i++) {
            int piece = i;
            for (Pair<Integer, Integer> at : fragments.get(i)) {
                Node node = Nodes.of(mm.getClientPlayer().getShip().getComponent(at.getValue0(), at.getValue1())).getValue0();
                node.setEffect(Highlight.glow(PIECES.get(i % PIECES.size())));
                node.setOnMouseClicked(_ -> Requests.send(
                        () -> ChooseFragment.requester(Client.transceiver, new Object()).request(new ChooseFragment(mm.getUserID(), piece)),
                        () -> tiles().forEach(this::rest),
                        this::error));
            }
        }
    }

    private void askForTiles(List<Button> bar) {
        long wrong = tiles().stream().filter(ComponentView::getIsWrong).count();
        found = mm.getBoardView().getLevel() == LevelView.LEARNING && wrong > 0;
        if (found) {
            placedMarker = false;
        }
        verdict.setText(I18n.get(wrong > 0 ? "validation.wrong" : "validation.sound"));
        hint.setText(I18n.get(wrong > 0 ? "validation.wrongHint" : "validation.soundHint"));

        // This runs again whenever anybody does anything, and what was picked so far stays picked.
        componentsToDestroy.retainAll(tiles().stream().map(ValidationController::place).toList());
        Button destroy = new Button(I18n.get("validation.destroy"));
        destroy.getStyleClass().add("gt-button-danger");
        destroy.setDisable(componentsToDestroy.isEmpty());
        destroy.setOnMouseClicked(_ -> {
            // The event keeps a reference to this list, and the next line empties it:
            // sending it as it was needs a copy now that the reply is awaited elsewhere.
            List<Pair<Integer, Integer>> chosen = new ArrayList<>(componentsToDestroy);
            componentsToDestroy.clear();
            Requests.send(
                    () -> DestroyComponents.requester(Client.transceiver, new Object()).request(new DestroyComponents(mm.getUserID(), chosen)),
                    this::react,
                    this::error);
        });

        Button marker = new Button(I18n.get("validation.placeMarker"));
        marker.getStyleClass().add("gt-button");
        marker.setDisable(placedMarker || wrong > 0);
        marker.setOnMouseClicked(_ -> StartPositions.ask(parent, this::placeMarkerAtPosition));

        for (ComponentView tile : tiles()) {
            rest(tile);
            // There is nothing to take off where there is nothing, nor from a ship that holds.
            if (wrong == 0 || tile.getType() == ComponentTypeView.GENERIC) {
                continue;
            }
            Node node = Nodes.of(tile).getValue0();
            if (tile.getIsWrong()) {
                node.setEffect(Highlight.glow(Color.RED));
            }
            // Clicked again it is let off: there used to be a button to let them all off at once.
            Pair<Integer, Integer> place = place(tile);
            node.setOpacity(componentsToDestroy.contains(place) ? 0.35 : 1);
            node.setOnMouseClicked(_ -> {
                if (!componentsToDestroy.remove(place)) {
                    componentsToDestroy.add(place);
                }
                node.setOpacity(componentsToDestroy.contains(place) ? 0.35 : 1);
                destroy.setDisable(componentsToDestroy.isEmpty());
            });
        }

        bar.add(destroy);
        // On the other flights the shuttle is launched while building, and not again.
        if (mm.getBoardView().getLevel() == LevelView.LEARNING) {
            bar.add(marker);
        }
    }

    private void confirm() {
        if (!placedMarker && !found) {
            MessageController.showErrorMessage(I18n.get("validation.needMarker"));
        } else {
            SpaceShipView mine = mm.getClientPlayer().getShip();
            Requests.send(
                    () -> EndTurn.requester(Client.transceiver, new Object()).request(new EndTurn(mm.getUserID())),
                    () -> {
                        confirmed = mine;
                        MessageController.showInfoMessage(I18n.get("validation.confirmed"));
                        react();
                    },
                    this::error);
        }
    }

    private void placeMarkerAtPosition(int position) {
        Requests.send(
                () -> PlaceMarker.requester(Client.transceiver, new Object()).request(new PlaceMarker(mm.getUserID(), position)),
                () -> {
                    placedMarker = true;
                    react();
                },
                this::error);
    }

    /** Where a tile is, counted from zero as the server does. */
    private static Pair<Integer, Integer> place(ComponentView tile) {
        return new Pair<>(tile.getRow() - 1, tile.getCol() - 1);
    }

    private List<ComponentView> tiles() {
        return Arrays.stream(mm.getClientPlayer().getShip().getSpaceShip()).flatMap(Arrays::stream).filter(Objects::nonNull).toList();
    }

    /** Back to being a tile and nothing else. */
    private void rest(ComponentView tile) {
        if (tile == null) {
            return;
        }
        Node node = Nodes.of(tile).getValue0();
        node.setEffect(null);
        node.setOpacity(1);
        node.setOnMouseClicked(null);
    }

    private void error(StatusEvent status) {
        MessageController.showErrorMessage(((Pota) status).errorMessage());
        react();
    }
}
