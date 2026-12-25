package com.example.boardlink.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.boardlink.R;
import com.example.boardlink.ui.admin.AdminDashboardActivity;
import com.example.boardlink.ui.developer.DeveloperDashboardActivity;
import com.example.boardlink.ui.labstaff.LabStaffDashboardActivity;
import com.example.boardlink.utils.SessionManager;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SessionManager sessionManager = new SessionManager(this);
            Intent intent;
            if (sessionManager.isLoggedIn()) {
                String role = sessionManager.getRole();
                if ("admin".equals(role)) {
                    intent = new Intent(SplashActivity.this, AdminDashboardActivity.class);
                } else if ("staff".equals(role)) {
                    intent = new Intent(SplashActivity.this, LabStaffDashboardActivity.class);
                } else {
                    intent = new Intent(SplashActivity.this, DeveloperDashboardActivity.class);
                }
            } else {
                intent = new Intent(SplashActivity.this, com.example.boardlink.ui.auth.LoginActivity.class);
            }
            startActivity(intent);
            finish();
        }, 2500);
    }
}
