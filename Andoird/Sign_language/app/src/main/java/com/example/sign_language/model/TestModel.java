package com.example.sign_language.model;

public class TestModel {

    private String topic;
    private int bestScore;
    private int lastScore;
    private int attempts;

    public TestModel() {}

    public TestModel(String topic, int bestScore, int lastScore, int attempts) {
        this.topic = topic;
        this.bestScore = bestScore;
        this.lastScore = lastScore;
        this.attempts = attempts;
    }

    public String getTopic() {
        return topic != null ? topic : "";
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

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public void setBestScore(int bestScore) {
        this.bestScore = bestScore;
    }

    public void setLastScore(int lastScore) {
        this.lastScore = lastScore;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }
}