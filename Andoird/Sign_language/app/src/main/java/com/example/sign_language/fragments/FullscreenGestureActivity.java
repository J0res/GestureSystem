package com.example.sign_language.fragments;

import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.sign_language.R;

public class FullscreenGestureActivity extends AppCompatActivity {

    private ImageView imageView;
    private TextView nameText;
    private ImageButton btnClose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        setContentView(R.layout.activity_fullscreen_gesture);

        imageView = findViewById(R.id.full_image);
        nameText = findViewById(R.id.full_name);
        btnClose = findViewById(R.id.btn_close);

        String video = getIntent().getStringExtra("video");
        String name = getIntent().getStringExtra("name");

        nameText.setText(name);

        Glide.with(this)
                .load(video)
                .into(imageView);

        btnClose.setOnClickListener(v -> finish());
    }
}