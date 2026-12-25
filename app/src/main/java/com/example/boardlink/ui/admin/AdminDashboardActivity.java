package com.example.boardlink.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.boardlink.R;
import com.example.boardlink.ui.profile.ProfileActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.boardlink.adapter.UserAdapter;
import com.example.boardlink.data.model.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {

    private RecyclerView rvUsers;
    private UserAdapter userAdapter;
    private List<User> userList = new ArrayList<>();
    private View layoutEmpty;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();
        layoutEmpty = findViewById(R.id.layoutEmpty);
        rvUsers = findViewById(R.id.rvUsers);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));

        userAdapter = new UserAdapter(userList, this::showStatusDialog);
        rvUsers.setAdapter(userAdapter);

        EditText etSearchUser = findViewById(R.id.etSearchUser);
        etSearchUser.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        setupBottomNav();
        fetchUsers();
    }

    private void fetchUsers() {
        db.collection("Users").get().addOnSuccessListener(queryDocumentSnapshots -> {
            userList.clear();
            for (DocumentSnapshot doc : queryDocumentSnapshots) {
                User user = doc.toObject(User.class);
                if (user != null) {
                    userList.add(user);
                }
            }
            userAdapter.notifyDataSetChanged();
            layoutEmpty.setVisibility(userList.isEmpty() ? View.VISIBLE : View.GONE);
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to load users: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void filterUsers(String query) {
        List<User> filteredList = new ArrayList<>();
        for (User user : userList) {
            if (user.getEmail() != null && user.getEmail().toLowerCase().contains(query.toLowerCase())) {
                filteredList.add(user);
            }
        }
        userAdapter.updateList(filteredList);
        layoutEmpty.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showStatusDialog(User user) {
        String newStatus = "active".equalsIgnoreCase(user.getStatus()) ? "disabled" : "active";
        
        new AlertDialog.Builder(this)
                .setTitle("Change Status")
                .setMessage("Do you want to change the status of " + user.getEmail() + " to " + newStatus.toUpperCase() + "?")
                .setPositiveButton("Yes", (dialog, which) -> updateUserStatus(user, newStatus))
                .setNegativeButton("No", null)
                .show();
    }

    private void updateUserStatus(User user, String newStatus) {
        db.collection("Users").document(user.getUid())
                .update("status", newStatus)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show();
                    user.setStatus(newStatus);
                    userAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void setupBottomNav() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(AdminDashboardActivity.this, ProfileActivity.class));
                return false;
            }
            return true;
        });
    }
}