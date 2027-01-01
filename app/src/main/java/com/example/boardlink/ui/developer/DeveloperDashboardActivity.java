package com.example.boardlink.ui.developer;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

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

public class DeveloperDashboardActivity extends AppCompatActivity {

    private TextView tvHeader;
    private TextView tvBoardsTab;
    private TextView tvReservationsTab;
    private TextView tvBoardSummary;
    private TextView tvEmptyMessage;
    private TextView tvErrorMessage;
    private TextView btnFilterAll, btnFilterAvailable, btnFilterInUse, btnFilterMaintenance;
    private EditText etSearchBoard;
    private RecyclerView rvBoards;
    private View layoutBoardControls;
    private View layoutLoading;
    private View layoutEmpty;
    private View layoutError;

    private BoardAdapter boardAdapter;
    private final List<Board> allBoards = new ArrayList<>();
    private final List<Board> visibleBoards = new ArrayList<>();

    private FirebaseFirestore db;
    private ListenerRegistration boardsListener;
    private String currentTab = "boards";
    private String selectedFilter = "all";
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_developer_dashboard);

        db = FirebaseFirestore.getInstance();

        tvHeader = findViewById(R.id.tvHeader);
        tvBoardsTab = findViewById(R.id.tvBoards);
        tvReservationsTab = findViewById(R.id.tvReservations);
        layoutBoardControls = findViewById(R.id.layoutBoardControls);
        tvBoardSummary = findViewById(R.id.tvBoardSummary);
        etSearchBoard = findViewById(R.id.etSearchBoard);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterAvailable = findViewById(R.id.btnFilterAvailable);
        btnFilterInUse = findViewById(R.id.btnFilterInUse);
        btnFilterMaintenance = findViewById(R.id.btnFilterMaintenance);

        rvBoards = findViewById(R.id.rvBoards);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvEmptyMessage = layoutEmpty.findViewById(R.id.tvEmptyMessage);
        tvErrorMessage = layoutError.findViewById(R.id.tvErrorMessage);
        Button btnRetry = layoutError.findViewById(R.id.btnRetry);

        rvBoards.setLayoutManager(new LinearLayoutManager(this));
        boardAdapter = new BoardAdapter(visibleBoards, this::showBoardDetailsDialog);
        rvBoards.setAdapter(boardAdapter);

        setupSearchAndFilters();
        btnRetry.setOnClickListener(v -> startBoardsListener());

        setupBottomNav();
        loadBoardsTab();
    }

    private void setupSearchAndFilters() {
        etSearchBoard.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnFilterAll.setOnClickListener(v -> selectFilter("all"));
        btnFilterAvailable.setOnClickListener(v -> selectFilter("available"));
        btnFilterInUse.setOnClickListener(v -> selectFilter("in-use"));
        btnFilterMaintenance.setOnClickListener(v -> selectFilter("maintenance"));
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        int active = ContextCompat.getColor(this, R.color.primary);
        int inactive = ContextCompat.getColor(this, R.color.textSecondary);

        btnFilterAll.setTextColor("all".equals(filter) ? active : inactive);
        btnFilterAvailable.setTextColor("available".equals(filter) ? active : inactive);
        btnFilterInUse.setTextColor("in-use".equals(filter) ? active : inactive);
        btnFilterMaintenance.setTextColor("maintenance".equals(filter) ? active : inactive);

        applyFilters();
    }

    private void setupBottomNav() {
        findViewById(R.id.tabBoards).setOnClickListener(v -> loadBoardsTab());
        findViewById(R.id.tabReservations).setOnClickListener(v -> loadReservationsTab());
        findViewById(R.id.tabProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadBoardsTab() {
        currentTab = "boards";
        tvHeader.setText(R.string.boards);
        layoutBoardControls.setVisibility(View.VISIBLE);
        tvBoardsTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tvReservationsTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        startBoardsListener();
    }

    private void loadReservationsTab() {
        currentTab = "reservations";
        tvHeader.setText(R.string.reservations);
        layoutBoardControls.setVisibility(View.GONE);
        tvBoardsTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        tvReservationsTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tvEmptyMessage.setText(R.string.reservations_coming_soon);
        showState(false, true, false, false);
    }

    private void startBoardsListener() {
        if (boardsListener != null) {
            boardsListener.remove();
            boardsListener = null;
        }
        showState(true, false, false, false);

        // Live listener keeps Developer Dashboard automatically in sync with Admin/Staff changes
        boardsListener = db.collection("Boards").addSnapshotListener((snapshots, error) -> {
            if (!"boards".equals(currentTab)) {
                return;
            }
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
                    // Hide archived boards from Developer view
                    if (!"archived".equalsIgnoreCase(board.getStatus())) {
                        allBoards.add(board);
                    }
                }
            }
            updateSummary();
            applyFilters();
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

    private void applyFilters() {
        visibleBoards.clear();
        for (Board board : allBoards) {
            boolean matchesStatus = "all".equals(selectedFilter)
                    || selectedFilter.equalsIgnoreCase(board.getStatus());

            String name = board.getName() != null ? board.getName().toLowerCase(Locale.ROOT) : "";
            String family = board.getFamily() != null ? board.getFamily().toLowerCase(Locale.ROOT) : "";
            String protocol = board.getProtocol() != null ? board.getProtocol().toLowerCase(Locale.ROOT) : "";
            boolean matchesSearch = searchQuery.isEmpty()
                    || name.contains(searchQuery)
                    || family.contains(searchQuery)
                    || protocol.contains(searchQuery);

            if (matchesStatus && matchesSearch) {
                visibleBoards.add(board);
            }
        }

        boardAdapter.updateList(visibleBoards);

        if (visibleBoards.isEmpty()) {
            tvEmptyMessage.setText(R.string.no_boards_available);
            showState(false, true, false, false);
        } else {
            showState(false, false, false, true);
        }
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
