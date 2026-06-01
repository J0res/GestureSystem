# =================================================
# train_dynamic.py (FINAL • NO LEAKAGE • CLEAN)
# =================================================

import os
import numpy as np
import tensorflow as tf
from sklearn.model_selection import train_test_split
from sklearn.utils.class_weight import compute_class_weight
from tensorflow.keras.utils import to_categorical


# =================================================
# CONFIG
# =================================================

DATA_DIR = "data/dynamic"

MODEL_PATH = "dynamic_gesture_model.keras"
LABELS_PATH = "dynamic_labels.npy"
MEAN_PATH = "dynamic_mean.npy"
STD_PATH = "dynamic_std.npy"

EPOCHS = 80
BATCH_SIZE = 16
TEST_SIZE = 0.2

FEATURES_PER_HAND = 63
MAX_HANDS = 2
POS_FEATURES = FEATURES_PER_HAND * MAX_HANDS   # 126
NUM_FEATURES = POS_FEATURES              # 252


# =================================================
# LOAD DATA
# =================================================

X = []
y = []
labels = []

gesture_names = sorted(os.listdir(DATA_DIR))
print("[INFO] Found gestures:", gesture_names)

sequence_length = None

for idx, gesture in enumerate(gesture_names):

    folder = os.path.join(DATA_DIR, gesture)

    if not os.path.isdir(folder):
        continue

    files = [f for f in os.listdir(folder) if f.endswith(".npy")]

    if not files:
        print("[WARN] empty:", gesture)
        continue

    labels.append(gesture)

    for file in files:

        path = os.path.join(folder, file)
        seq = np.load(path)

        # 🔥 проверка формы
        if sequence_length is None:
            sequence_length = seq.shape[0]
            print("[INFO] sequence length:", sequence_length)

        if seq.shape != (sequence_length, NUM_FEATURES):
            print("[SKIP SHAPE]", file, seq.shape)
            continue

        # 🔥 проверка NaN / Inf
        if not np.isfinite(seq).all():
            print("[SKIP NaN]", file)
            continue

        X.append(seq)
        y.append(idx)


if len(X) == 0:
    raise RuntimeError("No data found")

X = np.array(X, dtype=np.float32)
y = np.array(y, dtype=np.int32)

print("[INFO] Dataset:", X.shape)


# =================================================
# ONE HOT
# =================================================

num_classes = len(labels)
y_cat = to_categorical(y, num_classes)


# =================================================
# SPLIT (🔥 ДО нормализации)
# =================================================

X_train, X_test, y_train, y_test, y_train_idx, y_test_idx = train_test_split(
    X,
    y_cat,
    y,
    test_size=TEST_SIZE,
    stratify=y,
    random_state=42
)

print("[INFO] Train:", X_train.shape)
print("[INFO] Test :", X_test.shape)


# =================================================
# NORMALIZATION (🔥 ТОЛЬКО TRAIN)
# =================================================

mean = X_train.mean(axis=(0, 1), keepdims=True)
std = X_train.std(axis=(0, 1), keepdims=True) + 1e-6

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

class_weights = {i: w for i, w in enumerate(weights)}
print("[INFO] Class weights:", class_weights)


# =================================================
# MODEL (LSTM)
# =================================================

model = tf.keras.Sequential([

    tf.keras.layers.Input(shape=(sequence_length, NUM_FEATURES)),

    tf.keras.layers.LayerNormalization(),

    # --- Temporal ---
    tf.keras.layers.Bidirectional(tf.keras.layers.LSTM(128, return_sequences=True)),
    tf.keras.layers.SpatialDropout1D(0.2),

    tf.keras.layers.Bidirectional(tf.keras.layers.LSTM(96)),
    tf.keras.layers.Dropout(0.3),

    # --- Classifier ---
    tf.keras.layers.Dense(128, activation="relu"),
    tf.keras.layers.BatchNormalization(),
    tf.keras.layers.Dropout(0.3),

    tf.keras.layers.Dense(num_classes, activation="softmax")
])


optimizer = tf.keras.optimizers.Adam(
    learning_rate=3e-4,
    clipnorm=1.0
)

model.compile(
    optimizer=optimizer,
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
        patience=12,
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

def augment_sequence(seq):
    noise = np.random.normal(0, 0.005, seq.shape)
    return seq + noise

X_train = np.array([augment_sequence(s) for s in X_train])

model.fit(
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
# EVALUATION
# =================================================

results = model.evaluate(X_test, y_test, verbose=0)

loss = results[0]
acc = results[1]
top3 = results[2]

print("\nFinal accuracy:", round(acc, 4))
print("Top-3 accuracy :", round(top3, 4))


# =================================================
# SAVE
# =================================================

model.save(MODEL_PATH)
np.save(LABELS_PATH, np.array(labels))

print("[OK] Model saved:", MODEL_PATH)
print("[OK] Labels saved:", LABELS_PATH)
print("[OK] Scaler saved:", MEAN_PATH, STD_PATH)