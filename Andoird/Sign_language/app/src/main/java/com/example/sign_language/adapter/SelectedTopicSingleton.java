package com.example.sign_language.adapter;

public class SelectedTopicSingleton {
    private static SelectedTopicSingleton instance;
    private String selectedTopic;

    private SelectedTopicSingleton() {}

    public static SelectedTopicSingleton getInstance () {
        if (instance == null) {
            instance = new SelectedTopicSingleton();
        }
        return instance;
    }

    public String getSelectedTopic(){
        return selectedTopic;
    }

    public void setSelectedTopic(String selectedTopic){
        this.selectedTopic = selectedTopic;
    }
}
