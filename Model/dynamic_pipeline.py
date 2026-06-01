# =================================================
# dynamic_pipeline.py (FINAL • POS ONLY • CONSISTENT)
# =================================================

import numpy as np
import tensorflow as tf
from collections import deque


# =================================================
# LOAD MODEL
# =================================================

model = tf.keras.models.load_model("dynamic_gesture_model.keras")
CLASSES = np.load("dynamic_labels.npy", allow_pickle=True)

mean = np.load("dynamic_mean.npy")
std = np.load("dynamic_std.npy")

print("[INFO] Dynamic model loaded")
print("[INFO] Classes:", CLASSES)

SEQ_LEN = model.input_shape[1]
NUM_FEATURES = model.input_shape[2]  # должно быть 126


# =================================================
# CONFIG
# =================================================

FEATURES_PER_HAND = 63

CONF_THRESHOLD = 0.45
CONFIRM_FRAMES = 2
COOLDOWN_FRAMES = 4

PREDICT_EVERY_N = 2
SMOOTHING = 3


# =================================================
# NORMALIZATION
# =================================================

def normalize_one_hand(points):
    wrist = points[0]
    points = points - wrist

    scale = np.linalg.norm(points, axis=1).max()
    if scale > 0:
        points /= scale

    return points


# =================================================
# BUILD POSITION (КАК В COLLECT)
# =================================================

def build_position(keypoints, handedness):

    if keypoints is None:
        return None

    left = None
    right = None

    for hand, label in zip(keypoints, handedness):

        pts = hand.reshape(21, 3)

        # mirror
        if label == "Left":
            pts[:, 0] *= -1

        pts = normalize_one_hand(pts)

        if label == "Left":
            left = pts
        else:
            right = pts

    # если обе руки потеряны
    if left is None and right is None:
        return None

    # заполняем отсутствующую руку нулями
    if left is None:
        left = np.zeros((21, 3), dtype=np.float32)

    if right is None:
        right = np.zeros((21, 3), dtype=np.float32)

    pos = np.concatenate([
        left.flatten(),
        right.flatten()
    ])

    return pos.astype(np.float32)


# =================================================
# PIPELINE
# =================================================

class DynamicPipeline:

    def __init__(self):

        self.sequence = deque(maxlen=SEQ_LEN)

        self.last_candidate = None
        self.confirm_counter = 0
        self.cooldown = 0

        self.frame_counter = 0
        self.pred_buffer = deque(maxlen=SMOOTHING)


    # ----------------------------------------
    def reset(self):

        self.sequence.clear()

        self.last_candidate = None
        self.confirm_counter = 0
        self.cooldown = 0

        self.pred_buffer.clear()


    # ----------------------------------------
    def _predict(self):

        x = np.array(self.sequence, dtype=np.float32)

        x = (x - mean) / std
        x = x.reshape(1, SEQ_LEN, NUM_FEATURES)

        preds = model.predict(x, verbose=0)[0]

        # smoothing
        self.pred_buffer.append(preds)
        preds = np.mean(self.pred_buffer, axis=0)

        idx = int(np.argmax(preds))
        conf = float(preds[idx])

        if conf < CONF_THRESHOLD:
            return None, conf

        return CLASSES[idx], conf


    # ----------------------------------------
    def process_frame(self, keypoints, handedness):

        self.frame_counter += 1

        # cooldown
        if self.cooldown > 0:
            self.cooldown -= 1
            return None

        pos = build_position(keypoints, handedness)

        # не сбрасываем sequence
        if pos is None:
            return None

        # 🔥 ТОЛЬКО POS (без velocity)
        self.sequence.append(pos)

        if len(self.sequence) < SEQ_LEN:
            return None

        if self.frame_counter % PREDICT_EVERY_N != 0:
            return None

        gesture, conf = self._predict()

        if gesture is None:
            self.last_candidate = None
            self.confirm_counter = 0
            return None

        # confirmation
        if gesture == self.last_candidate:
            self.confirm_counter += 1
        else:
            self.last_candidate = gesture
            self.confirm_counter = 1

        if self.confirm_counter < CONFIRM_FRAMES:
            return None

        result = {
            "type": "dynamic",
            "gesture": str(gesture),
            "confidence": conf
        }

        # reset подтверждения (sequence остаётся!)
        self.last_candidate = None
        self.confirm_counter = 0
        self.cooldown = COOLDOWN_FRAMES

        return result