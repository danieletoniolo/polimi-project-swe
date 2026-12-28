package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.client.Online;
import it.polimi.ingsw.utils.I18n;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

/**
 * How whoever hosts brings in a friend from another network: a code to send, and the friend's
 * own to paste. One friend at a time, because a code is good for one.
 *
 * @author Daniele Toniolo
 */
public final class InviteDialog {
    private static final double WIDTH = 640;

    private final StackPane parent;
    private final StackPane overlay;
    private final CodeToSend invitation = new CodeToSend(I18n.get("online.sendInvite"));
    private final CodeToPaste reply = new CodeToPaste(I18n.get("online.pasteReply"), Online::isAnswer);
    private final Button letIn = new Button(I18n.get("online.letIn"));
    private final Label status = new Label();

    private InviteDialog(StackPane parent) {
        this.parent = parent;
        Label title = new Label(I18n.get("online.inviteTitle"));
        title.getStyleClass().add("gt-title-small");

        letIn.getStyleClass().add("gt-button-confirm");
        letIn.setOnAction(_ -> letIn());
        reply.onEnter(letIn::fire);
        Button close = new Button(I18n.get("common.close"));
        close.getStyleClass().add("gt-outline");
        HBox buttons = new HBox(16, close, letIn);
        buttons.setAlignment(Pos.CENTER);

        status.getStyleClass().add("gt-label-dim");
        status.setWrapText(true);

        // A click beside it does not put it away: the player is about to leave for a chat and
        // click their way back.
        overlay = Dialogs.show(parent, Dialogs.panel(WIDTH, title, invitation, reply, buttons, status), false);
        close.setOnAction(_ -> Dialogs.dismiss(parent, overlay));
        reply.watch(parent.getScene().getWindow());
        makeCode();
    }

    /**
     * Opens it over a screen.
     *
     * @param parent the screen's root
     */
    public static void show(StackPane parent) {
        new InviteDialog(parent);
    }

    private void makeCode() {
        invitation.clear();
        Thread.ofVirtual().name("gui-invite").start(() -> {
            try {
                String code = Online.invite();
                boolean enough = Online.reachesInternet(code);
                Platform.runLater(() -> invitation.show(code, enough));
            } catch (Online.Refusal e) {
                Platform.runLater(() -> {
                    invitation.none();
                    status.setText(e.getMessage());
                });
            }
        });
    }

    private void letIn() {
        busy(true);
        status.setText(I18n.get("online.looking"));
        String pasted = reply.text();
        Thread.ofVirtual().name("gui-admit").start(() -> {
            try {
                Online.admit(pasted);
                Platform.runLater(() -> {
                    Dialogs.dismiss(parent, overlay);
                    MessageController.showInfoMessage(I18n.get("online.letInDone"));
                });
            } catch (Online.Refusal e) {
                Platform.runLater(() -> refused(e));
            }
        });
    }

    private void refused(Online.Refusal refusal) {
        if (overlay.getScene() == null) {
            // Put away while it was still trying. The player wants to know all the same.
            MessageController.showErrorMessage(refusal.getMessage());
            return;
        }
        busy(false);
        status.setText(refusal.getMessage());
        if (refusal.spent()) {
            reply.clear();
            makeCode();
        }
    }

    private void busy(boolean looking) {
        reply.setDisable(looking);
        letIn.setDisable(looking);
    }
}
