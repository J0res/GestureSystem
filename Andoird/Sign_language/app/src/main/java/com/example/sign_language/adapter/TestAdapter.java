package com.example.sign_language.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;
import com.example.sign_language.model.TestModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TestAdapter extends RecyclerView.Adapter<TestAdapter.TestViewHolder> {

    private final List<TestModel> tests = new ArrayList<>();

    public TestAdapter(List<TestModel> tests) {
        updateData(tests);
    }

    public void updateData(List<TestModel> newData) {

        tests.clear();

        if (newData == null || newData.isEmpty()) {
            notifyDataSetChanged();
            return;
        }

        tests.addAll(newData);

        Collections.sort(tests, (a, b) ->
                Integer.compare(b.getBestScore(), a.getBestScore())
        );

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.each_test, parent, false);

        return new TestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TestViewHolder holder, int position) {

        TestModel test = tests.get(position);

        String topic = test.getTopic();
        int bestScore = test.getBestScore();
        int attempts = test.getAttempts();

        holder.nameTest.setText(topic);

        holder.valueTest.setText(bestScore + "%");

        holder.progressBar.setProgress(bestScore);

        holder.attempts.setText(R.string.attempts_print);
        holder.attempts.setText(holder.attempts.getText() + ": " + attempts);

        if (bestScore >= 80) {
            holder.valueTest.setTextColor(Color.parseColor("#4CAF50"));
        } else if (bestScore >= 50) {
            holder.valueTest.setTextColor(Color.parseColor("#FFC107"));
        } else {
            holder.valueTest.setTextColor(Color.parseColor("#F44336"));
        }
    }

    @Override
    public int getItemCount() {
        return tests.size();
    }

    static class TestViewHolder extends RecyclerView.ViewHolder {

        TextView nameTest;
        TextView valueTest;
        TextView attempts;
        ProgressBar progressBar;

        public TestViewHolder(@NonNull View itemView) {
            super(itemView);

            nameTest = itemView.findViewById(R.id.nameTextView);
            valueTest = itemView.findViewById(R.id.valueTextView);
            attempts = itemView.findViewById(R.id.attemptsTextView);
            progressBar = itemView.findViewById(R.id.progressBar);
        }
    }
}