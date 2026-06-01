package com.example.sign_language.viewmodel;

import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sign_language.R;
import com.example.sign_language.model.GestureModel;
import com.example.sign_language.repository.GesturesRepository;

import java.util.ArrayList;
import java.util.List;

public class GestureViewModel extends AndroidViewModel
        implements GesturesRepository.OnGestureLoad {

    private static final String TAG = "GestureViewModel";

    private final MutableLiveData<List<GestureModel>> gesturesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadingLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    private GesturesRepository repository;
    private String currentTopic = null;

    private String currentLang = "ky";

    public GestureViewModel(@NonNull Application application) {
        super(application);

        SharedPreferences prefs = application.getSharedPreferences("MyPrefs", Application.MODE_PRIVATE);
        currentLang = prefs.getString("isLanguage", "ky");
    }

    public LiveData<List<GestureModel>> getGestureMutableLiveData() {
        return gesturesLiveData;
    }

    public LiveData<Boolean> getLoading() {
        return loadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void loadGestures(String topic) {

        if (topic != null && topic.equals(currentTopic)
                && gesturesLiveData.getValue() != null) {
            return;
        }

        currentTopic = topic;

        loadingLiveData.setValue(true);
        errorLiveData.setValue(null);

        repository = new GesturesRepository(topic, this);
        repository.getGesture();
    }

    public void refresh() {
        if (currentTopic == null) return;

        loadingLiveData.setValue(true);
        repository = new GesturesRepository(currentTopic, this);
        repository.getGesture();
    }

    @Override
    public void onLoad(List<GestureModel> gestureModels) {

        loadingLiveData.setValue(false);

        if (gestureModels == null || gestureModels.isEmpty()) {
            errorLiveData.setValue(String.valueOf(R.string.no_gestures_found));
            gesturesLiveData.setValue(new ArrayList<>());
            return;
        }

        List<GestureModel> filteredList = new ArrayList<>();

        for (GestureModel model : gestureModels) {

            if (model == null) continue;

            if (!model.getLanguages().contains(currentLang)) {
                continue;
            }

            if (currentLang.equals("ru")) {
                model.setName_ru(model.getName_ru());
            } else {
                model.setName_ky(model.getName_ky());
            }

            filteredList.add(model);
        }

        gesturesLiveData.setValue(filteredList);
    }

    @Override
    public void onError(Exception e) {

        loadingLiveData.setValue(false);

        String message = (e != null) ? e.getMessage() : String.valueOf(R.string.download_error);

        errorLiveData.setValue(message);

        Log.e(TAG, "Firestore error: ", e);
    }
}