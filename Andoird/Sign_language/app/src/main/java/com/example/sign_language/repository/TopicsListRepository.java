package com.example.sign_language.repository;

import androidx.annotation.NonNull;

import com.example.sign_language.model.TopicsListModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.List;

public class TopicsListRepository {

    private final onFirestoreTaskComplete callback;

    private final FirebaseFirestore firestore;
    private final CollectionReference reference;

    public TopicsListRepository(onFirestoreTaskComplete callback) {
        this.callback = callback;

        firestore = FirebaseFirestore.getInstance();
        reference = firestore.collection("Topics");
    }

    public void getTopicsData() {

        reference
                .orderBy("position", Query.Direction.ASCENDING)
                .get()
                .addOnCompleteListener(this::handleResult);
    }

    private void handleResult(@NonNull Task<QuerySnapshot> task) {

        if (!task.isSuccessful()) {

            Exception e = task.getException();

            if (e == null) {
                e = new Exception("Unknown Firestore error");
            }

            callback.onError(e);
            return;
        }

        QuerySnapshot snapshot = task.getResult();

        if (snapshot == null || snapshot.isEmpty()) {
            callback.topicsDataLoaded(new ArrayList<>());
            return;
        }

        List<TopicsListModel> list = new ArrayList<>();

        for (DocumentSnapshot document : snapshot.getDocuments()) {

            TopicsListModel model = document.toObject(TopicsListModel.class);

            if (model != null) {
                list.add(model);
            }
        }

        callback.topicsDataLoaded(list);
    }

    public void getTopicsByLevel(int userLevel) {

        reference
                .whereLessThanOrEqualTo("requiredLevel", userLevel)
                .orderBy("requiredLevel")
                .orderBy("position")
                .get()
                .addOnCompleteListener(this::handleResult);
    }

    private ListenerRegistration registration;

    public void listenTopicsRealtime() {

        registration = reference
                .orderBy("position")
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        callback.onError(error);
                        return;
                    }

                    if (snapshot == null || snapshot.isEmpty()) {
                        callback.topicsDataLoaded(new ArrayList<>());
                        return;
                    }

                    List<TopicsListModel> list = snapshot.toObjects(TopicsListModel.class);

                    callback.topicsDataLoaded(list);
                });
    }

    public void removeListener() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    public interface onFirestoreTaskComplete {
        void topicsDataLoaded(List<TopicsListModel> topicsListModelList);
        void onError(Exception e);
    }
}