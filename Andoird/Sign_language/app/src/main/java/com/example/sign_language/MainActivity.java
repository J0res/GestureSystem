package com.example.sign_language;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.example.sign_language.databinding.ActivityMainBinding;
import com.example.sign_language.fragments.CameraFragment;
import com.example.sign_language.fragments.LibraryFragment;
import com.example.sign_language.fragments.ProfileFragment;
import com.example.sign_language.fragments.SearchFragment;
import com.example.sign_language.fragments.LoginActivity;
import com.example.sign_language.adapter.LocaleManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth auth;

    private Fragment libraryFragment = new LibraryFragment();
    private Fragment searchFragment = new SearchFragment();
    private Fragment profileFragment = new ProfileFragment();
    private Fragment cameraFragment = new CameraFragment();

    private Fragment currentFragment;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleManager.loadLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        auth = FirebaseAuth.getInstance();

        checkUser();
    }

    private void checkUser() {

        if (auth.getCurrentUser() == null) {
            navigateToLogin();
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .get()
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) return;

                    if (task.isSuccessful() && task.getResult().exists()) {
                        initApp();
                    } else {
                        auth.signOut();
                        navigateToLogin();
                    }
                });
    }

    private void initApp() {

        if (isFinishing() || isDestroyed()) return;

        if (currentFragment == null) {
            currentFragment = libraryFragment;

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.frame_layout, libraryFragment)
                    .commitAllowingStateLoss();

            binding.bottomNavigationView.setSelectedItemId(R.id.library);
        }

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {

        binding.bottomNavigationView.setBackground(null);

        binding.bottomNavigationView.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            Fragment selectedFragment = null;

            if (id == R.id.library) {
                selectedFragment = libraryFragment;

            } else if (id == R.id.find) {
                selectedFragment = searchFragment;

            } else if (id == R.id.camera) {
                selectedFragment = cameraFragment;

            } else if (id == R.id.person) {
                selectedFragment = profileFragment;

            }

            if (selectedFragment == null) return false;

            if (selectedFragment == currentFragment) return true;

            switchFragment(selectedFragment);
            return true;
        });
    }

    private void switchFragment(Fragment fragment) {

        if (isFinishing() || isDestroyed()) return;

        currentFragment = fragment;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.frame_layout, fragment)
                .commitAllowingStateLoss();
    }

    private void navigateToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}