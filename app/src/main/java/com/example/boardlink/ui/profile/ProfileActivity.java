package com.example.boardlink.ui.profile;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

public class ProfileActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPhone;
    private TextView tvNameError, tvEmailError, tvPhoneError;
    private View layoutLoading;
    private LinearLayout layoutForm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        // Name
        View inputName = findViewById(R.id.inputName);
        TextView tvNameLabel = inputName.findViewById(R.id.tvInputLabel);
        tvNameLabel.setText(R.string.name_label);
        etName = inputName.findViewById(R.id.etInput);
        tvNameError = inputName.findViewById(R.id.tvInputError);

        // Email
        View inputEmail = findViewById(R.id.inputEmail);
        TextView tvEmailLabel = inputEmail.findViewById(R.id.tvInputLabel);
        tvEmailLabel.setText(R.string.email_label);
        etEmail = inputEmail.findViewById(R.id.etInput);
        tvEmailError = inputEmail.findViewById(R.id.tvInputError);

        // Phone
        View inputPhone = findViewById(R.id.inputPhone);
        TextView tvPhoneLabel = inputPhone.findViewById(R.id.tvInputLabel);
        tvPhoneLabel.setText(R.string.phone_label);
        etPhone = inputPhone.findViewById(R.id.etInput);
        tvPhoneError = inputPhone.findViewById(R.id.tvInputError);

        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);

        // Mock existing data
        etName.setText("John Developer");
        etEmail.setText("john@boardlink.com");
        etPhone.setText("1234567890");
    }

    private void setupClickListeners() {
        Button btnSave = findViewById(R.id.btnSaveProfile);
        btnSave.setOnClickListener(v -> saveProfile());

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> logoutUser());
    }

    private void logoutUser() {
        // Clear Firebase Auth
        FirebaseAuth.getInstance().signOut();
        
        // Clear local session
        new SessionManager(this).logoutUser();
        
        // Go back to login screen
        android.content.Intent intent = new android.content.Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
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

        if (!ValidationUtils.isValidEmail(email)) {
            tvEmailError.setText(R.string.error_invalid_email);
            tvEmailError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!ValidationUtils.isValidPhone(phone)) {
            tvPhoneError.setText(R.string.error_invalid_phone);
            tvPhoneError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (isValid) {
            showLoading(true);
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                showLoading(false);
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_LONG).show();
                finish();
            }, 1000);
        }
    }

    private void showLoading(boolean isLoading) {
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }
}