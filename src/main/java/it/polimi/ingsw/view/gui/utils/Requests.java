package it.polimi.ingsw.view.gui.utils;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.event.Requester;
import it.polimi.ingsw.event.game.serverToClient.status.Pota;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.controllers.misc.MessageController;
import javafx.application.Platform;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Sends a request to the server without freezing the window.
 * <p>
 * {@code Requester.request()} waits for the reply on the calling thread. Every click handler
 * called it directly, so the interface stopped answering until the server came back — forty-nine
 * places, four of them twice over in one click. Nothing drawn on top of that could feel alive.
 * <p>
 * Requests go out on one background thread, which keeps them in the order they were made: in a
 * turn-based game, a rotate that overtakes the place that follows it is a desync. The reply comes
 * back on the JavaFX thread, so callers touch the scene the same way they always did.
 *
 * @author Daniele Toniolo
 */
public final class Requests {
    /** What a failed request answers with. */
    private static final String ERROR_CODE = "POTA";

    private static final ExecutorService SENDER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gui-requests");
        thread.setDaemon(true);
        return thread;
    });

    private Requests() {
    }

    /**
     * Sends a request and reports a failure to the player.
     *
     * @param requester the requester for this kind of event
     * @param request   the request itself, built on the calling thread
     * @param <S>       the kind of event being sent
     */
    /**
     * Sends a request and reports a failure to the player.
     *
     * @param call the request to make, off the interface thread
     */
    public static void send(Supplier<StatusEvent> call) {
        send(call, () -> { });
    }

    public static <S extends Event> void send(Requester<S> requester, S request) {
        send(requester, request, () -> { });
    }

    /**
     * Sends a request, then runs {@code onSuccess} on the JavaFX thread if the server agreed.
     * <p>
     * The request is built by the caller and handed over whole, rather than made inside a
     * lambda: that keeps callers free to use the local variables they already had, which a
     * lambda would require to be effectively final.
     *
     * @param requester the requester for this kind of event
     * @param request   the request itself, built on the calling thread
     * @param onSuccess what to do once the server has agreed
     * @param <S>       the kind of event being sent
     */
    public static <S extends Event> void send(Requester<S> requester, S request, Runnable onSuccess) {
        send(() -> requester.request(request), onSuccess);
    }

    /**
     * Sends a request, then runs {@code onSuccess} on the JavaFX thread if the server agreed.
     * A refusal is shown to the player and {@code onSuccess} does not run.
     *
     * @param call      the request to make, off the interface thread
     * @param onSuccess what to do once the server has agreed
     */
    /**
     * Sends a request and hands a refusal to {@code onFailure} instead of just showing it.
     * <p>
     * Some screens do more on a refusal than say so — they put their buttons back and redraw —
     * so they need the reply rather than the default message.
     *
     * @param call      the request to make, off the interface thread
     * @param onSuccess what to do once the server has agreed
     * @param onFailure what to do when it refuses; it is given the reply
     */
    public static void send(Supplier<StatusEvent> call, Runnable onSuccess, Consumer<StatusEvent> onFailure) {
        SENDER.submit(() -> {
            StatusEvent status;
            try {
                status = call.get();
            } catch (Throwable t) {
                Logger.getInstance().logError("Request failed: " + t, true);
                Platform.runLater(() -> MessageController.showErrorMessage(I18n.get("net.unreachable")));
                return;
            }
            Platform.runLater(() -> {
                if (status != null && ERROR_CODE.equals(status.get())) {
                    onFailure.accept(status);
                } else {
                    onSuccess.run();
                }
            });
        });
    }

    /**
     * Sends a request and hands a refusal to {@code onFailure}. Nothing happens when the server
     * agrees.
     *
     * @param call      the request to make, off the interface thread
     * @param onFailure what to do when it refuses; it is given the reply
     */
    public static void sendOrElse(Supplier<StatusEvent> call, Consumer<StatusEvent> onFailure) {
        send(call, () -> { }, onFailure);
    }

    public static void send(Supplier<StatusEvent> call, Runnable onSuccess) {
        SENDER.submit(() -> {
            StatusEvent status;
            try {
                status = call.get();
            } catch (Throwable t) {
                Logger.getInstance().logError("Request failed: " + t, true);
                Platform.runLater(() -> MessageController.showErrorMessage(I18n.get("net.unreachable")));
                return;
            }
            Platform.runLater(() -> {
                if (status != null && ERROR_CODE.equals(status.get())) {
                    MessageController.showErrorMessage(((Pota) status).errorMessage());
                } else {
                    onSuccess.run();
                }
            });
        });
    }
}
