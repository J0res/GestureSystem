package com.example.sign_language.viewmodel;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.sign_language.model.TopicsListModel;
import com.example.sign_language.adapter.TopicProgress;
import com.example.sign_language.repository.TopicsListRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.*;

public class TopicsListViewModel extends ViewModel
        implements TopicsListRepository.onFirestoreTaskComplete {

    private static final String TAG = "TopicsViewModel";

    private final MutableLiveData<List<TopicsListModel>> topicsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    private final MutableLiveData<Map<String, TopicProgress>> progressLiveData = new MutableLiveData<>();

    private final TopicsListRepository repository;

    private List<TopicsListModel> cachedTopics = new ArrayList<>();
    private Map<String, TopicProgress> cachedProgress = new HashMap<>();

    private DatabaseReference userRef;

    public TopicsListViewModel() {
        repository = new TopicsListRepository(this);
        initUserProgressListener();
    }

    private void initUserProgressListener() {

        String userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) return;

        userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("topicProgress");

        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                Map<String, TopicProgress> progressMap = new HashMap<>();

                for (DataSnapshot child : snapshot.getChildren()) {

                    TopicProgress progress = child.getValue(TopicProgress.class);

                    if (progress != null) {
                        progressMap.put(child.getKey(), progress);
                    }
                }

                cachedProgress = progressMap;
                progressLiveData.setValue(progressMap);

                mergeData();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                errorLiveData.setValue(error.getMessage());
            }
        });
    }

    public void loadTopics() {

        if (!cachedTopics.isEmpty()) {
            topicsLiveData.setValue(cachedTopics);
            return;
        }

        isLoading.setValue(true);
        repository.getTopicsData();
    }

    @Override
    public void topicsDataLoaded(List<TopicsListModel> list) {

        isLoading.setValue(false);

        if (list == null) {
            list = new ArrayList<>();
        }

        list.sort((a, b) -> Integer.compare(
                a.getPositionAsInt(),
                b.getPositionAsInt()
        ));

        cachedTopics = list;

        mergeData();
    }

    @Override
    public void onError(Exception e) {

        isLoading.setValue(false);

        String message = (e != null) ? e.getMessage() : "Unknown error";
        errorLiveData.setValue(message);

        Log.e(TAG, "Firestore error", e);
    }

    private void mergeData() {

        if (cachedTopics == null) return;

        topicsLiveData.setValue(new ArrayList<>(cachedTopics));
    }

    public LiveData<List<TopicsListModel>> getTopics() {
        return topicsLiveData;
    }

    public LiveData<Map<String, TopicProgress>> getProgress() {
        return progressLiveData;
    }

    public LiveData<Boolean> getLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }
}