# =================================================
# gesture_pipeline.py (FIXED • HAND COUNT FILTER)
# =================================================

import numpy as np
import tensorflow as tf
import json
from collections import deque


# =================================================
# LOAD
# =================================================

model = tf.keras.models.load_model("static_gesture_model.keras")
CLASSES = np.load("static_labels.npy", allow_pickle=True)

mean = np.load("static_mean.npy")
std = np.load("static_std.npy")

with open("gestures.json", "r", encoding="utf-8") as f:
    META = json.load(f)

print("[INFO] Static model loaded")
print("[INFO] Classes:", CLASSES)


# =================================================
# CONFIG
# =================================================

FEATURES_PER_HAND = 63
CONF_THRESHOLD = 0.6

CONFIRM_FRAMES = 2
COOLDOWN_FRAMES = 3
SMOOTHING = 3


# =================================================
# NORMALIZATION
# =================================================

def normalize_one_hand(points):
    points = points.reshape(21, 3)

    wrist = points[0]
    points = points - wrist

    scale = np.linalg.norm(points, axis=1).max()

    # 🔥 защита от мусора
    if scale < 1e-4:
        return None

    points /= scale
    return points


def mirror_if_left(points, label):
    if label == "Left":
        points[:, 0] *= -1
    return points


# =================================================
# BUILD FEATURES
# =================================================

def build_feature_vector(keypoints, handedness):

    left_hand = None
    right_hand = None

    valid_hands = 0

    for pts, label in zip(keypoints, handedness):

        pts = pts.reshape(21, 3)

        pts = mirror_if_left(pts, label)

        pts = normalize_one_hand(pts)

        if pts is None:
            continue

        valid_hands += 1
        pts = pts.flatten().astype(np.float32)

        if label == "Left":
            left_hand = pts
        else:
            right_hand = pts

    if valid_hands == 0:
        return None, 0

    features = []

    if left_hand is not None:
        features.append(left_hand)
    else:
        features.append(np.zeros(63, dtype=np.float32))

    if right_hand is not None:
        features.append(right_hand)
    else:
        features.append(np.zeros(63, dtype=np.float32))

    return np.concatenate(features), valid_hands


# =================================================
# PIPELINE
# =================================================

class GesturePipeline:

    def __init__(self):
        self.last_candidate = None
        self.confirm_counter = 0
        self.cooldown = 0
        self.pred_buffer = deque(maxlen=SMOOTHING)

    # ------------------------------------------------
    def _predict(self, keypoints, handedness):

        features, detected_hands = build_feature_vector(keypoints, handedness)

        if features is None:
            self.pred_buffer.clear()
            return None, 0.0

        x = (features - mean) / std
        x = x.reshape(1, -1)

        preds = model(x, training=False).numpy()[0]

        self.pred_buffer.append(preds)
        preds = np.mean(self.pred_buffer, axis=0)

        idx = int(np.argmax(preds))
        conf = float(preds[idx])

        gesture = CLASSES[idx]

        # 🔥 ФИЛЬТР ПО КОЛИЧЕСТВУ РУК
        required = META.get(str(gesture), {}).get("required_hands", 1)

        if detected_hands != required:
            return None, conf

        if conf < CONF_THRESHOLD:
            return None, conf

        return gesture, conf

    # ------------------------------------------------
    def process_frame(self, keypoints, handedness):

        if self.cooldown > 0:
            self.cooldown -= 1
            return None

        gesture, conf = self._predict(keypoints, handedness)

        if gesture is None:
            self.last_candidate = None
            self.confirm_counter = 0
            self.pred_buffer.clear()
            return None

        if gesture == self.last_candidate:
            self.confirm_counter += 1
        else:
            self.last_candidate = gesture
            self.confirm_counter = 1

        if self.confirm_counter < CONFIRM_FRAMES:
            return None

        result = {
            "type": "static",
            "gesture": str(gesture),
            "confidence": conf
        }

        self.last_candidate = None
        self.confirm_counter = 0
        self.cooldown = COOLDOWN_FRAMES
        self.pred_buffer.clear()

        return result