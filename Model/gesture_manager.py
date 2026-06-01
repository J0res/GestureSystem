import time
import numpy as np

from gesture_pipeline_1 import GesturePipeline
from dynamic_pipeline import DynamicPipeline


class GestureManager:

    def __init__(self):

        self.static = GesturePipeline()
        self.dynamic = DynamicPipeline()

        self.state = "IDLE"

        self.prev_keypoints = None

        self.motion_start_time = None
        self.dynamic_start_time = 0.0
        self.stable_start_time = None
        self.last_motion_time = None

        self.motion_buffer = []

        self.last_left = None
        self.last_right = None
        self.last_seen_time = 0

        self.MOTION_THRESHOLD = 0.02
        self.MOTION_GRACE_TIME = 0.12   
        self.STABLE_TIME = 0.3
        self.MAX_DYNAMIC_TIME = 4.5

        self.HANDS_TTL = 0.2 

        self.MOTION_BUFFER_SIZE = 7


    def get_stable_hands(self, keypoints, handedness):

        now = time.time()

        left = None
        right = None

        for hand, label in zip(keypoints, handedness):
            if label == "Left":
                left = hand
            else:
                right = hand

        if left is not None:
            self.last_left = left
            self.last_seen_time = now
        elif self.last_left is not None and (now - self.last_seen_time < self.HANDS_TTL):
            left = self.last_left

        if right is not None:
            self.last_right = right
            self.last_seen_time = now
        elif self.last_right is not None and (now - self.last_seen_time < self.HANDS_TTL):
            right = self.last_right

        kp = []
        hd = []

        if left is not None:
            kp.append(left)
            hd.append("Left")

        if right is not None:
            kp.append(right)
            hd.append("Right")

        if len(kp) == 0:
            return None, None

        return kp, hd


    def flatten_keypoints(self, keypoints, handedness):

        if keypoints is None:
            return None

        left = np.zeros(63, dtype=np.float32)
        right = np.zeros(63, dtype=np.float32)

        for hand, label in zip(keypoints, handedness):
            if label == "Left":
                left = hand
            else:
                right = hand

        return np.concatenate([left, right])


    def detect_motion(self, keypoints, handedness):

        flat = self.flatten_keypoints(keypoints, handedness)

        if flat is None:
            self.prev_keypoints = None
            return False

        if self.prev_keypoints is None:
            self.prev_keypoints = flat
            return False

        delta = np.abs(flat - self.prev_keypoints)

        mean_diff = np.mean(delta)
        max_diff = np.max(delta)

        self.prev_keypoints = flat

        moving = (
            mean_diff > self.MOTION_THRESHOLD or
            max_diff > 0.06
        )

        if moving:
            self.last_motion_time = time.time()

        return moving


    def reset(self):

        self.state = "IDLE"
        self.prev_keypoints = None
        self.motion_start_time = None
        self.stable_start_time = None
        self.last_motion_time = None

        self.motion_buffer.clear()

        self.dynamic.reset()

        self.last_left = None
        self.last_right = None


    def process_frame(self, keypoints, handedness):

        now = time.time()

        if keypoints is None:
            self.reset()
            return None

        # 🔥 стабилизация
        keypoints, handedness = self.get_stable_hands(keypoints, handedness)

        if keypoints is None:
            self.reset()
            return None

        # =================================================
        # DYNAMIC
        # =================================================
        if self.state == "DYNAMIC":

            result = self.dynamic.process_frame(keypoints, handedness)

            if result:
                self.reset()
                return result

            if now - self.dynamic_start_time > self.MAX_DYNAMIC_TIME:
                self.reset()

            return None

        # =================================================
        # IDLE
        # =================================================
        moving = self.detect_motion(keypoints, handedness)

        # ------------------ MOVING ------------------
        if moving:

            self.stable_start_time = None

            self.motion_buffer.append((keypoints, handedness))
            if len(self.motion_buffer) > self.MOTION_BUFFER_SIZE:
                self.motion_buffer.pop(0)

            if self.motion_start_time is None:
                self.motion_start_time = now

            elif now - self.motion_start_time >= self.MOTION_GRACE_TIME:

                self.state = "DYNAMIC"
                self.dynamic_start_time = now

                self.dynamic.reset()

                for kp, hd in self.motion_buffer:
                    self.dynamic.process_frame(kp, hd)

                self.motion_buffer.clear()

            return None

        # ------------------ STATIC ------------------
        else:

            self.motion_start_time = None
            self.motion_buffer.clear()

            if self.stable_start_time is None:
                self.stable_start_time = now

            # анти-шум после движения
            if self.last_motion_time is not None:
                if now - self.last_motion_time < 0.4:
                    return None

            if now - self.stable_start_time >= self.STABLE_TIME:
                return self.static.process_frame(keypoints, handedness)

        return None