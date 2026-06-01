package com.example.sign_language.fragments;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureDataSingleton;
import com.example.sign_language.adapter.SelectedTopicSingleton;
import com.example.sign_language.adapter.TopicProgress;
import com.example.sign_language.auxiliary.HintsDialog;
import com.example.sign_language.model.GestureItem;
import com.example.sign_language.neural_network.HandOverlayView;
import com.example.sign_language.neural_network.ImageUtils;
import com.example.sign_language.neural_network.LandmarkUtils;
import com.example.sign_language.neural_network.NetworkConfig;
import com.example.sign_language.neural_network.WebSocketClient;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.handlandmarker.*;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TestRecognitionActivity extends AppCompatActivity {
    private PreviewView previewView;
    private HandOverlayView overlay;
    private TextView recognizedGesture;
    private TextView targetGesture;
    private Button nextBtn;

    private ExecutorService cameraExecutor;
    private HandLandmarker handLandmarker;
    private WebSocketClient socketClient;
    private ProcessCameraProvider cameraProvider;

    private boolean isCameraStarted = false;
    private boolean isServerConnected = false;

    private int frameCounter = 0;
    private static final int FRAME_SKIP = 2;

    private int currentIndex = 0;
    private String currentTarget = "";

    private int totalQuestions;
    private int count = 1;
    private TextView questionCount;

    private boolean isAnswered = false;
    private int stableCount = 0;
    private String lastGesture = "";
    private static final int REQUIRED_STABLE = 2;

    private int correct = 0;
    private int wrong = 0;

    private boolean isTestFinished = false;

    private ProgressBar gestureProgress;

    private ImageView hintView;
    private View dimOverlay;
    private ArrayList<GestureItem> gestures;
    private HintsDialog hintsDialog;

    // ================= PERMISSION =================
    private final androidx.activity.result.ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) startCamera();
                else Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_LONG).show();
            });

    // ================= LIFECYCLE =================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_recognition);

        previewView = findViewById(R.id.previewView);
        overlay = findViewById(R.id.overlay);
        recognizedGesture = findViewById(R.id.recognizedGesture);
        targetGesture = findViewById(R.id.targetGesture);
        nextBtn = findViewById(R.id.nextBtn);
        questionCount = findViewById(R.id.count_question);
        gestureProgress = findViewById(R.id.gestureProgress);
        gestureProgress.setMax(REQUIRED_STABLE);

        dimOverlay = findViewById(R.id.dimOverlay);

        hintView = findViewById(R.id.hintView);

        cameraExecutor = Executors.newSingleThreadExecutor();

        hintsDialog = new HintsDialog(this);

        initHandLandmarker();
        initSocket();
        checkCameraPermission();

        ArrayList<String> names = GestureDataSingleton.getInstance().getNames();
        ArrayList<String> videos = GestureDataSingleton.getInstance().getVideos();

        if (names == null || videos == null || names.isEmpty()) {
            Toast.makeText(this, R.string.no_data_available, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        gestures = new ArrayList<>();

        for (int i = 0; i < names.size(); i++) {
            gestures.add(new GestureItem(names.get(i), videos.get(i)));
        }

        Collections.shuffle(gestures);

        totalQuestions = Math.max(1, gestures.size() / 2);
        gestures = new ArrayList<>(gestures.subList(0, totalQuestions));

        questionCount.setText(count + " / " + totalQuestions);
        updateNextButtonText();

        setNextGesture();

        nextBtn.setOnClickListener(v -> {

            if (!isAnswered) {
                wrong++;

                showHint();

                previewView.postDelayed(() -> {

                    goNextQuestion();

                }, 2000);

                return;
            }

            goNextQuestion();
        });

    }

    private void startCamera() {

        if (isCameraStarted) return;

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindCamera();
                isCameraStarted = true;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCamera() {

        if (cameraProvider == null) return;

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        analysis.setAnalyzer(cameraExecutor, this::analyzeFrame);

        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                analysis
        );

        overlay.setMirror(true);
    }

    private void analyzeFrame(@NonNull ImageProxy image) {

        try {
            frameCounter++;

            if (frameCounter % FRAME_SKIP != 0) {
                image.close();
                return;
            }

            Bitmap bitmap = ImageUtils.imageProxyToBitmap(image);

            int rotation = image.getImageInfo().getRotationDegrees();

            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                bitmap = Bitmap.createBitmap(
                        bitmap, 0, 0,
                        bitmap.getWidth(),
                        bitmap.getHeight(),
                        m,
                        true
                );
            }

            MPImage mpImage = new BitmapImageBuilder(bitmap).build();

            HandLandmarkerResult result =
                    handLandmarker.detect(mpImage);

            if (isServerConnected && !result.landmarks().isEmpty()) {

                float[] features =
                        LandmarkUtils.flatten(result.landmarks());

                socketClient.send(features, result.landmarks().size());
            }

            int w = bitmap.getWidth();
            int h = bitmap.getHeight();

            runOnUiThread(() -> {
                overlay.setImageSourceSize(w, h);

                if (!result.landmarks().isEmpty())
                    overlay.setHands(result.landmarks());
                else
                    overlay.clear();
            });

        } catch (Exception e) {
            Log.e("CAMERA", "Error", e);
        } finally {
            image.close();
        }
    }

    private void initSocket() {

        socketClient = new WebSocketClient();

        recognizedGesture.setText(R.string.connecting___);

        socketClient.connect(
                NetworkConfig.WS_URL,
                new WebSocketClient.Listener() {

                    @Override
                    public void onOpen() {
                        isServerConnected = true;

                        runOnUiThread(() ->
                                recognizedGesture.setText(R.string.connected));
                    }

                    @Override
                    public void onMessage(String text) {
                        try {
                            JSONObject obj = new JSONObject(text);

                            if (!obj.has("gesture")) return;

                            String gesture = obj.getString("gesture");

                            String localized = getLocalizedGesture(gesture);

                            runOnUiThread(() -> {
                                recognizedGesture.setText(localized);

                                if (isAnswered) return;

                                if (localized.equalsIgnoreCase(lastGesture)) {
                                    stableCount++;
                                } else {
                                    lastGesture = localized;
                                    stableCount = 1;
                                }

                                if (!localized.equalsIgnoreCase(currentTarget)) {
                                    stableCount = 0;
                                    gestureProgress.setProgress(0);
                                    return;
                                }

                                gestureProgress.setProgress(stableCount);

                                if (stableCount >= REQUIRED_STABLE &&
                                        localized.equalsIgnoreCase(currentTarget)) {

                                    isAnswered = true;
                                    correct++;

                                    recognizedGesture.setText(localized + " ✅");

                                    previewView.postDelayed(() -> {

                                        if (isFinishing() || isDestroyed()) return;

                                        if (count < totalQuestions) {
                                            count++;
                                            questionCount.setText(count + " / " + totalQuestions);
                                            updateNextButtonText();
                                            setNextGesture();
                                        } else {
                                            showResultDialog();
                                        }

                                    }, 800);
                                }
                            });

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    public void onClosed() {
                        isServerConnected = false;

                        runOnUiThread(() ->
                                recognizedGesture.setText(R.string.disconnected));
                    }

                    @Override
                    public void onError(String error) {
                        isServerConnected = false;

                        runOnUiThread(() ->
                                recognizedGesture.setText(R.string.error_camera));
                    }
                }
        );
    }

    private void initHandLandmarker() {

        BaseOptions baseOptions = BaseOptions.builder()
                .setModelAssetPath("hand_landmarker.task")
                .build();

        handLandmarker = HandLandmarker.createFromOptions(
                this,
                HandLandmarker.HandLandmarkerOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setNumHands(2)
                        .build()
        );
    }

    private void checkCameraPermission() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            startCamera();

        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopCamera();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!isTestFinished) {
            checkCameraPermission();
        }
    }

    private void stopCamera() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        isCameraStarted = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (cameraExecutor != null)
            cameraExecutor.shutdown();

        if (handLandmarker != null)
            handLandmarker.close();

        if (socketClient != null)
            socketClient.close();
    }

    private String getLocalizedGesture(String key) {

        if (key == null) return "";

        int resId = getResources().getIdentifier(
                "gesture_" + key.toLowerCase(),
                "string",
                getPackageName()
        );

        if (resId == 0) return key;

        return getString(resId);
    }

    private void setNextGesture() {

        isAnswered = false;
        stableCount = 0;
        lastGesture = "";
        gestureProgress.setProgress(0);

        GestureItem item = gestures.get(currentIndex);

        currentTarget = item.name;

        String localized = getLocalizedGesture(item.name);

        targetGesture.setText(R.string.show);
        targetGesture.setText(targetGesture.getText() + " " + localized);

        currentIndex++;
    }

    private void showResultDialog() {
        isTestFinished = true;

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.previewdialog);
        dialog.getWindow().setBackgroundDrawable(
                new ColorDrawable(android.graphics.Color.TRANSPARENT)
        );
        dialog.setCancelable(false);

        ProgressBar progressBar = dialog.findViewById(R.id.progressBarResult);
        TextView percentText = dialog.findViewById(R.id.percentResult);
        TextView correctText = dialog.findViewById(R.id.textCorrect);
        TextView wrongText = dialog.findViewById(R.id.textWrong);

        int percent = (int) ((correct * 100.0f) / totalQuestions);

        saveResultToFirebase(percent);

        percentText.setText(percent + "%");
        correctText.setText(correctText.getText() + " " + correct);
        wrongText.setText(wrongText.getText() + " " + wrong);

        animateProgress(progressBar, percent);

        Button btnAgain = dialog.findViewById(R.id.btnReset);
        Button btnMenu = dialog.findViewById(R.id.btnEndTest);

        btnAgain.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(this, ListActivity.class);
            intent.putExtra("selectionTopic",
                    SelectedTopicSingleton.getInstance().getSelectedTopic());
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        btnMenu.setOnClickListener(v -> {
            dialog.dismiss();
            finish();
        });

        dialog.show();
    }

    private void animateProgress(ProgressBar progressBar, int target) {

        progressBar.setProgress(0);

        new Thread(() -> {
            for (int i = 0; i <= target; i++) {

                int finalI = i;

                runOnUiThread(() -> progressBar.setProgress(finalI));

                try {
                    Thread.sleep(10);
                } catch (InterruptedException ignored) {}
            }
        }).start();
    }

    private void saveResultToFirebase(int percent) {
        if (!isTestFinished) return;

        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        String topic = SelectedTopicSingleton
                .getInstance()
                .getSelectedTopic();

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId);

        DatabaseReference topicRef = userRef
                .child("topicProgress")
                .child(topic);

        topicRef.addListenerForSingleValueEvent(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                TopicProgress progress;

                if (snapshot.exists()) {

                    progress = snapshot.getValue(TopicProgress.class);

                    if (progress == null) {
                        progress = new TopicProgress(percent);
                    } else {
                        progress.update(percent);
                    }

                } else {
                    progress = new TopicProgress(percent);
                }

                // 🔥 повышение уровня
                if (progress.getBestScore() >= 80 && !progress.isLevelRewarded()) {
                    checkAndIncreaseLevel(userRef);
                    progress.setLevelRewarded(true);
                }

                topicRef.setValue(progress);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkAndIncreaseLevel(DatabaseReference userRef) {

        userRef.child("level")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        int level = 1;

                        try {
                            level = Integer.parseInt(snapshot.getValue(String.class));
                        } catch (Exception ignored) {}

                        level++;

                        userRef.child("level")
                                .setValue(String.valueOf(level));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void stopAllProcessing() {

        stopCamera();

        if (cameraExecutor != null && !cameraExecutor.isShutdown()) {
            cameraExecutor.shutdown();
        }

        if (socketClient != null) {
            socketClient.close();
        }
    }

    @Override
    public void onBackPressed() {

        if (!isTestFinished) {
            showExitDialog();
        } else {
            super.onBackPressed();
        }
    }

    private void showExitDialog() {

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.endviewdialog);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCancelable(false);

        Button btnExit = dialog.findViewById(R.id.btnExitTest);
        Button btnResume = dialog.findViewById(R.id.btnResumeTest);

        btnExit.setOnClickListener(v -> {

            dialog.dismiss();

            stopAllProcessing();

            finish();
        });

        btnResume.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void showHint() {

        if (gestures == null || gestures.isEmpty()) return;

        int index = currentIndex - 1;

        if (index < 0 || index >= gestures.size()) return;

        GestureItem item = gestures.get(index);

        String localizedName = getLocalizedGesture(item.name);

        int descId = getResources().getIdentifier(
                "description_" + item.name.toLowerCase(),
                "string",
                getPackageName()
        );

        String description = descId != 0
                ? getString(descId)
                : localizedName;

        hintsDialog.setMoveDescription(description);

        hintsDialog.setMoveImage(item.video);

        hintsDialog.show();
    }

    private void goNextQuestion() {

        if (count >= totalQuestions) {
            isTestFinished = true;
            stopAllProcessing();
            showResultDialog();
            return;
        }

        count++;
        questionCount.setText(count + " / " + totalQuestions);
        updateNextButtonText();
        setNextGesture();
    }

    private void updateNextButtonText() {

        if (count >= totalQuestions) {
            nextBtn.setText(R.string.finish);
        } else {
            nextBtn.setText(R.string.next_question);
        }
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(
                com.example.sign_language.adapter.LocaleManager.loadLocale(newBase)
        );
    }
}