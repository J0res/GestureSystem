package com.example.sign_language.adapter;

import java.util.ArrayList;

public class GestureDataSingleton {
    private static GestureDataSingleton instance;
    private ArrayList<String> names;
    private ArrayList<String> videos;

    private GestureDataSingleton(){
        names = new ArrayList<>();
        videos = new ArrayList<>();
    }

    public static GestureDataSingleton getInstance(){
        if(instance == null){
            instance = new GestureDataSingleton();
        }
        return instance;
    }

    public ArrayList<String> getNames(){
        return names;
    }

    public ArrayList<String> getVideos(){
        return videos;
    }

    public void setGesture(ArrayList<String> names, ArrayList<String> videos){
        this.names.clear();
        this.names.addAll(names);
        this.videos.clear();
        this.videos.addAll(videos);
    }
}
