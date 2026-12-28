package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.timer.TimerView;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * The hourglass of the building phase: it shows a {@link TimerView}, and counts down by itself
 * between one message and the next.
 */
public class TimerCountdownController implements MiniModelObserver, Initializable {
    /** When the countdown starts drawing attention to itself. */
    private static final int LAST_SECONDS = 10;

    /** How tall the hourglass is, in the room it has. */
    private static final double GLASS = 86;

    @FXML private StackPane parent;
    @FXML private StackPane glass;
    @FXML private Label labelTimer;

    /** A light for each time the hourglass can be turned. */
    @FXML private HBox flips;

    private final Hourglass hourglass = new Hourglass(GLASS);

    private Timeline timeline;
    private int remainingSeconds;

    /** Breathes once time is nearly up; see {@link #LAST_SECONDS}. */
    private ScaleTransition pulse;

    /** The last second that was beeped, so a catch-up redraw cannot beep it twice. */
    private int beeped = -1;

    private TimerView timerView;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        glass.getChildren().add(hourglass);
    }

    /**
     * Begins a countdown for the specified number of seconds.
     *
     * @param seconds how many are left
     */
    private void start(int seconds) {
        if (seconds <= 0) {
            // Nothing left to count: say so rather than counting down from below zero.
            onFinished();
            return;
        }
        parent.setVisible(true);
        if (timeline != null) {
            timeline.stop();
        }
        // A fresh countdown starts calm, whatever the last one ended like.
        calm();
        beeped = -1;

        remainingSeconds = seconds;
        hourglass.run(seconds);
        showFlips();
        showSeconds();

        timeline = new Timeline(new KeyFrame(Duration.seconds(1), _ -> {
            remainingSeconds--;
            showSeconds();
            if (remainingSeconds <= 0) {
                timeline.stop();
                onFinished();
            }
        }));
        timeline.setCycleCount(seconds);
        timeline.play();
    }

    private void showSeconds() {
        labelTimer.setText(String.valueOf(remainingSeconds));
        if (remainingSeconds > LAST_SECONDS) {
            return;
        }
        if (!labelTimer.getStyleClass().contains("gt-countdown-urgent")) {
            labelTimer.getStyleClass().add("gt-countdown-urgent");
        }
        if (remainingSeconds != beeped) {
            beeped = remainingSeconds;
            Sounds.play(Sound.TIMER_URGENT);
        }
        if (pulse == null) {
            pulse = Animations.pulse(labelTimer);
            pulse.play();
        }
    }

    private void showFlips() {
        flips.getChildren().clear();
        for (int i = 0; i < timerView.getTotalFlips(); i++) {
            Region light = new Region();
            light.getStyleClass().add(i < timerView.getNumberOfFlips() ? "gt-light-on" : "gt-light");
            flips.getChildren().add(light);
        }
    }

    /** Leaves the seconds at their own size and colour. */
    private void calm() {
        if (pulse != null) {
            pulse.stop();
            labelTimer.setScaleX(1);
            labelTimer.setScaleY(1);
            pulse = null;
        }
        labelTimer.getStyleClass().remove("gt-countdown-urgent");
    }

    private void onFinished() {
        calm();
        hourglass.runOut();
        showFlips();
        labelTimer.setText("0");
        if (timerView.getNumberOfFlips() == 3) {
            parent.setVisible(false);
        }
    }

    public void setModel(TimerView timerView) {
        this.timerView = timerView;
        this.timerView.registerObserver(this);
        // Catch up with a timer that is already running. The first flip of a building phase is
        // announced before this screen has drawn itself, so the notification that starts the
        // countdown arrived when nothing was listening yet.
        react();
    }

    @Override
    public void react() {
        if (timerView.isRunning()) {
            Platform.runLater(() -> start(timerView.getSecondsRemaining()));
        }
    }
}
