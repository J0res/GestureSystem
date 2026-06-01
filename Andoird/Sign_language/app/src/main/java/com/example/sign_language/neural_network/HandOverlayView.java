package com.example.sign_language.neural_network;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.util.List;

public class HandOverlayView extends View {

    private List<List<NormalizedLandmark>> hands;

    private int imageWidth = 1;
    private int imageHeight = 1;

    private boolean mirror = false;

    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final int[][] CONNECTIONS = {
            {0,1},{1,2},{2,3},{3,4},
            {0,5},{5,6},{6,7},{7,8},
            {5,9},{9,10},{10,11},{11,12},
            {9,13},{13,14},{14,15},{15,16},
            {13,17},{17,18},{18,19},{19,20},
            {0,17}
    };


    public HandOverlayView(Context c, AttributeSet a) {
        super(c, a);

        pointPaint.setColor(Color.GREEN);
        pointPaint.setStyle(Paint.Style.FILL);

        linePaint.setColor(Color.YELLOW);
        linePaint.setStrokeWidth(4f);
    }


    public void setImageSourceSize(int w, int h) {
        imageWidth = w;
        imageHeight = h;
    }

    public void setHands(List<List<NormalizedLandmark>> hands) {
        this.hands = hands;
        postInvalidate();
    }

    public void setMirror(boolean mirror) {
        this.mirror = mirror;
    }

    public void clear() {
        hands = null;
        postInvalidate();
    }


    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (hands == null) return;

        float viewW = getWidth();
        float viewH = getHeight();

        float scale = Math.max(viewW / imageWidth, viewH / imageHeight);

        float drawW = imageWidth * scale;
        float drawH = imageHeight * scale;

        float dx = (viewW - drawW) / 2f;
        float dy = (viewH - drawH) / 2f;

        for (List<NormalizedLandmark> hand : hands) {
            drawHand(canvas, hand, dx, dy, drawW, drawH);
        }
    }

    private void drawHand(
            Canvas canvas,
            List<NormalizedLandmark> lm,
            float dx, float dy,
            float drawW, float drawH
    ) {

        for (NormalizedLandmark p : lm) {

            float xNorm = mirror ? (1f - p.x()) : p.x();

            float x = dx + xNorm * drawW;
            float y = dy + p.y() * drawH;

            canvas.drawCircle(x, y, 10f, pointPaint);
        }

        for (int[] conn : CONNECTIONS) {

            NormalizedLandmark a = lm.get(conn[0]);
            NormalizedLandmark b = lm.get(conn[1]);

            float ax = mirror ? (1f - a.x()) : a.x();
            float bx = mirror ? (1f - b.x()) : b.x();

            float x1 = dx + ax * drawW;
            float y1 = dy + a.y() * drawH;

            float x2 = dx + bx * drawW;
            float y2 = dy + b.y() * drawH;

            canvas.drawLine(x1, y1, x2, y2, linePaint);
        }
    }
}

