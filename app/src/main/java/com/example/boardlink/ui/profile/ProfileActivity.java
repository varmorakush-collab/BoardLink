package com.example.boardlink.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.boardlink.R;
import com.example.boardlink.ui.auth.LoginActivity;
import com.example.boardlink.utils.SessionManager;
import com.example.boardlink.utils.ValidationUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPhone;
    private TextView tvNameError, tvEmailError, tvPhoneError;
    private View layoutLoading;
    private LinearLayout layoutForm;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        initViews();
        setupClickListeners();
        loadUserProfile();
    }

    private void initViews() {
        // Name
        View inputName = findViewById(R.id.inputName);
        TextView tvNameLabel = inputName.findViewById(R.id.tvInputLabel);
        tvNameLabel.setText(R.string.name_label);
        etName = inputName.findViewById(R.id.etInput);
        tvNameError = inputName.findViewById(R.id.tvInputError);

        // Email (read-only from Firebase Auth)
        View inputEmail = findViewById(R.id.inputEmail);
        TextView tvEmailLabel = inputEmail.findViewById(R.id.tvInputLabel);
        tvEmailLabel.setText(R.string.email_label);
        etEmail = inputEmail.findViewById(R.id.etInput);
        etEmail.setEnabled(false);
        tvEmailError = inputEmail.findViewById(R.id.tvInputError);

        // Phone
        View inputPhone = findViewById(R.id.inputPhone);
        TextView tvPhoneLabel = inputPhone.findViewById(R.id.tvInputLabel);
        tvPhoneLabel.setText(R.string.phone_label);
        etPhone = inputPhone.findViewById(R.id.etInput);
        tvPhoneError = inputPhone.findViewById(R.id.tvInputError);

        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);
    }

    private void setupClickListeners() {
        Button btnSave = findViewById(R.id.btnSaveProfile);
        btnSave.setOnClickListener(v -> saveProfile());

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> logoutUser());
    }

    private void loadUserProfile() {
        if (currentUser == null) {
            Toast.makeText(this, R.string.error_not_logged_in, Toast.LENGTH_LONG).show();
            logoutUser();
            return;
        }

        if (currentUser.getEmail() != null) {
            etEmail.setText(currentUser.getEmail());
        }

        showLoading(true);
        db.collection("Users").document(currentUser.getUid()).get()
                .addOnSuccessListener(doc -> {
                    showLoading(false);
                    if (doc.exists()) {
                        String name = doc.getString("name");
                        String phone = doc.getString("phone");
                        String email = doc.getString("email");
                        if (name != null) etName.setText(name);
                        if (phone != null) etPhone.setText(phone);
                        if (email != null && !email.isEmpty()) etEmail.setText(email);
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to load profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void logoutUser() {
        mAuth.signOut();
        new SessionManager(this).logoutUser();

        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void saveProfile() {
        if (currentUser == null) {
            Toast.makeText(this, R.string.error_not_logged_in, Toast.LENGTH_LONG).show();
            return;
        }

        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        boolean isValid = true;

        tvNameError.setVisibility(View.GONE);
        tvEmailError.setVisibility(View.GONE);
        tvPhoneError.setVisibility(View.GONE);

        if (ValidationUtils.isEmpty(name)) {
            tvNameError.setText(R.string.error_empty_field);
            tvNameError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!ValidationUtils.isValidPhone(phone)) {
            tvPhoneError.setText(R.string.error_invalid_phone);
            tvPhoneError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        showLoading(true);
        // Firestore rules allow users to update only their own "name" and "phone"
        db.collection("Users").document(currentUser.getUid())
                .update("name", name, "phone", phone)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to update profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }
}
