package com.example.boardlink.ui.labstaff;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.boardlink.R;
import com.example.boardlink.ui.profile.ProfileActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class LabStaffDashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_labstaff_dashboard);

        // Show empty state for maintenance tasks
        findViewById(R.id.layoutEmpty).setVisibility(View.VISIBLE);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(LabStaffDashboardActivity.this, ProfileActivity.class));
                return false;
            }
            return true;
        });
    }
}