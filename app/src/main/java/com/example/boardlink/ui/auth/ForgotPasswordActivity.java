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
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail;
    private TextView tvEmailError;
    private View layoutLoading;
    private LinearLayout layoutForm;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        mAuth = FirebaseAuth.getInstance();

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        View inputEmail = findViewById(R.id.inputEmail);
        TextView tvEmailLabel = inputEmail.findViewById(R.id.tvInputLabel);
        tvEmailLabel.setText(R.string.email_label);
        etEmail = inputEmail.findViewById(R.id.etInput);
        tvEmailError = inputEmail.findViewById(R.id.tvInputError);

        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);
    }

    private void setupClickListeners() {
        Button btnSendResetLink = findViewById(R.id.btnSendResetLink);
        btnSendResetLink.setOnClickListener(v -> performPasswordReset());

        findViewById(R.id.tvBackToLogin).setOnClickListener(v -> finish());
    }

    private void performPasswordReset() {
        String email = etEmail.getText().toString().trim();
        tvEmailError.setVisibility(View.GONE);

        if (!ValidationUtils.isValidEmail(email)) {
            tvEmailError.setText(R.string.error_invalid_email);
            tvEmailError.setVisibility(View.VISIBLE);
            return;
        }

        showLoading(true);
        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Password reset link sent to email.", Toast.LENGTH_LONG).show();
                        finish(); // Go back to login screen
                    } else {
                        Exception ex = task.getException();
                        if (ex instanceof FirebaseNetworkException) {
                            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_LONG).show();
                        } else {
                            String msg = ex != null ? ex.getMessage() : "Unknown error";
                            Toast.makeText(this, "Failed: " + msg, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }
}
