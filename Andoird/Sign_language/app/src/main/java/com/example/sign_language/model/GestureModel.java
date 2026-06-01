package com.example.sign_language.model;
import com.google.firebase.firestore.DocumentId;

import java.util.ArrayList;
import java.util.List;

public class GestureModel {

    @DocumentId
    private String gestureId;

    private String name_ru;
    private String name_ky;

    private String category_ru;
    private String category_ky;

    private String video;
    private int order;

    private List<String> languages;

    public GestureModel() {}

    public String getGestureId() {
        return gestureId;
    }

    public String getVideo() {
        return video != null ? video : "";
    }

    public int getOrder() {
        return order;
    }

    public String getName_ru() { return name_ru != null ? name_ru : ""; }
    public String getName_ky() { return name_ky != null ? name_ky : ""; }

    public List<String> getLanguages() {
        return languages != null ? languages : new ArrayList<>();
    }

    public String getName(String lang) {

        if ("ru".equals(lang)) {
            return (name_ru != null && !name_ru.isEmpty())
                    ? name_ru
                    : fallbackName();
        } else {
            return (name_ky != null && !name_ky.isEmpty())
                    ? name_ky
                    : fallbackName();
        }
    }

    public String getCategory(String lang) {

        if ("ru".equals(lang)) {
            return (category_ru != null && !category_ru.isEmpty())
                    ? category_ru
                    : fallbackCategory();
        } else {
            return (category_ky != null && !category_ky.isEmpty())
                    ? category_ky
                    : fallbackCategory();
        }
    }

    private String fallbackName() {
        if (name_ru != null && !name_ru.isEmpty()) return name_ru;
        if (name_ky != null && !name_ky.isEmpty()) return name_ky;
        return "";
    }

    private String fallbackCategory() {
        if (category_ru != null && !category_ru.isEmpty()) return category_ru;
        if (category_ky != null && !category_ky.isEmpty()) return category_ky;
        return "";
    }

    public boolean isAvailableForLanguage(String lang) {
        return languages != null && languages.contains(lang);
    }

    public boolean matchesQuery(String query, String lang) {
        if (query == null) return false;

        String lower = query.toLowerCase();

        return getName(lang).toLowerCase().contains(lower) ||
                getCategory(lang).toLowerCase().contains(lower);
    }

    public void setGestureId(String gestureId) {
        this.gestureId = gestureId;
    }

    public void setName_ru(String name_ru) {
        this.name_ru = name_ru;
    }

    public void setName_ky(String name_ky) {
        this.name_ky = name_ky;
    }

    public void setCategory_ru(String category_ru) {
        this.category_ru = category_ru;
    }

    public void setCategory_ky(String category_ky) {
        this.category_ky = category_ky;
    }

    public void setVideo(String video) {
        this.video = video;
    }

    public void setOrder(int order) {
        this.order = order;
    }

    public void setLanguages(List<String> languages) {
        this.languages = languages;
    }
}