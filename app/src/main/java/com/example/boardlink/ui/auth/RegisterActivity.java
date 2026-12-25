package com.example.boardlink.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.boardlink.R;
import com.example.boardlink.utils.ValidationUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

public class RegisterActivity extends AppCompatActivity {

    private EditText etEmail, etPassword, etConfirmPassword;
    private TextView tvEmailError, tvPasswordError, tvConfirmPasswordError;
    private View layoutLoading;
    private LinearLayout layoutForm;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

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

        // Setup Confirm Password Field
        View inputConfirmPassword = findViewById(R.id.inputConfirmPassword);
        TextView tvConfirmPasswordLabel = inputConfirmPassword.findViewById(R.id.tvPasswordLabel);
        tvConfirmPasswordLabel.setText(R.string.confirm_password_label);
        etConfirmPassword = inputConfirmPassword.findViewById(R.id.etPassword);
        tvConfirmPasswordError = inputConfirmPassword.findViewById(R.id.tvPasswordError);

        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);
    }

    private void setupClickListeners() {
        Button btnRegister = findViewById(R.id.btnRegister);
        btnRegister.setOnClickListener(v -> performRegistration());

        // Back to Login Link
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
    }

    private void performRegistration() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        boolean isValid = true;

        // Reset errors
        tvEmailError.setVisibility(View.GONE);
        tvPasswordError.setVisibility(View.GONE);
        tvConfirmPasswordError.setVisibility(View.GONE);

        if (!ValidationUtils.isValidEmail(email)) {
            tvEmailError.setText(R.string.error_invalid_email);
            tvEmailError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!ValidationUtils.isValidPassword(password)) {
            tvPasswordError.setText(R.string.error_invalid_password);
            tvPasswordError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!ValidationUtils.isPasswordMatch(password, confirmPassword)) {
            tvConfirmPasswordError.setText(R.string.error_password_mismatch);
            tvConfirmPasswordError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (isValid) {
            showLoading(true);
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            saveUserToFirestore(mAuth.getCurrentUser().getUid(), email);
                        } else {
                            showLoading(false);
                            handleRegisterError(task.getException());
                        }
                    });
        }
    }

    private void handleRegisterError(Exception exception) {
        if (exception instanceof FirebaseAuthUserCollisionException) {
            Toast.makeText(this, "Email is already registered. Please login.", Toast.LENGTH_LONG).show();
        } else if (exception instanceof FirebaseNetworkException) {
            Toast.makeText(this, "Network error. Check your internet connection", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Registration Failed: " + (exception != null ? exception.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
        }
    }

    private void saveUserToFirestore(String uid, String email) {
        Map<String, Object> user = new HashMap<>();
        user.put("uid", uid);
        user.put("email", email);
        user.put("role", "developer");
        user.put("status", "active");

        db.collection("Users").document(uid)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Toast.makeText(this, "Registration Successful! Please Login.", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to setup profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }
}