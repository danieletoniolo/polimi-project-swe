package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.miniModel.MiniModelObserver;
import it.polimi.ingsw.view.miniModel.timer.TimerView;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Arc;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import javafx.animation.Interpolator;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.scene.paint.Color;

/**
 * Controller for the countdown timer in the GUI.
 * Implements the observer pattern to react to changes in the TimerView model
 * and manages the visual representation and countdown logic of the timer.
 */
public class TimerCountdownController implements MiniModelObserver, Initializable {
    /**
     * The StackPane that serves as the parent container for the timer.
     */
    @FXML private StackPane parent;

    /**
     * The Group that contains the timer elements, including the arc and label.
     */
    @FXML private Group timerGroup;

    /**
     * The Arc that represents the progress of the timer.
     * It is used to visually indicate the remaining time.
     */
    @FXML private Arc arcProgress;

    /**
     * The Label that displays the remaining time in seconds.
     * It is updated every second during the countdown.
     */
    @FXML private Label labelTimer;

    /** Which flip of the hourglass this is, out of how many. */
    @FXML private Label labelFlips;

    /**
     * The Timeline that manages the countdown.
     * It updates the UI every second until the timer reaches zero.
     */
    private Timeline timeline;

    /**
     * The total number of seconds for the countdown.
     * It is set when the timer starts and used to calculate the remaining time.
     */
    private int totalSeconds;

    /**
     * The remaining seconds in the countdown.
     * It is decremented every second until it reaches zero.
     */
    private int remainingSeconds;

    /** Sweeps the arc between one second and the next, instead of jumping a whole step. */
    private Timeline arcSweep;

    /** Breathes once time is nearly up; see {@link #LAST_SECONDS}. */
    private ScaleTransition pulse;

    /** The last second that was beeped, so a catch-up redraw cannot beep it twice. */
    private int beeped = -1;

    /** When the countdown starts drawing attention to itself. */
    private static final int LAST_SECONDS = 10;

    /**
     * The TimerView model associated with this controller.
     * It is set via the setModel method after the FXML has been loaded.
     */
    private TimerView timerView;


    /**
     * The original width of the timer group.
     * This is used to calculate the scale factor when resizing.
     */
    private static double ORIGINAL_WIDTH;

    /**
     * The original height of the timer group.
     * This is used to calculate the scale factor when resizing.
     */
    private static double ORIGINAL_HEIGHT;

    /**
     * Initializes the controller by binding the scale and position of the timer group
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load the default values for the original width and height
        this.setDefaultValues();

        // Set the group to not be maneged by itself
        timerGroup.setManaged(false);

        // Set the initial posion and scale of the timer group
        updateTimerPositionAndScale();

        // Manual bind the width and height of the timer group to the parent StackPane
        parent.widthProperty().addListener((_, _, _) -> updateTimerPositionAndScale());

        parent.heightProperty().addListener((_, _, _) -> updateTimerPositionAndScale());
    }

    /**
     * Updates the position and scale of the timer group based on the parent StackPane dimensions.
     * This method calculates the scale factor and centers the timer group within the parent.
     */
    private void updateTimerPositionAndScale() {
        double scaleX = parent.getWidth() / ORIGINAL_WIDTH;
        double scaleY = parent.getHeight() / ORIGINAL_HEIGHT;
        double scale = Math.min(scaleX, scaleY);

        timerGroup.setScaleX(scale);
        timerGroup.setScaleY(scale);

        double centerX = (parent.getWidth() - ORIGINAL_WIDTH) / 2;
        double centerY = (parent.getHeight() - ORIGINAL_HEIGHT) / 2;

        timerGroup.setLayoutX(centerX);
        timerGroup.setLayoutY(centerY);
    }

    /**
     * Sets the default values for the original width and height of the timer.
     */
    private void setDefaultValues() {
        ORIGINAL_WIDTH = parent.getPrefWidth();
        ORIGINAL_HEIGHT = parent.getPrefHeight();
    }

    /**
     * Begins a countdown for the specified number of seconds.
     * @param seconds Total duration in seconds.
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
        stopPulse();

        this.totalSeconds = seconds;
        this.remainingSeconds = seconds;

        this.updateUI();

        timeline = new Timeline(new KeyFrame(Duration.seconds(1), _ -> {
            remainingSeconds--;
            updateUI();
            if (remainingSeconds <= 0) {
                timeline.stop();
                onFinished();
            }
        }));

        timeline.setCycleCount(seconds);
        timeline.play();
    }

    /**
     * Updates the arc length and label text.
     */
    private void updateUI() {
        labelTimer.setText(String.valueOf(remainingSeconds));

        if (timerView != null && timerView.getTotalFlips() > 0) {
            labelFlips.setText(timerView.getNumberOfFlips() + " / " + timerView.getTotalFlips());
        }

        // The ring shows what is left, and travels there over the second it represents. It used
        // to jump a whole step once a second, and to fill up rather than empty.
        double left = Math.max(0, (double) remainingSeconds / totalSeconds);
        if (arcSweep != null) {
            arcSweep.stop();
        }
        arcSweep = new Timeline(new KeyFrame(Duration.seconds(1),
                new KeyValue(arcProgress.lengthProperty(), -left * 360, Interpolator.LINEAR)));
        arcSweep.play();

        if (remainingSeconds <= LAST_SECONDS) {
            // Running out: the ring turns and the whole thing breathes.
            arcProgress.setStroke(Color.web("#C4241A"));
            if (!labelTimer.getStyleClass().contains("gt-countdown-urgent")) {
                labelTimer.getStyleClass().add("gt-countdown-urgent");
            }
            if (remainingSeconds != beeped) {
                beeped = remainingSeconds;
                Sounds.play(Sound.TIMER_URGENT);
            }
            if (pulse == null) {
                // Not timerGroup: its scale is the layout's, set by updateTimerPositionAndScale.
                // Animating the same property fought it, and stopping the pulse reset the scale
                // to 1 — which is why the timer stayed the wrong size for the whole next flip.
                pulse = Animations.pulse(labelTimer);
                pulse.play();
            }
        } else {
            stopPulse();
            beeped = -1;
            arcProgress.setStroke(Color.web("#FECD0A"));
            labelTimer.getStyleClass().remove("gt-countdown-urgent");
        }
    }

    /** Stops the pulse and leaves the timer at its own size. */
    private void stopPulse() {
        if (pulse != null) {
            pulse.stop();
            labelTimer.setScaleX(1);
            labelTimer.setScaleY(1);
            pulse = null;
        }
    }

    /**
     * Callback when the countdown finishes.
     */
    private void onFinished() {
        stopPulse();
        if (arcSweep != null) {
            arcSweep.stop();
        }
        // The ring is spent: leave it empty rather than wherever the last sweep stopped.
        arcProgress.setLength(0);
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
            Platform.runLater(() -> {
                int time = timerView.getSecondsRemaining();
                this.start(time);
            });
        }
    }
}