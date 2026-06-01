# =========================================================
# server.py (FINAL • PRODUCTION • STABLE STREAM)
# =========================================================

from fastapi import FastAPI, WebSocket, WebSocketDisconnect
import json
import numpy as np
import time
import traceback

from gesture_manager import GestureManager

app = FastAPI()


# =========================================================
# CONFIG
# =========================================================

PROCESS_EVERY_N_FRAMES = 1
DEBUG = True

MAX_MESSAGE_SIZE = 10_000
PING_INTERVAL = 10

RESULT_COOLDOWN = 0.8
MIN_CONFIDENCE = 0.6

# 🔥 NEW (важно)
FRAME_TIMEOUT = 0.25   # сколько терпим отсутствие рук


# =========================================================
# PARSE INPUT
# =========================================================

def parse_message(message):

    keypoints = message.get("keypoints")
    handedness = message.get("handedness")

    if keypoints is None or handedness is None:
        return None, None

    try:
        parsed_kp = []
        parsed_hd = []

        for hand, label in zip(keypoints, handedness):

            arr = np.asarray(hand, dtype=np.float32)

            if arr.size != 63:
                continue

            if label not in ["Left", "Right"]:
                continue

            parsed_kp.append(arr)
            parsed_hd.append(label)

        if len(parsed_kp) == 0:
            return None, None

        return parsed_kp, parsed_hd

    except:
        return None, None


# =========================================================
# WEBSOCKET
# =========================================================

@app.websocket("/ws")
async def websocket_endpoint(websocket: WebSocket):

    await websocket.accept()
    print("[INFO] Client connected")

    manager = GestureManager()

    frame_counter = 0
    last_ping = time.time()
    last_time = time.time()
    fps = 0

    last_sent_time = 0
    last_gesture = None

    # 🔥 NEW
    last_valid_frame_time = time.time()

    try:
        while True:

            # -----------------------------------------
            # RECEIVE
            # -----------------------------------------
            raw = await websocket.receive_text()

            if len(raw) > MAX_MESSAGE_SIZE:
                continue

            try:
                message = json.loads(raw)
            except:
                continue

            frame_counter += 1

            # -----------------------------------------
            # FPS
            # -----------------------------------------
            now = time.time()
            dt = now - last_time
            last_time = now

            if dt > 0:
                fps = 0.9 * fps + 0.1 * (1.0 / dt)

            # -----------------------------------------
            # THROTTLING
            # -----------------------------------------
            if frame_counter % PROCESS_EVERY_N_FRAMES != 0:
                continue

            # -----------------------------------------
            # PARSE
            # -----------------------------------------
            keypoints, handedness = parse_message(message)

            # 🔥 ВАЖНО: не сразу reset
            if keypoints is not None:
                last_valid_frame_time = now
            else:
                # если долго нет рук — сбрасываем
                if now - last_valid_frame_time > FRAME_TIMEOUT:
                    manager.reset()
                continue

            # -----------------------------------------
            # PROCESS
            # -----------------------------------------
            result = manager.process_frame(keypoints, handedness)

            # -----------------------------------------
            # SEND RESULT
            # -----------------------------------------
            if result:

                gesture = result["gesture"]
                confidence = float(result["confidence"])

                # фильтр уверенности
                if confidence < MIN_CONFIDENCE:
                    continue

                # анти-спам
                if (
                    gesture == last_gesture and
                    now - last_sent_time < RESULT_COOLDOWN
                ):
                    continue

                response = {
                    "type": result["type"],
                    "gesture": gesture,
                    "confidence": confidence
                }

                await websocket.send_text(json.dumps(response))

                last_sent_time = now
                last_gesture = gesture

                if DEBUG:
                    print("[RESULT]", response)

            # -----------------------------------------
            # DEBUG
            # -----------------------------------------
            if DEBUG and frame_counter % 30 == 0:
                print(f"[FPS] {round(fps, 1)}")

            # -----------------------------------------
            # PING
            # -----------------------------------------
            if now - last_ping > PING_INTERVAL:
                try:
                    await websocket.send_text(json.dumps({"type": "ping"}))
                except:
                    break
                last_ping = now

    except WebSocketDisconnect:
        print("[INFO] Client disconnected")

    except Exception:
        print("[SERVER ERROR]")
        traceback.print_exc()

    finally:
        print("[INFO] Connection closed")