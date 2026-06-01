package com.example.sign_language.auxiliary;

import android.os.CountDownTimer;

import java.util.Locale;

public class QuizTimer {

    private CountDownTimer timer;

    private long timeLeftInMs;
    private final long startTimeInMs;

    private boolean timerRunning = false;

    private final TimerListener listener;

    public interface TimerListener {
        void onTick(long millisLeft);
        void onFinish();
    }

    public QuizTimer(long startTimeInMs, TimerListener listener) {
        this.startTimeInMs = startTimeInMs;
        this.timeLeftInMs = startTimeInMs;
        this.listener = listener;
    }

    public void start() {

        if (timerRunning) return;

        timer = new CountDownTimer(timeLeftInMs, 1000) {

            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMs = millisUntilFinished;

                if (listener != null) {
                    listener.onTick(timeLeftInMs);
                }
            }

            @Override
            public void onFinish() {
                timerRunning = false;
                timeLeftInMs = 0;

                if (listener != null) {
                    listener.onFinish();
                }
            }

        }.start();

        timerRunning = true;
    }

    public void pause() {
        if (timer != null) {
            timer.cancel();
            timerRunning = false;
        }
    }

    public void reset() {
        pause();
        timeLeftInMs = startTimeInMs;
    }

    public void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        timerRunning = false;
        timeLeftInMs = 0;
    }

    public boolean isRunning() {
        return timerRunning;
    }

    public long getTimeLeftInMs() {
        return timeLeftInMs;
    }

    public long getStartTimeInMs() {
        return startTimeInMs;
    }

    public String formatTime(long millis) {

        int seconds = (int) (millis / 1000);

        int minutes = seconds / 60;
        seconds = seconds % 60;

        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
    }
}