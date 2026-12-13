package com.example.nutrishop.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nutrishop.R;
import com.example.nutrishop.data.remote.FirebaseService;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean loggedIn = false;
            try {
                loggedIn = new FirebaseService().isUserLoggedIn();
            } catch (Exception ignored) {
            }
            Intent intent = new Intent(SplashActivity.this,
                    loggedIn ? MainActivity.class : LoginActivity.class);
            startActivity(intent);
            finish();
        }, 1500);
    }
}