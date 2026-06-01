package com.example.sign_language.fragments;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.View;
import android.view.Window;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.sign_language.MainActivity;
import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureDataSingleton;
import com.example.sign_language.adapter.LocaleManager;
import com.example.sign_language.adapter.SelectedTopicSingleton;
import com.example.sign_language.adapter.TopicProgress;
import com.example.sign_language.auxiliary.QuizTimer;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.Random;

public class TestImageActivity extends AppCompatActivity {

    private ImageView optionA, optionB;
    private TextView timerText, questionCount, question, questionName;
    private Button nextBtn;

    private ArrayList<String> gestureNames;
    private ArrayList<String> gestureVideos;

    private ArrayList<Integer> usedIndexes = new ArrayList<>();
    private ArrayList<Integer> variants = new ArrayList<>();

    private Random random = new Random();

    private String correctAnswer;
    private boolean isAnswered = false;
    private boolean timeUp = false;

    private Animation shakeAnimation;

    private int count = 1;
    private int correct = 0;
    private int wrong = 0;
    private int timeAnswers = 0;
    private int totalQuestions;

    private QuizTimer quizTimer;
    private static final long TIMER = 15000;

    private boolean isVibrationOn;

    private Dialog dialog;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_image);

        initViews();
        loadData();
        loadVibration();

        if (gestureNames.isEmpty()) {
            Toast.makeText(this, R.string.no_data_available, Toast.LENGTH_SHORT).show();
            return;
        }

        totalQuestions = Math.max(1, gestureNames.size() / 2);
        questionCount.setText(count + " / " + totalQuestions);

        setupTimer();
        generateQuestion();
        setListeners();
    }

    private void initViews() {
        optionA = findViewById(R.id.option_a);
        optionB = findViewById(R.id.option_b);
        timerText = findViewById(R.id.timer);
        questionCount = findViewById(R.id.count_question);
        question = findViewById(R.id.question);
        questionName = findViewById(R.id.questionImage);
        nextBtn = findViewById(R.id.next);

        shakeAnimation = AnimationUtils.loadAnimation(this, R.anim.shake);

        nextBtn.setVisibility(View.GONE);
    }

    private void loadData() {
        gestureNames = GestureDataSingleton.getInstance().getNames();
        gestureVideos = GestureDataSingleton.getInstance().getVideos();
    }

    private void setupTimer() {
        quizTimer = new QuizTimer(TIMER, new QuizTimer.TimerListener() {
            @Override
            public void onTick(long millisLeft) {

                timerText.setText(quizTimer.formatTime(millisLeft));

                if (millisLeft <= 5000) {
                    timerText.startAnimation(shakeAnimation);
                    timerText.setTextColor(getColor(R.color.red));
                }
            }

            @Override
            public void onFinish() {
                timeUp = true;
                timeAnswers++;

                disableButtons();
                highlightCorrect();

                nextBtn.setVisibility(View.VISIBLE);

                if (isVibrationOn) vibration();
            }
        });

        quizTimer.start();
    }

    private void generateQuestion() {

        resetUI();

        variants = getUniqueIndexes(gestureNames.size(), 2);

        int correctIndex = variants.get(random.nextInt(2));

        correctAnswer = gestureNames.get(correctIndex);

        Glide.with(this).load(gestureVideos.get(variants.get(0))).into(optionA);
        Glide.with(this).load(gestureVideos.get(variants.get(1))).into(optionB);

        optionA.setContentDescription(gestureNames.get(variants.get(0)));
        optionB.setContentDescription(gestureNames.get(variants.get(1)));

        questionName.setText(questionName.getText() + " " + correctAnswer);

        usedIndexes.add(correctIndex);
    }

    private ArrayList<Integer> getUniqueIndexes(int max, int count) {
        ArrayList<Integer> list = new ArrayList<>();

        if (max < count) return list;

        while (list.size() < count) {
            int num = random.nextInt(max);

            if (!list.contains(num) && !usedIndexes.contains(num)) {
                list.add(num);
            }
        }

        return list;
    }

    private void checkAnswer(ImageView view) {

        if (isAnswered) return;

        isAnswered = true;
        quizTimer.pause();

        String selected = view.getContentDescription().toString();

        if (selected.equals(correctAnswer)) {
            view.setBackgroundResource(R.drawable.item_theme_correct);
            correct++;
        } else {
            view.setBackgroundResource(R.drawable.item_theme_incorrect);
            wrong++;

            highlightCorrect();

            if (isVibrationOn) vibration();
        }

        disableButtons();
        nextBtn.setVisibility(View.VISIBLE);
    }

    private void highlightCorrect() {

        if (optionA.getContentDescription().equals(correctAnswer)) {
            optionA.setBackgroundResource(R.drawable.item_theme_correct);
        } else {
            optionB.setBackgroundResource(R.drawable.item_theme_correct);
        }
    }

    private void resetUI() {

        isAnswered = false;
        timeUp = false;

        optionA.setEnabled(true);
        optionB.setEnabled(true);

        optionA.setBackgroundResource(R.drawable.item_theme_neutral);
        optionB.setBackgroundResource(R.drawable.item_theme_neutral);

        nextBtn.setVisibility(View.GONE);

        questionName.setText(R.string.test_name_title);

        quizTimer.reset();
        quizTimer.start();
    }

    private void disableButtons() {
        optionA.setEnabled(false);
        optionB.setEnabled(false);
    }

    private void setListeners() {

        optionA.setOnClickListener(v -> checkAnswer(optionA));
        optionB.setOnClickListener(v -> checkAnswer(optionB));

        nextBtn.setOnClickListener(v -> {

            if (count >= totalQuestions) {
                finishTest();
                return;
            }

            count++;
            questionCount.setText(count + " / " + totalQuestions);

            generateQuestion();
        });
    }

    private void finishTest() {

        int percent = (int) ((correct * 100.0) / totalQuestions);

        saveResultToFirebase(percent);

        showResultDialog(percent);
    }

    private void saveResultToFirebase(int percent) {

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String topic = SelectedTopicSingleton.getInstance().getSelectedTopic();

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId);

        DatabaseReference topicRef = userRef
                .child("topicProgress")
                .child(topic);

        topicRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                TopicProgress progress;

                if (snapshot.exists()) {
                    progress = snapshot.getValue(TopicProgress.class);
                    if (progress == null) progress = new TopicProgress(percent);
                    else progress.update(percent);
                } else {
                    progress = new TopicProgress(percent);
                }

                if (progress.getBestScore() >= 80 && !progress.isLevelRewarded()) {
                    checkAndIncreaseLevel(userRef);
                    progress.setLevelRewarded(true);
                }

                topicRef.setValue(progress);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkAndIncreaseLevel(DatabaseReference userRef) {

        userRef.child("level")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        int level = 1;

                        try {
                            level = Integer.parseInt(snapshot.getValue(String.class));
                        } catch (Exception ignored) {}

                        level++;

                        userRef.child("level").setValue(String.valueOf(level));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void showResultDialog(int percent) {

        dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.previewdialog);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCancelable(false);

        ProgressBar progressBar = dialog.findViewById(R.id.progressBarResult);
        TextView percentText = dialog.findViewById(R.id.percentResult);
        TextView correctText = dialog.findViewById(R.id.textCorrect);
        TextView wrongText = dialog.findViewById(R.id.textWrong);
        TextView timeText = dialog.findViewById(R.id.textTime);

        percentText.setText(percent + "%");
        correctText.setText(correctText.getText() + " " + correct);
        wrongText.setText(wrongText.getText() + " " + wrong);
        timeText.setText(timeText.getText() + " " + timeAnswers);

        Button btnAgain = dialog.findViewById(R.id.btnReset);
        Button btnMenu = dialog.findViewById(R.id.btnEndTest);

        animateProgress(progressBar, percent);

        btnAgain.setOnClickListener(v -> {
            dialog.dismiss();

            Intent intent = new Intent(this, ListActivity.class);
            intent.putExtra("selectionTopic",
                    SelectedTopicSingleton.getInstance().getSelectedTopic());
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        btnMenu.setOnClickListener(v -> {
            dialog.dismiss();

            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        dialog.show();
    }

    @Override
    public void onBackPressed() {
        showExitDialog();
    }

    private void animateProgress(ProgressBar progressBar, int target) {

        progressBar.setProgress(0);

        new Thread(() -> {
            for (int i = 0; i <= target; i++) {

                int finalI = i;

                runOnUiThread(() -> progressBar.setProgress(finalI));

                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void showExitDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.endviewdialog);

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCancelable(false);

        Button btnExit = dialog.findViewById(R.id.btnExitTest);
        Button btnResume = dialog.findViewById(R.id.btnResumeTest);

        btnExit.setOnClickListener(v -> {

            dialog.dismiss();

            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        btnResume.setOnClickListener(v -> {

            dialog.dismiss();

            if (quizTimer != null) {
                quizTimer.start();
            }
        });

        dialog.show();
    }

    private void loadVibration() {
        SharedPreferences sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        isVibrationOn = sp.getBoolean("isVibrate", true);
    }

    private void vibration() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(100);
        }
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }
}