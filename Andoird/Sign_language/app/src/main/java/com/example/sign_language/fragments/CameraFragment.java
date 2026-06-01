package com.example.sign_language.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.util.Log;
import android.view.*;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;
import com.example.sign_language.neural_network.GestureHistoryAdapter;
import com.example.sign_language.neural_network.HandOverlayView;
import com.example.sign_language.neural_network.ImageUtils;
import com.example.sign_language.neural_network.LandmarkUtils;
import com.example.sign_language.neural_network.NetworkConfig;
import com.example.sign_language.neural_network.WebSocketClient;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.handlandmarker.*;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraFragment extends Fragment {

    private PreviewView previewView;
    private HandOverlayView overlay;
    private TextView gestureText;
    private RecyclerView historyList;

    private Button switchBtn, clearBtn, undoBtn;

    private GestureHistoryAdapter historyAdapter;

    private ExecutorService cameraExecutor;
    private HandLandmarker handLandmarker;
    private WebSocketClient socketClient;
    private ProcessCameraProvider cameraProvider;

    private boolean useFront = true;
    private boolean isServerConnected = false;

    private int frameCounter = 0;
    private static final int FRAME_SKIP = 2;

    private boolean isCameraStarted = false;
    private String lastGesture = "";
    private int sameCount = 0;
    private final androidx.activity.result.ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {

                if (isGranted) {
                    startCamera();
                } else {
                    Toast.makeText(getContext(), R.string.camera_permission_required, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        return inflater.inflate(R.layout.fragment_camera, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {

        previewView = view.findViewById(R.id.previewView);
        overlay = view.findViewById(R.id.overlay);
        gestureText = view.findViewById(R.id.gestureText);
        historyList = view.findViewById(R.id.historyList);

        switchBtn = view.findViewById(R.id.switchBtn);
        clearBtn = view.findViewById(R.id.clearBtn);
        undoBtn = view.findViewById(R.id.undoBtn);

        historyAdapter = new GestureHistoryAdapter();
        historyList.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        historyList.setAdapter(historyAdapter);

        cameraExecutor = Executors.newSingleThreadExecutor();

        initHandLandmarker();
        initSocket();

        checkCameraPermission();

        switchBtn.setOnClickListener(v -> {
            useFront = !useFront;
            bindCamera();
        });

        clearBtn.setOnClickListener(v -> {
            historyAdapter.clear();
            gestureText.setText("");
            lastGesture = "";
            sameCount = 0;
        });

        undoBtn.setOnClickListener(v -> {
            historyAdapter.removeLast();
        });
    }

    private void checkCameraPermission() {

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            startCamera();

        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void initHandLandmarker() {

        BaseOptions baseOptions = BaseOptions.builder()
                .setModelAssetPath("hand_landmarker.task")
                .build();

        handLandmarker = HandLandmarker.createFromOptions(
                requireContext(),
                HandLandmarker.HandLandmarkerOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setNumHands(2)
                        .build()
        );
    }

    private void initSocket() {

        socketClient = new WebSocketClient();

        gestureText.setText(R.string.connecting___);
        setControlsEnabled(false);

        socketClient.connect(
                NetworkConfig.WS_URL,
                new WebSocketClient.Listener() {

                    @Override
                    public void onOpen() {
                        isServerConnected = true;

                        runOnUiThreadSafe(() -> {
                            gestureText.setText(R.string.connected);
                            setControlsEnabled(true);
                        });
                    }

                    @Override
                    public void onMessage(String text) {
                        try {
                            JSONObject obj = new JSONObject(text);

                            if (!obj.has("gesture")) return;

                            String gesture = obj.getString("gesture");

                            runOnUiThreadSafe(() -> {

                                String localized = getLocalizedGesture(gesture);

                                gestureText.setText(localized);

                                if (gesture.equals(lastGesture)) {
                                    sameCount++;
                                } else {
                                    lastGesture = gesture;
                                    sameCount = 1;
                                }

                                if (sameCount >= 2) {
                                    historyAdapter.add(localized);
                                    historyList.scrollToPosition(0);
                                }
                            });

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }


                    @Override
                    public void onClosed() {
                        isServerConnected = false;

                        runOnUiThreadSafe(() -> {
                            gestureText.setText(R.string.disconnected);
                            setControlsEnabled(false);
                        });
                    }

                    @Override
                    public void onError(String error) {
                        isServerConnected = false;

                        runOnUiThreadSafe(() -> {
                            gestureText.setText(R.string.connecting___);
                            setControlsEnabled(false);
                        });
                    }
                }
        );
    }

    private void startCamera() {

        if (isCameraStarted) return;

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(requireContext());

        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindCamera();
                isCameraStarted = true;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void bindCamera() {

        if (cameraProvider == null) return;

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        analysis.setAnalyzer(cameraExecutor, this::analyzeFrame);

        CameraSelector selector = useFront
                ? CameraSelector.DEFAULT_FRONT_CAMERA
                : CameraSelector.DEFAULT_BACK_CAMERA;

        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(this, selector, preview, analysis);

        overlay.setMirror(useFront);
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

            runOnUiThreadSafe(() -> {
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

    private void setControlsEnabled(boolean enabled) {
        switchBtn.setEnabled(enabled);
        clearBtn.setEnabled(enabled);
        undoBtn.setEnabled(enabled);

        float alpha = enabled ? 1f : 0.3f;

        switchBtn.setAlpha(alpha);
        clearBtn.setAlpha(alpha);
        undoBtn.setAlpha(alpha);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (cameraExecutor != null)
            cameraExecutor.shutdown();

        if (handLandmarker != null)
            handLandmarker.close();

        if (socketClient != null) {
            socketClient.close();
            socketClient = null;
        }
    }

    private void runOnUiThreadSafe(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }

    private void stopCamera() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        isCameraStarted = false;
    }

    @Override
    public void onPause() {
        super.onPause();

        stopCamera();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            startCamera();
        }
    }

    private String getLocalizedGesture(String key) {

        if (key == null) return "";

        int resId = getResources().getIdentifier(
                "gesture_" + key.toLowerCase(),
                "string",
                requireContext().getPackageName()
        );

        if (resId == 0) {
            return key;
        }

        return getString(resId);
    }
}