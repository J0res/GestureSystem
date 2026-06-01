# =================================================
# train_static.py (FINAL • CONSISTENT • PRODUCTION)
# =================================================

import os
import numpy as np
import tensorflow as tf

from sklearn.model_selection import train_test_split
from sklearn.preprocessing import LabelEncoder
from sklearn.utils.class_weight import compute_class_weight
from tensorflow.keras.utils import to_categorical


# =================================================
# CONFIG
# =================================================

DATA_DIR = "data/static"

MODEL_PATH = "static_gesture_model.keras"
LABELS_PATH = "static_labels.npy"
MEAN_PATH = "static_mean.npy"
STD_PATH = "static_std.npy"

FEATURES_PER_HAND = 63
INPUT_SIZE = 126  # [Left, Right]

EPOCHS = 60
BATCH_SIZE = 16
TEST_SIZE = 0.2


# =================================================
# LOAD DATA
# =================================================

X = []
y = []

for gesture_id in sorted(os.listdir(DATA_DIR)):

    gesture_path = os.path.join(DATA_DIR, gesture_id)

    if not os.path.isdir(gesture_path):
        continue

    files = [f for f in os.listdir(gesture_path) if f.endswith(".npy")]

    if not files:
        print("[WARN] empty:", gesture_id)
        continue

    for file in files:

        path = os.path.join(gesture_path, file)

        try:
            data = np.load(path)
        except Exception:
            print("[ERROR] loading:", path)
            continue

        # =================================================
        # STRICT FORMAT CHECK
        # =================================================
        if data.shape[0] != INPUT_SIZE:
            print("[SKIP]", file, data.shape)
            continue

        if not np.isfinite(data).all():
            print("[SKIP NaN/Inf]", file)
            continue

        X.append(data.astype(np.float32))
        y.append(gesture_id)


if len(X) == 0:
    raise RuntimeError("❌ No valid data found")


X = np.array(X, dtype=np.float32)
y = np.array(y)

print("[INFO] Dataset shape:", X.shape)


# =================================================
# ENCODING
# =================================================

encoder = LabelEncoder()
y_encoded = encoder.fit_transform(y)

num_classes = len(encoder.classes_)
y_cat = to_categorical(y_encoded, num_classes)

print("[INFO] Classes:", encoder.classes_)


# =================================================
# SPLIT (NO LEAKAGE)
# =================================================

X_train, X_test, y_train, y_test, y_train_idx, y_test_idx = train_test_split(
    X,
    y_cat,
    y_encoded,
    test_size=TEST_SIZE,
    stratify=y_encoded,
    random_state=42
)


# =================================================
# NORMALIZATION (TRAIN ONLY)
# =================================================

mean = X_train.mean(axis=0, keepdims=True)
std = X_train.std(axis=0, keepdims=True) + 1e-6

X_train = (X_train - mean) / std
X_test  = (X_test  - mean) / std

np.save(MEAN_PATH, mean)
np.save(STD_PATH, std)

print("[INFO] Scaler saved")


# =================================================
# CLASS WEIGHTS
# =================================================

weights = compute_class_weight(
    class_weight="balanced",
    classes=np.unique(y_train_idx),
    y=y_train_idx
)

class_weights = {i: float(w) for i, w in enumerate(weights)}

print("[INFO] Class weights:", class_weights)


# =================================================
# MODEL
# =================================================

model = tf.keras.Sequential([

    tf.keras.layers.Input(shape=(INPUT_SIZE,)),

    # Можно убрать и сравнить
    tf.keras.layers.BatchNormalization(),

    tf.keras.layers.Dense(128, activation="relu"),
    tf.keras.layers.BatchNormalization(),
    tf.keras.layers.Dropout(0.3),

    tf.keras.layers.Dense(64, activation="relu"),
    tf.keras.layers.BatchNormalization(),
    tf.keras.layers.Dropout(0.2),

    tf.keras.layers.Dense(32, activation="relu"),
    tf.keras.layers.Dropout(0.1),

    tf.keras.layers.Dense(num_classes, activation="softmax")
])

model.compile(
    optimizer=tf.keras.optimizers.Adam(learning_rate=0.001),
    loss="categorical_crossentropy",
    metrics=[
        "accuracy",
        tf.keras.metrics.TopKCategoricalAccuracy(k=3, name="top3_acc")
    ]
)

model.summary()


# =================================================
# CALLBACKS
# =================================================

callbacks = [

    tf.keras.callbacks.EarlyStopping(
        monitor="val_loss",
        patience=10,
        restore_best_weights=True
    ),

    tf.keras.callbacks.ReduceLROnPlateau(
        monitor="val_loss",
        factor=0.5,
        patience=5,
        min_lr=1e-5
    )
]


# =================================================
# TRAIN
# =================================================

history = model.fit(
    X_train,
    y_train,
    validation_data=(X_test, y_test),
    epochs=EPOCHS,
    batch_size=BATCH_SIZE,
    class_weight=class_weights,
    callbacks=callbacks,
    shuffle=True,
    verbose=1
)


# =================================================
# EVALUATION (FIXED)
# =================================================

results = model.evaluate(X_test, y_test, verbose=0)

print("\n[RESULTS]")
for name, value in zip(model.metrics_names, results):
    print(f"{name}: {round(value, 4)}")


# =================================================
# SAVE
# =================================================

model.save(MODEL_PATH)
np.save(LABELS_PATH, encoder.classes_)

print("\n[OK] Model saved:", MODEL_PATH)
print("[OK] Labels saved:", LABELS_PATH)
print("[OK] Scaler saved:", MEAN_PATH, STD_PATH)