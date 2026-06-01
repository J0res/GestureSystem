package com.example.sign_language.adapter;

public class TopicProgress {

    private int bestScore;
    private int lastScore;
    private int attempts;
    private boolean levelRewarded;

    public TopicProgress() {}

    public TopicProgress(int score) {
        update(score);
    }

    public int getBestScore() {
        return bestScore;
    }

    public int getLastScore() {
        return lastScore;
    }

    public int getAttempts() {
        return attempts;
    }

    public boolean isLevelRewarded() {
        return levelRewarded;
    }

    public void setLevelRewarded(boolean levelRewarded) {
        this.levelRewarded = levelRewarded;
    }


    public void update(int score) {
        if (score < 0) score = 0;
        if (score > 100) score = 100;

        this.lastScore = score;

        if (attempts == 0) {
            this.bestScore = score;
        } else {
            this.bestScore = Math.max(this.bestScore, score);
        }

        this.attempts++;
    }
}