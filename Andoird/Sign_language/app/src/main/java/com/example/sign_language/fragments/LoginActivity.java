package com.example.sign_language.fragments;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.*;

import com.example.sign_language.MainActivity;
import com.example.sign_language.R;
import com.example.sign_language.adapter.LocaleManager;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.*;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;

    private TextInputLayout loginEmail, loginPassword;
    private Button loginButton, languageButton;
    private TextView signupRedirectText, forgotPasswordText;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        initUI();

        if (auth.getCurrentUser() != null) {
            navigateToMainActivity();
            return;
        }

        setupListeners();
    }

    private void initUI() {
        loginEmail = findViewById(R.id.login_username);
        loginPassword = findViewById(R.id.login_password);
        loginButton = findViewById(R.id.login_button);
        signupRedirectText = findViewById(R.id.signupRedirectText);
        forgotPasswordText = findViewById(R.id.forget_password_login);
        languageButton = findViewById(R.id.btn_language);

        auth = FirebaseAuth.getInstance();
    }

    private void setupListeners() {

        loginButton.setOnClickListener(v -> {
            if (!validateInput()) return;
            loginUser();
        });

        signupRedirectText.setOnClickListener(v -> {
            startActivity(new Intent(this, SignUpActivity.class));
            finish();
        });

        forgotPasswordText.setOnClickListener(v -> showForgotPasswordDialog());

        languageButton.setOnClickListener(v -> showChangeLanguageDialog());
    }

    private void loginUser() {

        loginButton.setEnabled(false);

        String email = getText(loginEmail);
        String password = getText(loginPassword);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    loginButton.setEnabled(true);

                    if (task.isSuccessful()) {

                        if (auth.getCurrentUser() == null) {
                            Toast.makeText(this, "Auth error", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        navigateToMainActivity();

                    } else {

                        Exception e = task.getException();

                        if (e instanceof FirebaseAuthInvalidUserException) {
                            loginEmail.setError(getString(R.string.user_not_found));
                        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                            loginPassword.setError(getString(R.string.incorrect_password));
                        } else {
                            Toast.makeText(this,
                                    getString(R.string.failed_login),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private boolean validateInput() {
        return validateEmail() && validatePassword();
    }

    private boolean validateEmail() {
        String val = getText(loginEmail);

        if (TextUtils.isEmpty(val)) {
            loginEmail.setError(getString(R.string.empty));
            return false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(val).matches()) {
            loginEmail.setError(getString(R.string.incorrect_email));
            return false;
        }

        loginEmail.setError(null);
        return true;
    }

    private boolean validatePassword() {
        String val = getText(loginPassword);

        if (val.isEmpty()) {
            loginPassword.setError(getString(R.string.empty));
            return false;
        }

        loginPassword.setError(null);
        return true;
    }

    private void showForgotPasswordDialog() {

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.forgot_password_dialog, null);

        EditText emailBox = view.findViewById(R.id.emailBox);

        builder.setView(view);
        AlertDialog dialog = builder.create();

        view.findViewById(R.id.btnReset).setOnClickListener(v -> {

            String email = emailBox.getText().toString().trim();

            if (!isValidEmail(email)) {
                Toast.makeText(this,
                        getString(R.string.enter_your_registered_email),
                        Toast.LENGTH_SHORT).show();
                return;
            }

            auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this,
                                    getString(R.string.check_your_email),
                                    Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(this,
                                    getString(R.string.unable_to_send_failed),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        view.findViewById(R.id.btnCancel)
                .setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        }

        dialog.show();
    }

    private boolean isValidEmail(CharSequence email) {
        return !TextUtils.isEmpty(email) &&
                Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private void navigateToMainActivity() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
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