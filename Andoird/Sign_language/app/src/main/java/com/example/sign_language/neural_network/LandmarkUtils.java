package com.example.sign_language.neural_network;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.util.List;

public class LandmarkUtils {

    public static final int LANDMARKS_PER_HAND = 21;
    public static final int VALUES_PER_LANDMARK = 3; // x,y,z
    public static final int FEATURES_PER_HAND =
            LANDMARKS_PER_HAND * VALUES_PER_LANDMARK; // 63
    public static final int MAX_HANDS = 2;
    public static final int TOTAL_FEATURES =
            FEATURES_PER_HAND * MAX_HANDS; // 126


    // =========================================================
    // MAIN
    // =========================================================
    // Всегда возвращает float[126]
    // =========================================================
    public static float[] flatten(List<List<NormalizedLandmark>> hands) {

        float[] out = new float[TOTAL_FEATURES];

        if (hands == null || hands.isEmpty()) {
            return out; // все нули
        }

        // -------------------------------------------------
        // 1 рука
        // -------------------------------------------------
        if (hands.size() == 1) {

            writeHand(hands.get(0), out, 0);

            // 🔥 дублируем (как на сервере)
            System.arraycopy(
                    out,
                    0,
                    out,
                    FEATURES_PER_HAND,
                    FEATURES_PER_HAND
            );

            return out;
        }

        // -------------------------------------------------
        // 2 руки
        // -------------------------------------------------
        writeHand(hands.get(0), out, 0);
        writeHand(hands.get(1), out, FEATURES_PER_HAND);

        return out;
    }


    // =========================================================
    // WRITE ONE HAND
    // =========================================================
    private static void writeHand(
            List<NormalizedLandmark> hand,
            float[] out,
            int offset
    ) {
        int i = offset;

        for (NormalizedLandmark lm : hand) {
            out[i++] = lm.x();
            out[i++] = lm.y();
            out[i++] = lm.z();
        }
    }
}

