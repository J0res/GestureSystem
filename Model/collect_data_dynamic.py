# =========================================================
# collect_dynamic.py (FINAL • POS ONLY • STABLE)
# =========================================================

import cv2
import numpy as np
import mediapipe as mp
import os
import time


# =========================================================
# INPUT
# =========================================================

def input_hands():
    while True:
        try:
            v = int(input("Hands (1 or 2): ").strip())
            if v in [1, 2]:
                return v
            print("Only 1 or 2 allowed")
        except:
            print("Invalid input")


gesture_name = input("Gesture name: ").strip()
hands_required = input_hands()
samples = int(input("Sequences count: ").strip())


# =========================================================
# CONFIG
# =========================================================

DATA_DIR = "data/dynamic"

SEQUENCE_LENGTH = 30
TARGET_FPS = 20
FRAME_TIME = 1.0 / TARGET_FPS

COUNTDOWN = 3
WARMUP_FRAMES = 5

FEATURES_PER_HAND = 63
MAX_HANDS = 2

NUM_FEATURES = FEATURES_PER_HAND * MAX_HANDS  # 🔥 126


# =========================================================
# DIR
# =========================================================

save_dir = os.path.join(DATA_DIR, gesture_name)
os.makedirs(save_dir, exist_ok=True)


# =========================================================
# MEDIAPIPE
# =========================================================

mp_hands = mp.solutions.hands
mp_draw = mp.solutions.drawing_utils

hands = mp_hands.Hands(
    static_image_mode=False,
    max_num_hands=2,
    min_detection_confidence=0.7,
    min_tracking_confidence=0.6
)

cap = cv2.VideoCapture(0)

if not cap.isOpened():
    raise RuntimeError("❌ Camera not found")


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


def mirror_if_left(points, handedness_label):
    if handedness_label == "Left":
        points[:, 0] *= -1
    return points


# =========================================================
# EXTRACT POSITIONS (🔥 КЛЮЧЕВОЕ)
# =========================================================

def extract_positions(results):

    if not results.multi_hand_landmarks:
        return None

    left_hand = np.zeros((21, 3), dtype=np.float32)
    right_hand = np.zeros((21, 3), dtype=np.float32)

    detected = 0

    for hand_lm, handed in zip(
        results.multi_hand_landmarks,
        results.multi_handedness
    ):
        pts = np.array(
            [[lm.x, lm.y, lm.z] for lm in hand_lm.landmark],
            dtype=np.float32
        )

        label = handed.classification[0].label

        pts = mirror_if_left(pts, label)
        pts = normalize_one_hand(pts)

        if label == "Left":
            left_hand = pts
        else:
            right_hand = pts

        detected += 1

    if detected != hands_required:
        return None

    # 🔥 фиксированный порядок
    pos = np.concatenate([
        left_hand.flatten(),
        right_hand.flatten()
    ])

    return pos.astype(np.float32)


# =========================================================
# UI
# =========================================================

def draw_text(frame, text, y=40, color=(0, 255, 0), scale=1):
    cv2.putText(
        frame,
        text,
        (20, y),
        cv2.FONT_HERSHEY_SIMPLEX,
        scale,
        color,
        2
    )


# =========================================================
# MAIN LOOP
# =========================================================

sample_count = 0

print("\n=== READY ===")
print("Press Q to exit\n")

while cap.isOpened() and sample_count < samples:

    # ---------------- COUNTDOWN ----------------
    for t in range(COUNTDOWN, 0, -1):
        start = time.time()

        while time.time() - start < 1:
            ret, frame = cap.read()
            if not ret:
                continue

            frame = cv2.flip(frame, 1)

            draw_text(frame, f"Start in {t}", 100, (0, 0, 255), 2)
            cv2.imshow("Collect Dynamic", frame)

            if cv2.waitKey(1) & 0xFF == ord('q'):
                cap.release()
                cv2.destroyAllWindows()
                exit()

    # ---------------- WARMUP ----------------
    for _ in range(WARMUP_FRAMES):
        cap.read()

    print(f"[INFO] Recording {sample_count+1}/{samples}")

    sequence = []
    aborted = False

    # =====================================================
    # RECORD
    # =====================================================

    while len(sequence) < SEQUENCE_LENGTH:

        start = time.time()

        ret, frame = cap.read()
        if not ret:
            continue

        frame = cv2.flip(frame, 1)

        rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
        results = hands.process(rgb)

        if results.multi_hand_landmarks:
            for h in results.multi_hand_landmarks:
                mp_draw.draw_landmarks(frame, h, mp_hands.HAND_CONNECTIONS)

        pos = extract_positions(results)

        if pos is None:
            draw_text(frame, "HAND LOST", 80, (0, 0, 255), 1.5)
            cv2.imshow("Collect Dynamic", frame)
            cv2.waitKey(500)

            aborted = True
            break

        # 🔥 ТОЛЬКО POS
        sequence.append(pos)

        draw_text(frame, "REC ●", 60, (0, 0, 255))
        draw_text(frame, f"{len(sequence)}/{SEQUENCE_LENGTH}", 110)

        cv2.imshow("Collect Dynamic", frame)

        if cv2.waitKey(1) & 0xFF == ord('q'):
            aborted = True
            break

        # FPS lock
        elapsed = time.time() - start
        sleep = FRAME_TIME - elapsed
        if sleep > 0:
            time.sleep(sleep)

    # =====================================================
    # SAVE
    # =====================================================

    if aborted:
        print("[SKIPPED]")
        continue

    sequence = np.array(sequence, dtype=np.float32)

    path = os.path.join(save_dir, f"{int(time.time())}.npy")
    np.save(path, sequence)

    print("[SAVED]", path, sequence.shape)

    sample_count += 1


# =========================================================
# CLEANUP
# =========================================================

cap.release()
cv2.destroyAllWindows()
hands.close()

print("\n[OK] Finished")