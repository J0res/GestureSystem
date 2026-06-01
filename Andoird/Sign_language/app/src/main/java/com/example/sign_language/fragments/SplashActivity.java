package com.example.sign_language.fragments;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.sign_language.MainActivity;
import com.example.sign_language.R;
import com.example.sign_language.adapter.LocaleManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

public class SplashActivity extends AppCompatActivity {

    private Handler handler;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        LocaleManager.loadLocale(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        handler = new Handler(Looper.getMainLooper());
        auth = FirebaseAuth.getInstance();

        startAnimation();
    }

    private void startAnimation() {

        ImageView logo = findViewById(R.id.splashLogo);

        logo.setAlpha(0f);
        logo.setScaleX(0.8f);
        logo.setScaleY(0.8f);

        logo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1000)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(this::startAppFlow)
                .start();
    }

    private void startAppFlow() {

        if (!isInternetAvailable()) {
            Toast.makeText(this,
                    R.string.no_internet_connection,
                    Toast.LENGTH_LONG).show();

            checkInternetPeriodically();
        } else {
            checkUser();
        }
    }

    private void checkInternetPeriodically() {

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                if (isInternetAvailable()) {
                    checkUser();
                } else {
                    handler.postDelayed(this, 2000);
                }
            }
        };

        handler.post(runnable);
    }

    private boolean isInternetAvailable() {

        ConnectivityManager cm =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm == null) return false;

        Network network = cm.getActiveNetwork();
        if (network == null) return false;

        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);

        return capabilities != null &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }


    private void checkUser() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            navigateToLoginActivity();
            return;
        }

        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .get()
                .addOnCompleteListener(task -> {

                    if (!task.isSuccessful()) {
                        Toast.makeText(this,
                                R.string.error_loading_user,
                                Toast.LENGTH_SHORT).show();

                        navigateToLoginActivity();
                        return;
                    }

                    if (task.getResult().exists()) {
                        navigateToMainActivity();
                    } else {
                        auth.signOut();
                        navigateToLoginActivity();
                    }
                });
    }

    private void navigateToMainActivity() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void navigateToLoginActivity() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }
}