package com.example.sign_language.fragments;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.Window;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.*;

import com.bumptech.glide.Glide;
import com.example.sign_language.MainActivity;
import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureDataSingleton;
import com.example.sign_language.adapter.LocaleManager;
import com.example.sign_language.adapter.SelectedTopicSingleton;
import com.example.sign_language.adapter.TopicProgress;
import com.example.sign_language.auxiliary.QuizTimer;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Random;

public class TestInputActivity extends AppCompatActivity {

    private ImageView questionImage;
    private Button checkAnswer, nextQuestion;
    private TextView questionTimer, questionCount, question, printAnswer;
    private EditText answerInput;

    private ArrayList<String> gestureNames;
    private ArrayList<String> gestureVideos;

    private ArrayList<Integer> usedIndexes = new ArrayList<>();
    private Random random = new Random();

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
    private Dialog dialog;

    private Animation shakeAnimation;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_input);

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
        questionImage = findViewById(R.id.video_question);
        checkAnswer = findViewById(R.id.check_answer);
        nextQuestion = findViewById(R.id.next);
        questionTimer = findViewById(R.id.timer);
        questionCount = findViewById(R.id.count_question);
        question = findViewById(R.id.question);
        printAnswer = findViewById(R.id.printAnswer);
        answerInput = findViewById(R.id.answer);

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

                disableInput();
                showAnswer(false);

                nextQuestion.setVisibility(View.VISIBLE);
            }
        });

        quizTimer.start();
    }

    private void generateQuestion() {

        resetUI();

        int index;
        do {
            index = random.nextInt(gestureNames.size());
        } while (usedIndexes.contains(index));

        usedIndexes.add(index);

        correctAnswerText = gestureNames.get(index);
        System.out.println(correctAnswerText);

        Glide.with(this)
                .load(gestureVideos.get(index))
                .into(questionImage);
    }

    private void checkAnswer() {

        if (isAnswered) return;

        isAnswered = true;
        quizTimer.pause();

        String userAnswer = answerInput.getText().toString().trim();

        if (userAnswer.equalsIgnoreCase(correctAnswerText)) {

            correctAnswer++;
            showAnswer(true);

        } else {

            wrongAnswer++;
            showAnswer(false);

            if (isVibrationOn) vibration();
        }

        disableInput();
        nextQuestion.setVisibility(View.VISIBLE);
    }

    private void showAnswer(boolean correct) {

        question.setText(R.string.test_print_title);
        question.setText(question.getText() + " " + correctAnswerText);

        if (timeUp) {
            printAnswer.setText(R.string.time_up);
            printAnswer.setTextColor(getColor(R.color.red));
        } else if (correct) {
            printAnswer.setText(R.string.correct_answer_print);
            printAnswer.setTextColor(getColor(R.color.green));
        } else {
            printAnswer.setText(R.string.correct_wrong_print);
            printAnswer.setTextColor(getColor(R.color.red));
        }

        printAnswer.setVisibility(View.VISIBLE);
    }

    private void resetUI() {

        isAnswered = false;
        timeUp = false;

        answerInput.setText("");
        answerInput.setEnabled(true);

        printAnswer.setVisibility(View.INVISIBLE);
        checkAnswer.setEnabled(true);
        question.setText(R.string.test_name_title);

        nextQuestion.setVisibility(View.GONE);

        quizTimer.reset();
        quizTimer.start();
    }

    private void disableInput() {
        answerInput.setEnabled(false);
        checkAnswer.setEnabled(false);
    }

    private void setListeners() {

        checkAnswer.setOnClickListener(v -> checkAnswer());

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

    private void loadVibration() {
        SharedPreferences sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        isVibrationOn = sp.getBoolean("isVibrate", true);
    }

    private void vibration() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) vibrator.vibrate(100);
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }
}