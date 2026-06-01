package com.example.sign_language.repository;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.sign_language.model.GestureModel;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.List;

public class GesturesRepository {

    private static final String TAG = "GesturesRepository";

    private final FirebaseFirestore db;
    private final CollectionReference reference;
    private final OnGestureLoad callback;

    public GesturesRepository(String topic, OnGestureLoad callback) {

        this.db = FirebaseFirestore.getInstance();
        this.callback = callback;

        if (topic == null || topic.isEmpty()) {
            Log.e(TAG, "Topic is null or empty");

            this.reference = null;

            if (callback != null) {
                callback.onError(new Exception("Invalid topic"));
            }

            return;
        }

        this.reference = db.collection(topic);
    }

    public void getGesture() {

        if (reference == null) {
            Log.e(TAG, "Reference is null");
            return;
        }

        reference.get().addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {

            @Override
            public void onComplete(@NonNull Task<QuerySnapshot> task) {

                if (task.isSuccessful()) {

                    QuerySnapshot snapshot = task.getResult();

                    if (snapshot == null || snapshot.isEmpty()) {

                        Log.w(TAG, "No gestures found");

                        callback.onLoad(new ArrayList<>());
                        return;
                    }

                    List<GestureModel> list =
                            snapshot.toObjects(GestureModel.class);

                    if (list == null) {
                        list = new ArrayList<>();
                    }

                    callback.onLoad(list);

                } else {

                    Exception e = task.getException();

                    if (e == null) {
                        e = new Exception("Unknown Firestore error");
                    }

                    Log.e(TAG, "Firestore error", e);

                    callback.onError(e);
                }
            }
        });
    }

    public interface OnGestureLoad {
        void onLoad(List<GestureModel> gestureModels);
        void onError(Exception e);
    }
}