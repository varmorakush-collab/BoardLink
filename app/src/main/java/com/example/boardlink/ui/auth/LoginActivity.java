package com.example.boardlink.ui.auth;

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
import com.example.boardlink.ui.admin.AdminDashboardActivity;
import com.example.boardlink.ui.developer.DeveloperDashboardActivity;
import com.example.boardlink.ui.labstaff.LabStaffDashboardActivity;
import com.example.boardlink.utils.SessionManager;
import com.example.boardlink.utils.ValidationUtils;
import com.example.boardlink.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private TextView tvEmailError, tvPasswordError;
    private View layoutLoading;
    private LinearLayout layoutForm;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        // Setup Email Field
        View inputEmail = findViewById(R.id.inputEmail);
        TextView tvEmailLabel = inputEmail.findViewById(R.id.tvInputLabel);
        tvEmailLabel.setText(R.string.email_label);
        etEmail = inputEmail.findViewById(R.id.etInput);
        tvEmailError = inputEmail.findViewById(R.id.tvInputError);

        // Setup Password Field
        View inputPassword = findViewById(R.id.inputPassword);
        etPassword = inputPassword.findViewById(R.id.etPassword);
        tvPasswordError = inputPassword.findViewById(R.id.tvPasswordError);

        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);
    }

    private void setupClickListeners() {
        Button btnLogin = findViewById(R.id.btnLogin);
        btnLogin.setOnClickListener(v -> performLogin());

        // Hooks for future tasks
        findViewById(R.id.tvForgotPassword).setOnClickListener(v ->
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class)));

        findViewById(R.id.tvRegister).setOnClickListener(v ->
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void performLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        boolean isValid = true;

        tvEmailError.setVisibility(View.GONE);
        tvPasswordError.setVisibility(View.GONE);

        if (!ValidationUtils.isValidEmail(email)) {
            tvEmailError.setText(R.string.error_invalid_email);
            tvEmailError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (ValidationUtils.isEmpty(password)) {
            tvPasswordError.setText(R.string.error_empty_field);
            tvPasswordError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (isValid) {
            showLoading(true);
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            fetchUserRoleAndRoute(mAuth.getCurrentUser().getUid());
                        } else {
                            showLoading(false);
                            handleLoginError(task.getException());
                        }
                    });
        }
    }

    private void handleLoginError(Exception exception) {
        if (exception instanceof FirebaseAuthInvalidUserException || exception instanceof FirebaseAuthInvalidCredentialsException) {
            Toast.makeText(this, "Invalid email or password", Toast.LENGTH_LONG).show();
        } else if (exception instanceof FirebaseNetworkException) {
            Toast.makeText(this, "Network error. Check your internet connection", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Login Failed: " + (exception != null ? exception.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
        }
    }

    private void fetchUserRoleAndRoute(String uid) {
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    String role = "developer"; // Default
                    if (documentSnapshot.exists() && documentSnapshot.contains("role")) {
                        role = documentSnapshot.getString("role");
                        String status = documentSnapshot.getString("status");
                        
                        if ("disabled".equals(status)) {
                            showLoading(false);
                            mAuth.signOut();
                            Toast.makeText(this, "Account Disabled. Contact Admin.", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }

                    new SessionManager(this).createLoginSession(role);

                    Intent intent;
                    if ("admin".equals(role)) {
                        intent = new Intent(LoginActivity.this, AdminDashboardActivity.class);
                    } else if ("staff".equals(role)) {
                        intent = new Intent(LoginActivity.this, LabStaffDashboardActivity.class);
                    } else {
                        intent = new Intent(LoginActivity.this, DeveloperDashboardActivity.class);
                    }
                    
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to fetch profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }
}