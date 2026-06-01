package com.example.sign_language.fragments;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureDataSingleton;
import com.example.sign_language.adapter.GestureListAdapter;
import com.example.sign_language.adapter.LocaleManager;
import com.example.sign_language.auxiliary.HintsDialog;
import com.example.sign_language.model.GestureModel;
import com.example.sign_language.viewmodel.GestureViewModel;

import java.util.ArrayList;
import java.util.List;

public class ListActivity extends AppCompatActivity {

    private ImageButton btnBack, btnHints;
    private Button btnTest;
    private TextView title;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;

    private GestureViewModel viewModel;
    private GestureListAdapter adapter;

    private Dialog dialog;
    private HintsDialog hintsDialog;

    private String topicTitle, selectionTopic;
    private String currentLang;

    private int gestureCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LocaleManager.loadLocale(this);

        setContentView(R.layout.activity_list);

        currentLang = LocaleManager.getCurrentLanguage(this);

        initViews();
        initData();
        setupRecycler();
        setupListeners();
        observeData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        btnHints = findViewById(R.id.btn_hints);
        btnTest = findViewById(R.id.btn_test);
        title = findViewById(R.id.name_topic);
        recyclerView = findViewById(R.id.listRecyclerview);
        progressBar = findViewById(R.id.ListProgressbar);
    }

    private void initData() {

        topicTitle = getIntent().getStringExtra("topicTitle");
        selectionTopic = getIntent().getStringExtra("selectionTopic");

        if (selectionTopic == null || selectionTopic.trim().isEmpty()) {
            Toast.makeText(this, R.string.theme_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        int resId = getResources().getIdentifier(
                "topic_" + selectionTopic,
                "string",
                getPackageName()
        );

        if (resId != 0) {
            title.setText(getString(resId));
        } else {
            title.setText(selectionTopic);
        }

        viewModel = new ViewModelProvider(this).get(GestureViewModel.class);

        viewModel.loadGestures(selectionTopic);
    }


    private void setupRecycler() {

        recyclerView.setHasFixedSize(true);

        LinearLayoutManager layoutManager =
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);

        recyclerView.setLayoutManager(layoutManager);

        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(recyclerView);

        SharedPreferences prefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        String lang = prefs.getString("isLanguage", "ky");

        adapter = new GestureListAdapter(this);
        adapter.setLanguage(lang);

        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener((gesture, position) -> {

            Intent intent = new Intent(ListActivity.this, FullscreenGestureActivity.class);
            intent.putExtra("video", gesture.getVideo());
            intent.putExtra("name", gesture.getName(currentLang));

            startActivity(intent);
        });
    }

    private void setupListeners() {

        btnBack.setOnClickListener(v -> finish());

        btnHints.setOnClickListener(v -> {
            hintsDialog = new HintsDialog(this);
            hintsDialog.setMoveDescription(getString(R.string.Description_hints));
            hintsDialog.setMoveImage(R.drawable.movelist);
            hintsDialog.show();
        });

        btnTest.setOnClickListener(v -> {
            TestBottomSheet sheet = new TestBottomSheet();

            Bundle bundle = new Bundle();
            bundle.putString("topicTitle", topicTitle);
            bundle.putInt("gestureCount", gestureCount);

            sheet.setArguments(bundle);
            sheet.show(getSupportFragmentManager(), "TestBottomSheet");
        });
    }

    private void observeData() {

        viewModel.getGestureMutableLiveData().observe(this, list -> {

            progressBar.setVisibility(View.GONE);

            if (list == null || list.isEmpty()) {
                Toast.makeText(this, R.string.no_data_available, Toast.LENGTH_SHORT).show();
                return;
            }

            List<GestureModel> filtered = new ArrayList<>();

            for (GestureModel g : list) {
                if (g.isAvailableForLanguage(currentLang)) {
                    filtered.add(g);
                }
            }

            adapter.submitList(filtered);
            adapter.sortByName();

            gestureCount = filtered.size();

            saveGestureData(filtered);

        });

        viewModel.getError().observe(this, error -> {
            if (error != null) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveGestureData(List<GestureModel> list) {

        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> videos = new ArrayList<>();

        for (GestureModel model : list) {
            names.add(model.getName(currentLang));
            videos.add(model.getVideo());
        }

        GestureDataSingleton.getInstance().setGesture(names, videos);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }

        if (hintsDialog != null) {
            hintsDialog.dismiss();
        }
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }
}