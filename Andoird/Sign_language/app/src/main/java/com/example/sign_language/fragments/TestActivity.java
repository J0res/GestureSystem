package com.example.sign_language.fragments;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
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
import androidx.core.content.ContextCompat;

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

public class TestActivity extends AppCompatActivity {

    private ImageView questionImage;
    private Button optionA, optionB, optionC, optionD, nextQuestion;
    private TextView questionTimer, questionCount, question;
    private ProgressBar progressBar;

    private ArrayList<String> gestureNames;
    private ArrayList<String> gestureVideos;

    private ArrayList<Integer> usedIndexes = new ArrayList<>();
    private ArrayList<Integer> variants = new ArrayList<>();

    private final Random random = new Random();

    private String correctAnswerText;
    private boolean isAnswered = false;
    private boolean timeUp = false;

    private int count = 1;
    private int correctAnswer = 0;
    private int wrongAnswer = 0;
    private int timeAnswer = 0;
    private int totalQuestions;

    private QuizTimer quizTimer;
    private static final long TIMER = 15000;

    private boolean isVibrationOn;

    private Animation shakeAnimation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test);

        initViews();
        loadData();
        loadVibration();

        if (gestureNames == null || gestureNames.isEmpty()) {
            Toast.makeText(this, R.string.no_data_available, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        totalQuestions = Math.max(1, gestureNames.size() / 2);
        questionCount.setText(count + " / " + totalQuestions);

        setupTimer();
        generateQuestion();
        setListeners();
    }

    private void initViews() {
        questionImage = findViewById(R.id.video_question);
        optionA = findViewById(R.id.option_a);
        optionB = findViewById(R.id.option_b);
        optionC = findViewById(R.id.option_c);
        optionD = findViewById(R.id.option_d);
        nextQuestion = findViewById(R.id.next);
        questionTimer = findViewById(R.id.timer);
        questionCount = findViewById(R.id.count_question);
        question = findViewById(R.id.question);
        progressBar = findViewById(R.id.progressQuiz);

        shakeAnimation = AnimationUtils.loadAnimation(this, R.anim.shake);

        nextQuestion.setVisibility(View.GONE);
    }

    private void loadData() {
        gestureNames = GestureDataSingleton.getInstance().getNames();
        gestureVideos = GestureDataSingleton.getInstance().getVideos();
    }

    private void setupTimer() {
        quizTimer = new QuizTimer(TIMER, new QuizTimer.TimerListener() {
            @Override
            public void onTick(long millisLeft) {

                questionTimer.setText(quizTimer.formatTime(millisLeft));
                questionTimer.setTextColor(getColor(R.color.black));

                if (millisLeft <= 5000) {
                    questionTimer.startAnimation(shakeAnimation);
                    questionTimer.setTextColor(getColor(R.color.red));
                }
            }

            @Override
            public void onFinish() {
                timeUp = true;
                timeAnswer++;

                disableButtons();
                highlightCorrectAnswer();
                nextQuestion.setVisibility(View.VISIBLE);
            }
        });
    }

    private void generateQuestion() {

        resetUI();

        variants = getUniqueIndexes(gestureNames.size(), 4);

        int correctIndex = variants.get(random.nextInt(4));
        correctAnswerText = gestureNames.get(correctIndex);
        System.out.println(correctAnswerText);

        optionA.setText(gestureNames.get(variants.get(0)));
        optionB.setText(gestureNames.get(variants.get(1)));
        optionC.setText(gestureNames.get(variants.get(2)));
        optionD.setText(gestureNames.get(variants.get(3)));

        Glide.with(this)
                .load(gestureVideos.get(correctIndex))
                .into(questionImage);

        usedIndexes.add(correctIndex);

        updateProgress();
    }

    private ArrayList<Integer> getUniqueIndexes(int max, int count) {
        ArrayList<Integer> list = new ArrayList<>();

        while (list.size() < count) {
            int num = random.nextInt(max);

            if (!list.contains(num) && !usedIndexes.contains(num)) {
                list.add(num);
            }
        }

        return list;
    }


    private void checkAnswer(Button button) {

        if (isAnswered) return;

        isAnswered = true;
        quizTimer.pause();

        String selected = button.getText().toString();

        if (selected.equals(correctAnswerText)) {
            setButtonColor(button, R.color.green);
            correctAnswer++;
        } else {
            setButtonColor(button, R.color.red);
            highlightCorrectAnswer();
            wrongAnswer++;

            if (isVibrationOn) vibration();
        }

        disableButtons();
        nextQuestion.setVisibility(View.VISIBLE);
    }

    private void highlightCorrectAnswer() {

        if (optionA.getText().toString().equals(correctAnswerText))
            setButtonColor(optionA, R.color.green);

        if (optionB.getText().toString().equals(correctAnswerText))
            setButtonColor(optionB, R.color.green);

        if (optionC.getText().toString().equals(correctAnswerText))
            setButtonColor(optionC, R.color.green);

        if (optionD.getText().toString().equals(correctAnswerText))
            setButtonColor(optionD, R.color.green);
    }

    private void resetUI() {

        isAnswered = false;
        timeUp = false;

        resetButtonColors();
        enableButtons();

        nextQuestion.setVisibility(View.GONE);

        question.setText(R.string.choice);
        question.setTextColor(getColor(R.color.black));

        quizTimer.reset();
        quizTimer.start();
    }

    private void resetButtonColors() {
        setButtonColor(optionA, R.color.lavender);
        setButtonColor(optionB, R.color.lavender);
        setButtonColor(optionC, R.color.lavender);
        setButtonColor(optionD, R.color.lavender);
    }

    private void setButtonColor(Button button, int colorRes) {
        button.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, colorRes))
        );
    }

    private void disableButtons() {
        optionA.setEnabled(false);
        optionB.setEnabled(false);
        optionC.setEnabled(false);
        optionD.setEnabled(false);
    }

    private void enableButtons() {
        optionA.setEnabled(true);
        optionB.setEnabled(true);
        optionC.setEnabled(true);
        optionD.setEnabled(true);
    }

    private void updateProgress() {
        int progress = (count * 100) / totalQuestions;
        progressBar.setProgress(progress);
    }

    private void setListeners() {

        optionA.setOnClickListener(v -> checkAnswer(optionA));
        optionB.setOnClickListener(v -> checkAnswer(optionB));
        optionC.setOnClickListener(v -> checkAnswer(optionC));
        optionD.setOnClickListener(v -> checkAnswer(optionD));

        nextQuestion.setOnClickListener(v -> {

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

        int percent = (int) ((correctAnswer * 100.0) / totalQuestions);

        saveResult(percent);
        showResultDialog(percent);
    }

    private void saveResult(int percent) {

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
                    increaseUserLevel(userRef);
                    progress.setLevelRewarded(true);
                }

                topicRef.setValue(progress);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void increaseUserLevel(DatabaseReference userRef) {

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

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.previewdialog);

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCancelable(false);

        ProgressBar progressBar = dialog.findViewById(R.id.progressBarResult);
        TextView percentText = dialog.findViewById(R.id.percentResult);
        TextView correctText = dialog.findViewById(R.id.textCorrect);
        TextView wrongText = dialog.findViewById(R.id.textWrong);
        TextView timeText = dialog.findViewById(R.id.textTime);

        Button btnAgain = dialog.findViewById(R.id.btnReset);
        Button btnMenu = dialog.findViewById(R.id.btnEndTest);

        percentText.setText(percent + "%");

        correctText.setText(correctText.getText() + " " + correctAnswer);
        wrongText.setText(wrongText.getText() + " " + wrongAnswer);
        timeText.setText(timeText.getText() + " " + timeAnswer);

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

    private void loadVibration() {
        SharedPreferences sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        isVibrationOn = sp.getBoolean("isVibrate", true);
    }

    private void vibration() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) vibrator.vibrate(100);
    }

    @Override
    public void onBackPressed() {
        showExitDialog();
    }

    private void showExitDialog() {

        if (quizTimer != null && quizTimer.isRunning()) {
            quizTimer.pause();
        }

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

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }
}