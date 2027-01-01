package com.example.boardlink.ui.admin;

import android.app.AlertDialog;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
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
import com.example.boardlink.data.model.Board;
import com.example.boardlink.utils.ValidationUtils;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.UUID;

public class AddBoardActivity extends AppCompatActivity {

    public static final String EXTRA_BOARD_ID = "extra_board_id";
    public static final String EXTRA_BOARD_NAME = "extra_board_name";
    public static final String EXTRA_BOARD_FAMILY = "extra_board_family";
    public static final String EXTRA_BOARD_PROTOCOL = "extra_board_protocol";

    private static final long SAVE_TIMEOUT_MS = 15000L;

    private EditText etName, etFamily, etProtocol;
    private TextView tvNameError, tvFamilyError, tvProtocolError, tvTitle;
    private Button btnSave;
    private View layoutLoading;
    private LinearLayout layoutForm;
    private FirebaseFirestore db;

    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());
    private Runnable timeoutRunnable;
    private boolean isRequestHandled = false;
    private String editBoardId;
    private String pendingBoardId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_board);

        db = FirebaseFirestore.getInstance();
        initViews();
        checkEditMode();
        setupClickListeners();
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tvAddBoardTitle);

        View inputName = findViewById(R.id.inputBoardName);
        TextView tvNameLabel = inputName.findViewById(R.id.tvInputLabel);
        tvNameLabel.setText(R.string.board_name_label);
        etName = inputName.findViewById(R.id.etInput);
        tvNameError = inputName.findViewById(R.id.tvInputError);

        View inputFamily = findViewById(R.id.inputBoardFamily);
        TextView tvFamilyLabel = inputFamily.findViewById(R.id.tvInputLabel);
        tvFamilyLabel.setText(R.string.board_family_label);
        etFamily = inputFamily.findViewById(R.id.etInput);
        tvFamilyError = inputFamily.findViewById(R.id.tvInputError);

        View inputProtocol = findViewById(R.id.inputProtocol);
        TextView tvProtocolLabel = inputProtocol.findViewById(R.id.tvInputLabel);
        tvProtocolLabel.setText(R.string.board_protocol_label);
        etProtocol = inputProtocol.findViewById(R.id.etInput);
        etProtocol.setFocusable(false);
        etProtocol.setClickable(true);
        tvProtocolError = inputProtocol.findViewById(R.id.tvInputError);

        btnSave = findViewById(R.id.btnSaveBoard);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutForm = findViewById(R.id.layoutForm);
    }

    private void checkEditMode() {
        editBoardId = getIntent().getStringExtra(EXTRA_BOARD_ID);
        if (editBoardId != null && !editBoardId.isEmpty()) {
            tvTitle.setText(R.string.edit_board);
            btnSave.setText(R.string.update_board);
            etName.setText(getIntent().getStringExtra(EXTRA_BOARD_NAME));
            etFamily.setText(getIntent().getStringExtra(EXTRA_BOARD_FAMILY));
            etProtocol.setText(getIntent().getStringExtra(EXTRA_BOARD_PROTOCOL));
        }
    }

    private void setupClickListeners() {
        etProtocol.setOnClickListener(v -> showProtocolPicker());
        btnSave.setOnClickListener(v -> saveBoardToFirebase());
    }

    private void showProtocolPicker() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.select_protocol)
                .setItems(ValidationUtils.ALLOWED_PROTOCOLS, (dialog, which) -> {
                    etProtocol.setText(ValidationUtils.ALLOWED_PROTOCOLS[which]);
                    tvProtocolError.setVisibility(View.GONE);
                })
                .show();
    }

    private void saveBoardToFirebase() {
        String name = etName.getText().toString().trim();
        String family = etFamily.getText().toString().trim();
        String protocol = etProtocol.getText().toString().trim();
        boolean isValid = true;

        tvNameError.setVisibility(View.GONE);
        tvFamilyError.setVisibility(View.GONE);
        tvProtocolError.setVisibility(View.GONE);

        if (ValidationUtils.isEmpty(name)) {
            tvNameError.setText(R.string.error_empty_field);
            tvNameError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (ValidationUtils.isEmpty(family)) {
            tvFamilyError.setText(R.string.error_empty_field);
            tvFamilyError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!ValidationUtils.isValidProtocol(protocol)) {
            tvProtocolError.setText(R.string.error_invalid_protocol);
            tvProtocolError.setVisibility(View.VISIBLE);
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, R.string.error_not_logged_in, Toast.LENGTH_LONG).show();
            return;
        }

        if (!isNetworkAvailable()) {
            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_LONG).show();
            return;
        }

        showLoading(true);
        isRequestHandled = false;

        boolean isEditMode = editBoardId != null && !editBoardId.isEmpty();

        timeoutRunnable = () -> {
            if (isRequestHandled || isFinishing() || isDestroyed()) {
                return;
            }
            isRequestHandled = true;
            showLoading(false);
            Toast.makeText(this, R.string.error_firestore_timeout, Toast.LENGTH_LONG).show();
        };
        timeoutHandler.postDelayed(timeoutRunnable, SAVE_TIMEOUT_MS);

        // Check for duplicate board (same name + family) before saving
        db.collection("Boards").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (isRequestHandled || isFinishing() || isDestroyed()) {
                        return;
                    }
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        if (isEditMode && doc.getId().equals(editBoardId)) {
                            continue;
                        }
                        String existingName = doc.getString("name");
                        String existingFamily = doc.getString("family");
                        if (existingName != null && existingFamily != null
                                && existingName.trim().equalsIgnoreCase(name)
                                && existingFamily.trim().equalsIgnoreCase(family)) {
                            isRequestHandled = true;
                            cancelTimeout();
                            showLoading(false);
                            tvNameError.setText(R.string.error_duplicate_board);
                            tvNameError.setVisibility(View.VISIBLE);
                            Toast.makeText(this, R.string.error_duplicate_board, Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    performSave(name, family, protocol, currentUser.getUid(), isEditMode);
                })
                .addOnFailureListener(e -> {
                    if (isRequestHandled || isFinishing() || isDestroyed()) {
                        return;
                    }
                    isRequestHandled = true;
                    cancelTimeout();
                    showLoading(false);
                    int msgRes = isEditMode ? R.string.failed_to_update_board : R.string.failed_to_add_board;
                    Toast.makeText(this, getString(msgRes, e.getMessage()), Toast.LENGTH_LONG).show();
                });
    }

    private void performSave(String name, String family, String protocol, String uid, boolean isEditMode) {
        long now = System.currentTimeMillis();
        Task<Void> firestoreTask;

        if (isEditMode) {
            firestoreTask = db.collection("Boards").document(editBoardId)
                    .update("name", name, "family", family, "protocol", protocol, "updatedAt", now);
        } else {
            if (pendingBoardId == null) {
                pendingBoardId = UUID.randomUUID().toString();
            }
            Board newBoard = new Board(pendingBoardId, name, family, protocol, "available", uid, now, now);
            firestoreTask = db.collection("Boards").document(pendingBoardId).set(newBoard);
        }

        firestoreTask
                .addOnSuccessListener(aVoid -> {
                    if (isRequestHandled || isFinishing() || isDestroyed()) {
                        return;
                    }
                    isRequestHandled = true;
                    cancelTimeout();
                    pendingBoardId = null;
                    showLoading(false);
                    int msgRes = isEditMode ? R.string.board_updated_success : R.string.board_added_success;
                    Toast.makeText(this, msgRes, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    if (isRequestHandled || isFinishing() || isDestroyed()) {
                        return;
                    }
                    isRequestHandled = true;
                    cancelTimeout();
                    pendingBoardId = null;
                    showLoading(false);
                    int msgRes = isEditMode ? R.string.failed_to_update_board : R.string.failed_to_add_board;
                    Toast.makeText(this, getString(msgRes, e.getMessage()), Toast.LENGTH_LONG).show();
                });
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network network = cm.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void cancelTimeout() {
        if (timeoutRunnable != null) {
            timeoutHandler.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
    }

    private void showLoading(boolean isLoading) {
        btnSave.setEnabled(!isLoading);
        layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        layoutForm.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        cancelTimeout();
        super.onDestroy();
    }
}
