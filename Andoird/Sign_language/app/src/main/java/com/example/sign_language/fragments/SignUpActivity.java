package com.example.sign_language.fragments;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.sign_language.R;
import com.example.sign_language.adapter.LocaleManager;
import com.example.sign_language.adapter.UserHelperClass;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.*;

import com.google.firebase.database.FirebaseDatabase;

public class SignUpActivity extends AppCompatActivity {

    private TextInputLayout signupName, signupUsername, signupEmail,
            signupPhone, signupPassword, signupPasswordConfirm;

    private Button signupButton, languageButton;
    private TextView loginRedirectText;

    private FirebaseAuth auth;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        auth = FirebaseAuth.getInstance();

        initViews();
        setupValidationListeners();
        setupClickListeners();
    }

    private void initViews() {
        signupName = findViewById(R.id.signup_name);
        signupUsername = findViewById(R.id.signup_username);
        signupEmail = findViewById(R.id.signup_email);
        signupPhone = findViewById(R.id.signup_phoneNo);
        signupPassword = findViewById(R.id.signup_password);
        signupPasswordConfirm = findViewById(R.id.signup_password_confirm);

        signupButton = findViewById(R.id.signup_button);
        languageButton = findViewById(R.id.btn_language);
        loginRedirectText = findViewById(R.id.loginRedirectText);
    }

    private void setupValidationListeners() {

        setupValidation(signupName, this::validateName);
        setupValidation(signupUsername, this::validateUsername);
        setupValidation(signupEmail, this::validateEmail);
        setupValidation(signupPhone, this::validatePhone);

        setupValidation(signupPassword, () -> {
            validatePassword();
            return validateConfirm();
        });

        setupValidation(signupPasswordConfirm, this::validateConfirm);
    }

    private void setupValidation(TextInputLayout field, Validator validator) {

        if (field.getEditText() == null) return;

        field.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validator.validate();
            }

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    interface Validator {
        boolean validate();
    }

    private void setupClickListeners() {

        signupButton.setOnClickListener(v -> {
            if (!validateAll()) return;
            registerUser();
        });

        loginRedirectText.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        languageButton.setOnClickListener(v -> showChangeLanguageDialog());
    }

    private void registerUser() {

        signupButton.setEnabled(false);

        String name = getText(signupName);
        String username = getText(signupUsername);
        String email = getText(signupEmail);
        String phone = getText(signupPhone);
        String password = getText(signupPassword);

        int level = 1;

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        if (auth.getCurrentUser() == null) {
                            Toast.makeText(this, "Auth error", Toast.LENGTH_SHORT).show();
                            signupButton.setEnabled(true);
                            return;
                        }

                        String userId = auth.getCurrentUser().getUid();

                        UserHelperClass user = new UserHelperClass(
                                userId, name, username, email, phone, level
                        );

                        FirebaseDatabase.getInstance()
                                .getReference("users")
                                .child(userId)
                                .setValue(user)
                                .addOnCompleteListener(dbTask -> {

                                    signupButton.setEnabled(true);

                                    if (dbTask.isSuccessful()) {
                                        Toast.makeText(this,
                                                getString(R.string.account_success),
                                                Toast.LENGTH_SHORT).show();

                                        startActivity(new Intent(this, LoginActivity.class));
                                        finish();
                                    } else {
                                        Toast.makeText(this,
                                                getString(R.string.database_error),
                                                Toast.LENGTH_SHORT).show();
                                    }
                                });

                    } else {

                        signupButton.setEnabled(true);

                        Exception e = task.getException();

                        if (e instanceof FirebaseAuthUserCollisionException) {
                            signupEmail.setError(getString(R.string.email_exists));
                        } else if (e instanceof FirebaseAuthWeakPasswordException) {
                            signupPassword.setError(getString(R.string.weak_password));
                        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                            signupEmail.setError(getString(R.string.incorrect_email));
                        } else {
                            Toast.makeText(this,
                                    getString(R.string.failed_register),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private boolean validateAll() {
        return validateName()
                && validateUsername()
                && validateEmail()
                && validatePhone()
                && validatePassword()
                && validateConfirm();
    }

    private boolean validateName() {
        String val = getText(signupName);

        if (val.isEmpty()) {
            signupName.setError(getString(R.string.empty));
            return false;
        } else if (!val.matches("^[а-яА-ЯёЁңүөӨҮ ]+$")) {
            signupName.setError(getString(R.string.name_words));
            return false;
        } else if (val.length() < 3) {
            signupName.setError(getString(R.string.name_small));
            return false;
        }

        signupName.setError(null);
        return true;
    }

    private boolean validateUsername() {
        String val = getText(signupUsername);

        if (val.isEmpty()) {
            signupUsername.setError(getString(R.string.empty));
            return false;
        } else if (val.matches(".*[^a-zA-Z0-9_].*")) {
            signupUsername.setError(getString(R.string.username_words_numbers));
            return false;
        } else if (val.length() < 4) {
            signupUsername.setError(getString(R.string.username_small));
            return false;
        }

        signupUsername.setError(null);
        return true;
    }

    private boolean validateEmail() {
        String val = getText(signupEmail);

        if (val.isEmpty()) {
            signupEmail.setError(getString(R.string.empty));
            return false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(val).matches()) {
            signupEmail.setError(getString(R.string.incorrect_email));
            return false;
        }

        signupEmail.setError(null);
        return true;
    }

    private boolean validatePhone() {
        String val = getText(signupPhone);

        if (val.isEmpty()) {
            signupPhone.setError(getString(R.string.empty));
            return false;
        } else if (!val.matches("^(0\\d{9}|\\+996\\d{9})$")) {
            signupPhone.setError(getString(R.string.incorrect_phone));
            return false;
        }

        signupPhone.setError(null);
        return true;
    }

    private boolean validatePassword() {
        String val = getText(signupPassword);

        if (val.isEmpty()) {
            signupPassword.setError(getString(R.string.empty));
            return false;
        } else if (!val.matches("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[*#$^&+=]).{8,}$")) {
            signupPassword.setError(getString(R.string.weak_password));
            return false;
        }

        signupPassword.setError(null);
        return true;
    }

    private boolean validateConfirm() {
        String pass = getText(signupPassword);
        String confirm = getText(signupPasswordConfirm);

        if (confirm.isEmpty()) {
            signupPasswordConfirm.setError(getString(R.string.empty));
            return false;
        } else if (!pass.equals(confirm)) {
            signupPasswordConfirm.setError(getString(R.string.incorrect_password));
            return false;
        }

        signupPasswordConfirm.setError(null);
        return true;
    }

    private String getText(TextInputLayout field) {
        if (field.getEditText() == null) return "";
        return field.getEditText().getText().toString().trim();
    }

    private void showChangeLanguageDialog() {

        final String[] listItems = {
                getString(R.string.name_language_ru),
                getString(R.string.name_language_ky)
        };

        String currentLang = LocaleManager.getCurrentLanguage(this);

        int checkedItem;

        if ("ru".equals(currentLang)) {
            checkedItem = 0;
        } else {
            checkedItem = 1;
        }

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.choose_language))
                .setSingleChoiceItems(listItems, checkedItem, (dialog, which) -> {

                    if (which == 0) {
                        LocaleManager.setLocale(this, "ru");
                    } else {
                        LocaleManager.setLocale(this, "ky");
                    }

                    recreate();
                    dialog.dismiss();
                })
                .show();
    }
}