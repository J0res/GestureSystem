package com.example.sign_language.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureDataSingleton;
import com.example.sign_language.fragments.TestActivity;
import com.example.sign_language.fragments.TestImageActivity;
import com.example.sign_language.fragments.TestInputActivity;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class TestBottomSheet extends BottomSheetDialogFragment {

    private LinearLayout container;
    private String topicTitle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        if (getArguments() != null) {
            topicTitle = getArguments().getString("topicTitle");
        }

        View view = inflater.inflate(R.layout.bottom_sheet_test, container, false);

        this.container = view.findViewById(R.id.container_tests);

        setupItems(inflater);

        return view;
    }

    private void setupItems(LayoutInflater inflater) {

        int gestureCount = GestureDataSingleton.getInstance().getNames().size();

        addItem(inflater,
                R.drawable.test,
                getString(R.string.test_quiz),
                getString(R.string.test_quiz_desc),
                TestActivity.class,
                gestureCount > 4
        );

        addItem(inflater,
                R.drawable.testchoose,
                getString(R.string.test_choice),
                getString(R.string.test_choice_desc),
                TestImageActivity.class,
                gestureCount >= 2
        );

        addItem(inflater,
                R.drawable.testinput,
                getString(R.string.test_input),
                getString(R.string.test_input_desc),
                TestInputActivity.class,
                gestureCount >= 1
        );

        addItem(inflater,
                R.drawable.ic_photo,
                getString(R.string.test_recognition),
                getString(R.string.test_recognition_desc),
                TestRecognitionActivity.class,
                gestureCount >= 1
        );
    }

    private void addItem(LayoutInflater inflater,
                         int icon,
                         String title,
                         String description,
                         Class<?> activityClass,
                         boolean isEnabled) {

        View item = inflater.inflate(R.layout.item_test, container, false);

        ImageView iconView = item.findViewById(R.id.test_icon);
        TextView titleView = item.findViewById(R.id.test_title);
        TextView descView = item.findViewById(R.id.test_description);

        iconView.setImageResource(icon);
        titleView.setText(title);
        descView.setText(description);

        if (!isEnabled) {
            item.setAlpha(0.4f);
            item.setEnabled(false);

            item.setOnClickListener(v -> {
                Toast.makeText(getContext(),
                        getString(R.string.not_enough_data),
                        Toast.LENGTH_SHORT).show();
            });

        } else {
            item.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), activityClass);
                intent.putExtra("topicTitle", topicTitle);
                startActivity(intent);
                dismiss();
            });
        }

        container.addView(item);
    }
}