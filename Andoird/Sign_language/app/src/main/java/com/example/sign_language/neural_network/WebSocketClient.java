package com.example.sign_language.neural_network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.*;

public class WebSocketClient {

    private WebSocket webSocket;
    private OkHttpClient client;

    private String url;
    private Listener listener;

    private boolean isManualClose = false;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private static final int RECONNECT_DELAY = 3000;

    public interface Listener {
        void onOpen();
        void onMessage(String text);
        void onClosed();
        void onError(String error);
    }


    public void connect(String url, Listener listener) {

        this.url = url;
        this.listener = listener;
        this.isManualClose = false;

        if (client == null) {
            client = new OkHttpClient();
        }

        Request request = new Request.Builder()
                .url(url)
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {

            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                Log.d("WS", "Connected");

                if (listener != null) listener.onOpen();
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                if (listener != null) listener.onMessage(text);
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                Log.d("WS", "Closed: " + reason);

                if (listener != null) listener.onClosed();

                if (!isManualClose) {
                    reconnect();
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.e("WS", "Error", t);

                if (listener != null) listener.onError(t.getMessage());

                if (!isManualClose) {
                    reconnect();
                }
            }
        });
    }

    private void reconnect() {
        handler.postDelayed(() -> {
            Log.d("WS", "Reconnecting...");
            if (listener != null) listener.onError("Reconnecting...");
            connect(url, listener);
        }, RECONNECT_DELAY);
    }

    public void send(float[] features, int handCount) {

        if (webSocket == null) return;

        try {
            JSONObject obj = new JSONObject();

            JSONArray keypoints = new JSONArray();
            JSONArray handedness = new JSONArray();

            if (handCount == 1) {

                JSONArray hand = new JSONArray();
                for (int i = 0; i < 63; i++) {
                    hand.put(features[i]);
                }

                keypoints.put(hand);
                handedness.put("Right");

            } else if (handCount == 2) {

                JSONArray hand1 = new JSONArray();
                JSONArray hand2 = new JSONArray();

                for (int i = 0; i < 63; i++) {
                    hand1.put(features[i]);
                    hand2.put(features[i + 63]);
                }

                keypoints.put(hand1);
                keypoints.put(hand2);

                handedness.put("Left");
                handedness.put("Right");
            }

            obj.put("keypoints", keypoints);
            obj.put("handedness", handedness);

            webSocket.send(obj.toString());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void close() {
        isManualClose = true;

        if (webSocket != null) {
            webSocket.close(1000, "Manual close");
        }
    }
}