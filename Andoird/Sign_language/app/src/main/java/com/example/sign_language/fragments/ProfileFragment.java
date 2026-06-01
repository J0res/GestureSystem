package com.example.sign_language.fragments;

import static android.content.Context.MODE_PRIVATE;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;
import com.example.sign_language.adapter.LocaleManager;
import com.example.sign_language.adapter.TestAdapter;
import com.example.sign_language.adapter.TopicProgress;
import com.example.sign_language.model.TestModel;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private TextInputLayout accountName, accountEmail, accountPhone;
    private TextView accountLevel, account, accountLanguage, accountVibrate, accountFeedback;
    private Button btnUpdate, btnExit;

    private RecyclerView recyclerView;
    private TestAdapter testAdapter;

    private DatabaseReference reference;
    private String userId;

    private boolean isVibrationOn;
    private boolean isEditMode = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        LocaleManager.loadLocale(requireContext());

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        initUI(view);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return view;
        }

        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        reference = FirebaseDatabase.getInstance().getReference("users");

        setupRecycler();

        loadUserData();
        loadSettings();

        setFieldsEnabled(false);

        if (accountEmail.getEditText() != null)
            accountEmail.getEditText().setEnabled(false);

        btnExit.setOnClickListener(v -> logout());

        btnUpdate.setOnClickListener(v -> {
            if (!isEditMode) {
                enableEditMode();
            } else {
                saveUserData();
            }
        });

        accountLanguage.setOnClickListener(v -> showChangeLanguageDialog());
        accountFeedback.setOnClickListener(v -> sendFeedback());
        accountVibrate.setOnClickListener(v -> toggleVibration());

        return view;
    }

    private void initUI(View view) {

        account = view.findViewById(R.id.account);
        accountLevel = view.findViewById(R.id.levelNumber);

        accountName = view.findViewById(R.id.account_name);
        accountEmail = view.findViewById(R.id.account_email);
        accountPhone = view.findViewById(R.id.account_phone);

        accountLanguage = view.findViewById(R.id.name_language);
        accountVibrate = view.findViewById(R.id.vibrationSelector);
        accountFeedback = view.findViewById(R.id.btn_feedback);

        btnUpdate = view.findViewById(R.id.btn_update);
        btnExit = view.findViewById(R.id.btn_exit);

        recyclerView = view.findViewById(R.id.recyclerViewTestResult);
    }

    private void setupRecycler() {
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        testAdapter = new TestAdapter(new ArrayList<>());
        recyclerView.setAdapter(testAdapter);
    }


    private void loadUserData() {

        reference.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) return;

                String name = safeGetString(snapshot, "name");
                String email = safeGetString(snapshot, "email");
                String phone = safeGetString(snapshot, "phoneNo");
                String username = safeGetString(snapshot, "username");

                String levelLong = safeGetString(snapshot,"level");
                int level = Integer.parseInt(levelLong);

                account.setText(username);
                accountLevel.setText(String.valueOf(level));

                if (accountName.getEditText() != null)
                    accountName.getEditText().setText(name);

                if (accountEmail.getEditText() != null)
                    accountEmail.getEditText().setText(email);

                if (accountPhone.getEditText() != null)
                    accountPhone.getEditText().setText(phone);

                Map<String, TopicProgress> map =
                        (Map<String, TopicProgress>) snapshot.child("topicProgress").getValue();

                List<TestModel> list = new ArrayList<>();

                DataSnapshot topicSnapshot = snapshot.child("topicProgress");

                for (DataSnapshot child : topicSnapshot.getChildren()) {

                    String topicName = child.getKey();

                    TopicProgress tp = child.getValue(TopicProgress.class);

                    if (tp == null || topicName == null) continue;


                    list.add(new TestModel(
                            getTopicDisplayName(topicName),
                            tp.getBestScore(),
                            tp.getLastScore(),
                            tp.getAttempts()
                    ));
                }

                testAdapter.updateData(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(),
                        error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String getTopicDisplayName(String topicId) {
        int resId = getResources().getIdentifier(
                "topic_" + topicId,
                "string",
                requireContext().getPackageName()
        );

        if (resId == 0) {
            return topicId;
        }

        return getString(resId);
    }

    private void enableEditMode() {

        isEditMode = true;

        setFieldsEnabled(true);

        if (accountEmail.getEditText() != null)
            accountEmail.getEditText().setEnabled(false);

        btnUpdate.setText(getString(R.string.save));
    }

    private void saveUserData() {

        String name = getText(accountName);
        String phone = getText(accountPhone);

        if (name.isEmpty() || phone.isEmpty()) {
            Toast.makeText(getContext(), R.string.empty, Toast.LENGTH_SHORT).show();
            return;
        }

        reference.child(userId).child("name").setValue(name);
        reference.child(userId).child("phoneNo").setValue(phone);

        Toast.makeText(getContext(), R.string.data_updated, Toast.LENGTH_SHORT).show();

        isEditMode = false;
        setFieldsEnabled(false);

        btnUpdate.setText(getString(R.string.update));
    }

    private void setFieldsEnabled(boolean enabled) {

        if (accountName.getEditText() != null)
            accountName.getEditText().setEnabled(enabled);

        if (accountPhone.getEditText() != null)
            accountPhone.getEditText().setEnabled(enabled);
    }

    private void loadSettings() {
        SharedPreferences prefs = requireContext().getSharedPreferences("MyPrefs", MODE_PRIVATE);
        isVibrationOn = prefs.getBoolean("isVibrate", true);
        updateVibrationUI();
    }

    private void toggleVibration() {

        isVibrationOn = !isVibrationOn;

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("MyPrefs", MODE_PRIVATE);

        prefs.edit().putBoolean("isVibrate", isVibrationOn).apply();

        if (isVibrationOn) {
            Vibrator vibrator = (Vibrator) requireContext()
                    .getSystemService(Context.VIBRATOR_SERVICE);

            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(100);
            }
        }

        updateVibrationUI();
    }

    private void updateVibrationUI() {

        Drawable drawable;

        if (isVibrationOn) {
            drawable = ContextCompat.getDrawable(requireContext(),
                    R.drawable.baseline_flash_on_24);
        } else {
            drawable = ContextCompat.getDrawable(requireContext(),
                    R.drawable.baseline_flash_off_24);
        }

        accountVibrate.setCompoundDrawablesWithIntrinsicBounds(
                null, null, drawable, null
        );

        accountVibrate.setText(getString(R.string.vibration));
    }

    private void showChangeLanguageDialog() {

        SharedPreferences prefs = requireContext().getSharedPreferences("MyPrefs", MODE_PRIVATE);
        String currentLang = prefs.getString("isLanguage", "ky");

        int checkedItem = currentLang.equals("ru") ? 0 : 1;

        String[] items = {
                getString(R.string.name_language_ru),
                getString(R.string.name_language_ky)
        };

        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.choose_language))
                .setSingleChoiceItems(items, checkedItem, (dialog, which) -> {

                    String lang = (which == 0) ? "ru" : "ky";

                    LocaleManager.setLocale(requireContext(), lang);
                    prefs.edit().putString("isLanguage", lang).apply();

                    requireActivity().recreate();
                    dialog.dismiss();
                })
                .show();
    }

    private void sendFeedback() {

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("message/rfc822");
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{"rford4097@gmail.com"});
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback));

        try {
            startActivity(Intent.createChooser(intent,
                    getString(R.string.send_feedback)));
        } catch (Exception e) {
            Toast.makeText(getContext(),
                    R.string.no_email_clients_installed,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void logout() {

        FirebaseAuth.getInstance().signOut();

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("MyPrefs", MODE_PRIVATE);

        prefs.edit().clear().apply();

        startActivity(new Intent(requireContext(), LoginActivity.class));
        requireActivity().finish();
    }

    private String getText(TextInputLayout field) {
        if (field.getEditText() == null) return "";
        return field.getEditText().getText().toString().trim();
    }

    private String safeGetString(DataSnapshot snapshot, String key) {
        Object value = snapshot.child(key).getValue();
        return value != null ? value.toString() : "";
    }
}