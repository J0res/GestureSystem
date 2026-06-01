# =========================================================
# collect_data.py (FINAL • CONSISTENT • HANDEDNESS FIX)
# Сбор СТАТИЧЕСКИХ жестов
# =========================================================

import cv2
import numpy as np
import mediapipe as mp
import os
import time
import json


# =========================================================
# SAFE INPUT
# =========================================================

def input_hands():
    while True:
        try:
            value = int(input("Hands (1 or 2): ").strip())
            if value in [1, 2]:
                return value
            else:
                print("❌ Only 1 or 2 allowed")
        except:
            print("❌ Invalid input")


def input_positive_int(prompt):
    while True:
        try:
            value = int(input(prompt).strip())
            if value > 0:
                return value
            else:
                print("❌ Must be > 0")
        except:
            print("❌ Invalid input")


gesture_name = input("Gesture name: ").strip()
hands_required = input_hands()
num_samples = input_positive_int("Samples count: ")


# =========================================================
# CONFIG
# =========================================================

DATA_DIR = "data/static"
META_FILE = "gestures.json"

AVG_FRAMES = 10
CAPTURE_DELAY = 0.6

FEATURES_PER_HAND = 63
MAX_HANDS = 2
NUM_FEATURES = FEATURES_PER_HAND * MAX_HANDS  # 126


# =========================================================
# UPDATE gestures.json
# =========================================================

if os.path.exists(META_FILE):
    with open(META_FILE, "r", encoding="utf-8") as f:
        meta = json.load(f)
else:
    meta = {}

meta[gesture_name] = {"required_hands": hands_required}

with open(META_FILE, "w", encoding="utf-8") as f:
    json.dump(meta, f, indent=2, ensure_ascii=False)

print("[INFO] gestures.json updated")


# =========================================================
# SETUP
# =========================================================

save_path = os.path.join(DATA_DIR, gesture_name)
os.makedirs(save_path, exist_ok=True)

mp_hands = mp.solutions.hands
mp_draw = mp.solutions.drawing_utils

hands = mp_hands.Hands(
    static_image_mode=False,
    max_num_hands=MAX_HANDS,
    min_detection_confidence=0.7,
    min_tracking_confidence=0.7
)

cap = cv2.VideoCapture(0)


# =========================================================
# NORMALIZATION
# =========================================================

def normalize_one_hand(points):
    wrist = points[0]
    points = points - wrist

    scale = np.linalg.norm(points, axis=1).max()
    if scale > 0:
        points /= scale

    return points


# =========================================================
# MIRROR
# =========================================================

def mirror_if_left(points, handedness_label):
    if handedness_label == "Left":
        points[:, 0] *= -1
    return points


# =========================================================
# FEATURE EXTRACTION (FIXED)
# =========================================================

def extract_positions(results):

    if not results.multi_hand_landmarks:
        return None

    if len(results.multi_hand_landmarks) != hands_required:
        return None

    left_hand = None
    right_hand = None

    for hand_lm, handed in zip(
        results.multi_hand_landmarks,
        results.multi_handedness
    ):
        pts = np.array([[lm.x, lm.y, lm.z] for lm in hand_lm.landmark])

        label = handed.classification[0].label

        # mirror → все в "правую" систему
        pts = mirror_if_left(pts, label)

        pts = normalize_one_hand(pts)

        # защита от мусора
        if np.linalg.norm(pts) < 1e-3:
            return None

        pts = pts.flatten().astype(np.float32)

        if label == "Left":
            left_hand = pts
        else:
            right_hand = pts

    # фиксированный порядок: [Left, Right]
    features = []

    if left_hand is not None:
        features.append(left_hand)
    else:
        features.append(np.zeros(FEATURES_PER_HAND, dtype=np.float32))

    if right_hand is not None:
        features.append(right_hand)
    else:
        features.append(np.zeros(FEATURES_PER_HAND, dtype=np.float32))

    return np.concatenate(features).astype(np.float32)


# =========================================================
# UI
# =========================================================

def draw_text(frame, text, y=40, color=(0, 255, 0)):
    cv2.putText(
        frame,
        text,
        (20, y),
        cv2.FONT_HERSHEY_SIMPLEX,
        1,
        color,
        2
    )


# =========================================================
# MAIN LOOP
# =========================================================

sample_count = 0
buffer = []

print("\n===================================")
print("Gesture :", gesture_name)
print("Hands   :", hands_required)
print("Samples :", num_samples)
print("===================================\n")

print("Hold gesture steady...\n")

while cap.isOpened() and sample_count < num_samples:

    ret, frame = cap.read()
    if not ret:
        break

    frame = cv2.flip(frame, 1)

    rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    results = hands.process(rgb)

    # рисуем точки
    if results.multi_hand_landmarks:
        for h in results.multi_hand_landmarks:
            mp_draw.draw_landmarks(frame, h, mp_hands.HAND_CONNECTIONS)

    keypoints = extract_positions(results)

    # ---------------- VALID ----------------
    if keypoints is not None:

        buffer.append(keypoints)

        draw_text(frame, f"Collecting: {len(buffer)}/{AVG_FRAMES}")

        if len(buffer) >= AVG_FRAMES:

            avg = np.mean(buffer, axis=0)

            np.save(
                os.path.join(save_path, f"{sample_count}.npy"),
                avg
            )

            print(f"[SAVE] {sample_count+1}/{num_samples}")

            buffer.clear()
            sample_count += 1

            time.sleep(CAPTURE_DELAY)

    # ---------------- HAND LOST ----------------
    else:
        buffer.clear()
        draw_text(frame, "HAND LOST", 40, (0, 0, 255))

    draw_text(frame, f"{sample_count}/{num_samples}", 90, (255, 255, 255))

    cv2.imshow("Collect Static", frame)

    if cv2.waitKey(1) & 0xFF == ord("q"):
        break


# =========================================================
# CLEANUP
# =========================================================

cap.release()
hands.close()
cv2.destroyAllWindows()

print("\n[OK] Finished collecting")