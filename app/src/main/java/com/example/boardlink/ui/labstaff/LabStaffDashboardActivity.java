package com.example.boardlink.ui.labstaff;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.boardlink.R;
import com.example.boardlink.adapter.BoardAdapter;
import com.example.boardlink.data.model.Board;
import com.example.boardlink.ui.profile.ProfileActivity;
import com.example.boardlink.utils.ValidationUtils;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LabStaffDashboardActivity extends AppCompatActivity {

    private TextView tvHeader;
    private TextView tvMaintenanceTab;
    private TextView tvTasksTab;
    private TextView tvBoardSummary;
    private TextView tvEmptyMessage;
    private TextView tvErrorMessage;
    private EditText etSearchBoard;
    private RecyclerView rvBoards;
    private View layoutLoading;
    private View layoutEmpty;
    private View layoutError;

    private BoardAdapter boardAdapter;
    private final List<Board> allBoards = new ArrayList<>();
    private final List<Board> visibleBoards = new ArrayList<>();

    private FirebaseFirestore db;
    private ListenerRegistration boardsListener;
    private String currentTab = "maintenance";
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_labstaff_dashboard);

        db = FirebaseFirestore.getInstance();

        tvHeader = findViewById(R.id.tvHeader);
        tvMaintenanceTab = findViewById(R.id.tvMaintenance);
        tvTasksTab = findViewById(R.id.tvTasks);
        tvBoardSummary = findViewById(R.id.tvBoardSummary);
        etSearchBoard = findViewById(R.id.etSearchBoard);
        rvBoards = findViewById(R.id.rvBoards);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvEmptyMessage = layoutEmpty.findViewById(R.id.tvEmptyMessage);
        tvErrorMessage = layoutError.findViewById(R.id.tvErrorMessage);
        Button btnRetry = layoutError.findViewById(R.id.btnRetry);

        rvBoards.setLayoutManager(new LinearLayoutManager(this));
        boardAdapter = new BoardAdapter(visibleBoards, this::showBoardOptionsDialog);
        rvBoards.setAdapter(boardAdapter);

        etSearchBoard.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyTabFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnRetry.setOnClickListener(v -> startBoardsListener());

        setupBottomNav();
        loadMaintenanceTab();
        startBoardsListener();
    }

    private void setupBottomNav() {
        findViewById(R.id.tabMaintenance).setOnClickListener(v -> loadMaintenanceTab());
        findViewById(R.id.tabTasks).setOnClickListener(v -> loadTasksTab());
        findViewById(R.id.tabProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadMaintenanceTab() {
        currentTab = "maintenance";
        tvHeader.setText(R.string.maintenance);
        tvMaintenanceTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tvTasksTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        applyTabFilter();
    }

    private void loadTasksTab() {
        currentTab = "tasks";
        tvHeader.setText(R.string.tasks);
        tvMaintenanceTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        tvTasksTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        applyTabFilter();
    }

    private void startBoardsListener() {
        if (boardsListener != null) {
            boardsListener.remove();
            boardsListener = null;
        }
        showState(true, false, false, false);

        boardsListener = db.collection("Boards").addSnapshotListener((snapshots, error) -> {
            if (error != null) {
                tvErrorMessage.setText(getString(R.string.failed_to_load_boards, error.getMessage()));
                showState(false, false, true, false);
                return;
            }
            if (snapshots == null) {
                return;
            }

            allBoards.clear();
            for (DocumentSnapshot doc : snapshots) {
                Board board = doc.toObject(Board.class);
                if (board != null) {
                    if (board.getId() == null || board.getId().isEmpty()) {
                        board.setId(doc.getId());
                    }
                    // Hide archived boards from Lab Staff view
                    if (!"archived".equalsIgnoreCase(board.getStatus())) {
                        allBoards.add(board);
                    }
                }
            }
            updateSummary();
            applyTabFilter();
        });
    }

    private void updateSummary() {
        int total = allBoards.size();
        int available = 0;
        int inUse = 0;
        int maintenance = 0;

        for (Board board : allBoards) {
            String status = board.getStatus();
            if ("available".equalsIgnoreCase(status)) {
                available++;
            } else if ("in-use".equalsIgnoreCase(status)) {
                inUse++;
            } else if ("maintenance".equalsIgnoreCase(status)) {
                maintenance++;
            }
        }

        tvBoardSummary.setText(getString(R.string.board_summary_format, total, available, inUse, maintenance));
        tvBoardSummary.setVisibility(View.VISIBLE);
    }

    private void applyTabFilter() {
        visibleBoards.clear();
        for (Board board : allBoards) {
            boolean matchesTab = !"maintenance".equals(currentTab)
                    || "maintenance".equalsIgnoreCase(board.getStatus());

            String name = board.getName() != null ? board.getName().toLowerCase(Locale.ROOT) : "";
            String family = board.getFamily() != null ? board.getFamily().toLowerCase(Locale.ROOT) : "";
            String protocol = board.getProtocol() != null ? board.getProtocol().toLowerCase(Locale.ROOT) : "";
            boolean matchesSearch = searchQuery.isEmpty()
                    || name.contains(searchQuery)
                    || family.contains(searchQuery)
                    || protocol.contains(searchQuery);

            if (matchesTab && matchesSearch) {
                visibleBoards.add(board);
            }
        }

        boardAdapter.updateList(visibleBoards);

        if (visibleBoards.isEmpty()) {
            int emptyRes = "maintenance".equals(currentTab)
                    ? R.string.no_maintenance_boards
                    : R.string.no_boards_available;
            tvEmptyMessage.setText(emptyRes);
            showState(false, true, false, false);
        } else {
            showState(false, false, false, true);
        }
    }

    private void showBoardOptionsDialog(Board board) {
        String[] options = {
                getString(R.string.view_details),
                getString(R.string.change_status)
        };

        new AlertDialog.Builder(this)
                .setTitle(board.getName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showBoardDetailsDialog(board);
                    } else if (which == 1) {
                        showStatusDialog(board);
                    }
                })
                .show();
    }

    private void showBoardDetailsDialog(Board board) {
        String name = board.getName() != null ? board.getName() : "N/A";
        String family = board.getFamily() != null ? board.getFamily() : "N/A";
        String protocol = board.getProtocol() != null ? board.getProtocol() : "N/A";
        String status = board.getStatus() != null ? board.getStatus().toUpperCase(Locale.ROOT) : "UNKNOWN";
        String id = board.getId() != null ? board.getId() : "N/A";
        String owner = board.getCreatedBy() != null && !board.getCreatedBy().isEmpty() ? board.getCreatedBy() : "Admin";
        String created = ValidationUtils.formatTimestamp(board.getCreatedAt());
        String updated = ValidationUtils.formatTimestamp(board.getUpdatedAt());

        String message = getString(R.string.board_details_format,
                name, family, protocol, status, id, owner, created, updated);

        new AlertDialog.Builder(this)
                .setTitle(R.string.board_details)
                .setMessage(message)
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void showStatusDialog(Board board) {
        String[] statusLabels = {"Available", "In-Use", "Maintenance"};
        String[] statusValues = {"available", "in-use", "maintenance"};

        int checkedIndex = 0;
        for (int i = 0; i < statusValues.length; i++) {
            if (statusValues[i].equalsIgnoreCase(board.getStatus())) {
                checkedIndex = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.change_status)
                .setSingleChoiceItems(statusLabels, checkedIndex, (dialog, which) -> {
                    dialog.dismiss();
                    updateBoardStatus(board, statusValues[which]);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateBoardStatus(Board board, String newStatus) {
        if (board.getId() == null || board.getId().isEmpty()) {
            return;
        }
        if (!isNetworkAvailable()) {
            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_SHORT).show();
            return;
        }

        long now = System.currentTimeMillis();
        // Firestore rules allow Staff to update ONLY "status" and "updatedAt"
        db.collection("Boards").document(board.getId())
                .update("status", newStatus, "updatedAt", now)
                .addOnSuccessListener(aVoid -> {
                    board.setStatus(newStatus);
                    board.setUpdatedAt(now);
                    updateSummary();
                    applyTabFilter();
                    Toast.makeText(this, R.string.board_status_updated, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, getString(R.string.failed_to_update_board, e.getMessage()), Toast.LENGTH_SHORT).show());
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

    private void showState(boolean loading, boolean empty, boolean error, boolean content) {
        layoutLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        layoutError.setVisibility(error ? View.VISIBLE : View.GONE);
        rvBoards.setVisibility(content ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (boardsListener != null) {
            boardsListener.remove();
            boardsListener = null;
        }
        super.onDestroy();
    }
}
