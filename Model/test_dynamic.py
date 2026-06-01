import cv2
import numpy as np
import mediapipe as mp

from dynamic_pipeline import DynamicPipeline


# =================================================
# INIT
# =================================================

pipeline = DynamicPipeline()

mp_hands = mp.solutions.hands
mp_draw = mp.solutions.drawing_utils

hands = mp_hands.Hands(
    static_image_mode=False,
    max_num_hands=2,
    min_detection_confidence=0.7,
    min_tracking_confidence=0.6
)

cap = cv2.VideoCapture(0)


# =================================================
# EXTRACT (как в collect)
# =================================================

def extract_keypoints(results):

    if not results.multi_hand_landmarks:
        return None, None

    keypoints = []
    handedness = []

    for hand_lm, handed in zip(
        results.multi_hand_landmarks,
        results.multi_handedness
    ):
        pts = np.array(
            [[lm.x, lm.y, lm.z] for lm in hand_lm.landmark],
            dtype=np.float32
        )

        label = handed.classification[0].label

        keypoints.append(pts.flatten())
        handedness.append(label)

    return keypoints, handedness


# =================================================
# LOOP
# =================================================

print("\n[INFO] Dynamic test started")
print("Press Q to exit\n")

while cap.isOpened():

    ret, frame = cap.read()
    if not ret:
        break

    frame = cv2.flip(frame, 1)

    rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    results = hands.process(rgb)

    # draw landmarks
    if results.multi_hand_landmarks:
        for h in results.multi_hand_landmarks:
            mp_draw.draw_landmarks(frame, h, mp_hands.HAND_CONNECTIONS)

    keypoints, handedness = extract_keypoints(results)

    # =================================================
    # PREDICT
    # =================================================

    result = pipeline.process_frame(keypoints, handedness)

    if result:
        text = f"{result['gesture']} ({result['confidence']:.2f})"
        cv2.putText(frame, text, (20, 50),
                    cv2.FONT_HERSHEY_SIMPLEX, 1,
                    (0, 255, 0), 2)

        print("[RESULT]", result)

    else:
        cv2.putText(frame, "Detecting...", (20, 50),
                    cv2.FONT_HERSHEY_SIMPLEX, 1,
                    (200, 200, 200), 2)

    cv2.imshow("Dynamic Test", frame)

    if cv2.waitKey(1) & 0xFF == ord("q"):
        break


# =================================================
# CLEANUP
# =================================================

cap.release()
hands.close()
cv2.destroyAllWindows()