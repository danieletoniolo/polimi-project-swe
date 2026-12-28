package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.client.Online;
import it.polimi.ingsw.utils.I18n;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * How a friend on another network comes in: the invitation goes here, a code comes out to send
 * back, and then there is nothing to do but wait for the host to paste it.
 *
 * @author Daniele Toniolo
 */
public final class JoinDialog {
    private static final double WIDTH = 640;

    /** After this long, something has probably gone wrong at the other end, which only the host is told. */
    private static final Duration LONG = Duration.seconds(90);

    private final StackPane parent;
    private final Runnable entered;
    private final VBox panel;
    private final StackPane overlay;
    private final CodeToPaste invitation = new CodeToPaste(I18n.get("online.pasteInvite"), Online::isInvitation);
    private final Button next = new Button(I18n.get("online.next"));
    private final Button cancel = new Button(I18n.get("common.cancel"));
    private final Label status = new Label();

    /** The code being waited on, once there is one. */
    private Online.Answer answer;
    private boolean closed;

    private JoinDialog(StackPane parent, Runnable entered) {
        this.parent = parent;
        this.entered = entered;
        Label title = new Label(I18n.get("online.joinTitle"));
        title.getStyleClass().add("gt-title-small");

        next.getStyleClass().add("gt-button-confirm");
        next.setOnAction(_ -> next());
        invitation.onEnter(next::fire);
        cancel.getStyleClass().add("gt-outline");
        HBox buttons = new HBox(16, cancel, next);
        buttons.setAlignment(Pos.CENTER);

        status.getStyleClass().add("gt-label-dim");
        status.setWrapText(true);

        // Only the button puts it away: it is the way in, and a click beside it would close it.
        panel = Dialogs.panel(WIDTH, title, invitation, buttons, status);
        overlay = Dialogs.show(parent, panel, false);
        cancel.setOnAction(_ -> close());
        invitation.watch(parent.getScene().getWindow());
    }

    /**
     * Opens it over a screen.
     *
     * @param parent  the screen's root
     * @param entered run once the host's server has answered, on the interface thread
     */
    public static void show(StackPane parent, Runnable entered) {
        new JoinDialog(parent, entered);
    }

    private void close() {
        closed = true;
        if (answer != null) {
            answer.giveUp();
        }
        Dialogs.dismiss(parent, overlay);
    }

    private void next() {
        invitation.setDisable(true);
        next.setDisable(true);
        status.setText(I18n.get("online.making"));
        String pasted = invitation.text();
        Thread.ofVirtual().name("gui-answer").start(() -> {
            try {
                Online.Answer made = Online.answer(pasted);
                boolean enough = made.isEnough();
                Platform.runLater(() -> waitFor(made, enough));
            } catch (Online.Refusal e) {
                Platform.runLater(() -> {
                    invitation.setDisable(false);
                    next.setDisable(false);
                    status.setText(e.getMessage());
                });
            }
        });
    }

    private void waitFor(Online.Answer made, boolean enough) {
        if (closed) {
            made.giveUp();
            return;
        }
        answer = made;
        CodeToSend reply = new CodeToSend(I18n.get("online.sendReply"));
        reply.show(made.code(), enough);
        panel.getChildren().set(panel.getChildren().indexOf(invitation), reply);
        ((HBox) next.getParent()).getChildren().remove(next);
        status.setText(I18n.get("online.waiting"));
        PauseTransition late = new PauseTransition(LONG);
        late.setOnFinished(_ -> status.setText(I18n.get("online.waitingLong")));
        late.play();

        Thread.ofVirtual().name("gui-enter").start(() -> {
            try {
                made.enter();
                Platform.runLater(() -> {
                    late.stop();
                    entered.run();
                });
            } catch (Online.Refusal e) {
                Platform.runLater(() -> {
                    late.stop();
                    status.setText(e.getMessage());
                });
            }
        });
    }
}
