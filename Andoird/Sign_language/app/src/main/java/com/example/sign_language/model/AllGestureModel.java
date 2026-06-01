package com.example.sign_language.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.PropertyName;

import java.util.List;
import java.util.Objects;

public class AllGestureModel {

    @DocumentId
    private String gestureId;

    private String nameKy;
    private String nameRu;

    private String categoryKy;
    private String categoryRu;

    private String video;

    private List<String> languages;

    public AllGestureModel() {}


    @PropertyName("name_ky")
    public String getNameKy() {
        return nameKy;
    }

    @PropertyName("name_ky")
    public void setNameKy(String nameKy) {
        this.nameKy = nameKy;
    }

    @PropertyName("name_ru")
    public String getNameRu() {
        return nameRu;
    }

    @PropertyName("name_ru")
    public void setNameRu(String nameRu) {
        this.nameRu = nameRu;
    }

    @PropertyName("category_ky")
    public String getCategoryKy() {
        return categoryKy;
    }

    @PropertyName("category_ky")
    public void setCategoryKy(String categoryKy) {
        this.categoryKy = categoryKy;
    }

    @PropertyName("category_ru")
    public String getCategoryRu() {
        return categoryRu;
    }

    @PropertyName("category_ru")
    public void setCategoryRu(String categoryRu) {
        this.categoryRu = categoryRu;
    }

    public void setGestureId(String gestureId) {
        this.gestureId = gestureId;
    }

    public void setVideo(String video) {
        this.video = video;
    }

    public void setLanguages(List<String> languages) {
        this.languages = languages;
    }

    public String getGestureId() {
        return gestureId != null ? gestureId : "";
    }

    public String getVideo() {
        return video != null ? video : "";
    }

    public List<String> getLanguages() {
        return languages;
    }

    public String getName(String lang) {
        if ("ru".equals(lang)) {
            return nameRu != null ? nameRu : "";
        } else {
            return nameKy != null ? nameKy : "";
        }
    }

    public String getCategory(String lang) {
        if ("ru".equals(lang)) {
            return categoryRu != null ? categoryRu : "";
        } else {
            return categoryKy != null ? categoryKy : "";
        }
    }

    public String getNameSafe(String lang) {
        String name = getName(lang);

        if (!name.isEmpty()) return name;

        return "ru".equals(lang)
                ? (nameKy != null ? nameKy : "")
                : (nameRu != null ? nameRu : "");
    }

    public String getCategorySafe(String lang) {
        String category = getCategory(lang);

        if (!category.isEmpty()) return category;

        return "ru".equals(lang)
                ? (categoryKy != null ? categoryKy : "")
                : (categoryRu != null ? categoryRu : "");
    }

    public boolean isAvailableForLanguage(String lang) {

        if (languages == null || languages.isEmpty()) {
            return !getNameSafe(lang).isEmpty();
        }

        return languages.contains(lang) && !getNameSafe(lang).isEmpty();
    }

    public boolean matchesQuery(String query, String lang, boolean searchByName) {
        if (query == null) return false;

        String lower = query.toLowerCase();

        if (searchByName) {
            return getNameSafe(lang).toLowerCase().contains(lower);
        } else {
            return getCategorySafe(lang).toLowerCase().contains(lower);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AllGestureModel)) return false;
        AllGestureModel that = (AllGestureModel) o;
        return Objects.equals(gestureId, that.gestureId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(gestureId);
    }

    @NonNull
    @Override
    public String toString() {
        return "Gesture{" +
                "id='" + gestureId + '\'' +
                ", nameKy='" + nameKy + '\'' +
                ", nameRu='" + nameRu + '\'' +
                ", categoryKy='" + categoryKy + '\'' +
                ", categoryRu='" + categoryRu + '\'' +
                '}';
    }
}