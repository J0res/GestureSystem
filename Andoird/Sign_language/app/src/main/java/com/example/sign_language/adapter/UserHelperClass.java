package com.example.sign_language.adapter;

import java.util.HashMap;
import java.util.Map;

public class UserHelperClass {

    private String userId;
    private String name;
    private String username;
    private String email;
    private String phoneNo;

    private int level;
    private Map<String, TopicProgress> topicScores;

    public UserHelperClass() {
        topicScores = new HashMap<>();
    }

    public UserHelperClass(String userId,
                           String name,
                           String username,
                           String email,
                           String phoneNo,
                           int level) {

        this.userId = userId;
        this.name = name;
        this.username = username;
        this.email = email;
        this.phoneNo = phoneNo;
        this.level = level;

        this.topicScores = new HashMap<>();
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public String getUsername() {
        return username != null ? username : "";
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public String getPhoneNo() {
        return phoneNo != null ? phoneNo : "";
    }

    public int getLevel() {
        return level;
    }

    public Map<String, TopicProgress> getTopicScores() {
        if (topicScores == null) {
            topicScores = new HashMap<>();
        }
        return topicScores;
    }

    public void setTopicScores(Map<String, TopicProgress> topicScores) {
        this.topicScores = topicScores != null ? topicScores : new HashMap<>();
    }

    public void updateTopicScore(String topic, int score) {

        if (topic == null || topic.isEmpty()) return;

        Map<String, TopicProgress> scores = getTopicScores();

        if (!scores.containsKey(topic)) {
            scores.put(topic, new TopicProgress(score));
        } else {
            scores.get(topic).update(score);
        }
    }

    public TopicProgress getTopicProgress(String topic) {
        return getTopicScores().get(topic);
    }
}