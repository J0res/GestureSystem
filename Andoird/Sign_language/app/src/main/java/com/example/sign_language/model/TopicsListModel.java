package com.example.sign_language.model;

import com.google.firebase.firestore.DocumentId;

public class TopicsListModel {

    @DocumentId
    private String topicsId;

    private String title;
    private String image;
    private String selection;
    private String position;

    private Long requiredLevel;

    public TopicsListModel() {
        //
    }

    public TopicsListModel(String topicsId,
                           String title,
                           String image,
                           String selection,
                           String position,
                           Long requiredLevel) {
        this.topicsId = topicsId;
        this.title = title;
        this.image = image;
        this.selection = selection;
        this.position = position;
        this.requiredLevel = requiredLevel;
    }

    public String getTopicsId() {
        return topicsId != null ? topicsId : "";
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public String getImage() {
        return image != null ? image : "";
    }

    public String getSelection() {
        return selection != null ? selection : "";
    }

    public String getPosition() {
        return position != null ? position : "0";
    }

    public int getRequiredLevel() {
        return requiredLevel != null ? requiredLevel.intValue() : 1;
    }

    public void setTopicsId(String topicsId) {
        this.topicsId = topicsId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public void setSelection(String selection) {
        this.selection = selection;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public void setRequiredLevel(Long requiredLevel) {
        this.requiredLevel = requiredLevel;
    }

    public int getPositionAsInt() {
        try {
            return Integer.parseInt(position);
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    public boolean isLocked(int userLevel) {
        return requiredLevel > userLevel;
    }
}