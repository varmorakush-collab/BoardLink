package com.example.boardlink.ui.admin;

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
import com.example.boardlink.adapter.UserAdapter;
import com.example.boardlink.data.model.Board;
import com.example.boardlink.data.model.User;
import com.example.boardlink.ui.profile.ProfileActivity;
import com.example.boardlink.utils.ValidationUtils;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminDashboardActivity extends AppCompatActivity {

    private RecyclerView rvContent;
    private View layoutLoading;
    private View layoutEmpty;
    private View layoutError;
    private View layoutBoardFilters;
    private TextView tvBoardSummary;
    private TextView tvEmptyMessage;
    private TextView tvErrorMessage;
    private TextView tvUsersTab;
    private TextView tvBoardsTab;
    private TextView btnFilterAll, btnFilterAvailable, btnFilterInUse, btnFilterMaintenance;
    private EditText etSearch;
    private TextView tvHeader;
    private Button btnAddBoard;

    private UserAdapter userAdapter;
    private BoardAdapter boardAdapter;
    private final List<User> userList = new ArrayList<>();
    private final List<Board> boardList = new ArrayList<>();
    private final List<Board> visibleBoards = new ArrayList<>();

    private FirebaseFirestore db;
    private String currentTab = "users";
    private String selectedFilter = "all";
    private String boardSearchQuery = "";
    private boolean isFirstResume = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();

        rvContent = findViewById(R.id.rvContent);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        layoutBoardFilters = findViewById(R.id.layoutBoardFilters);
        tvBoardSummary = findViewById(R.id.tvBoardSummary);
        tvEmptyMessage = layoutEmpty.findViewById(R.id.tvEmptyMessage);
        tvErrorMessage = layoutError.findViewById(R.id.tvErrorMessage);
        Button btnRetry = layoutError.findViewById(R.id.btnRetry);

        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterAvailable = findViewById(R.id.btnFilterAvailable);
        btnFilterInUse = findViewById(R.id.btnFilterInUse);
        btnFilterMaintenance = findViewById(R.id.btnFilterMaintenance);

        tvUsersTab = findViewById(R.id.tvUsers);
        tvBoardsTab = findViewById(R.id.tvBoards);
        etSearch = findViewById(R.id.etSearchUser);
        tvHeader = findViewById(R.id.tvHeader);
        btnAddBoard = findViewById(R.id.btnAddBoard);

        rvContent.setLayoutManager(new LinearLayoutManager(this));

        userAdapter = new UserAdapter(userList, this::showUserStatusDialog);
        boardAdapter = new BoardAdapter(visibleBoards, this::showBoardOptionsDialog);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if ("users".equals(currentTab)) {
                    filterUsers(s.toString());
                } else {
                    boardSearchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                    applyBoardFilters();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnFilterAll.setOnClickListener(v -> selectFilter("all"));
        btnFilterAvailable.setOnClickListener(v -> selectFilter("available"));
        btnFilterInUse.setOnClickListener(v -> selectFilter("in-use"));
        btnFilterMaintenance.setOnClickListener(v -> selectFilter("maintenance"));

        btnAddBoard.setOnClickListener(v -> startActivity(new Intent(this, AddBoardActivity.class)));

        btnRetry.setOnClickListener(v -> {
            if ("boards".equals(currentTab)) {
                fetchBoards();
            } else {
                fetchUsers();
            }
        });

        setupBottomNav();
        loadUsersTab(); // default tab
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
            return;
        }
        // Refresh boards list after returning from AddBoardActivity (add/edit)
        if ("boards".equals(currentTab)) {
            fetchBoards();
        }
    }

    private void loadUsersTab() {
        currentTab = "users";
        tvHeader.setText(R.string.manage_users);
        etSearch.setHint(R.string.search_users_hint);
        etSearch.setText("");
        tvBoardSummary.setVisibility(View.GONE);
        layoutBoardFilters.setVisibility(View.GONE);
        btnAddBoard.setVisibility(View.GONE);
        tvUsersTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tvBoardsTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        rvContent.setAdapter(userAdapter);
        fetchUsers();
    }

    private void loadBoardsTab() {
        currentTab = "boards";
        tvHeader.setText(R.string.manage_boards);
        etSearch.setHint(R.string.search_boards_hint);
        etSearch.setText("");
        boardSearchQuery = "";
        layoutBoardFilters.setVisibility(View.VISIBLE);
        btnAddBoard.setVisibility(View.VISIBLE);
        tvUsersTab.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        tvBoardsTab.setTextColor(ContextCompat.getColor(this, R.color.primary));
        rvContent.setAdapter(boardAdapter);
        fetchBoards();
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        int active = ContextCompat.getColor(this, R.color.primary);
        int inactive = ContextCompat.getColor(this, R.color.textSecondary);

        btnFilterAll.setTextColor("all".equals(filter) ? active : inactive);
        btnFilterAvailable.setTextColor("available".equals(filter) ? active : inactive);
        btnFilterInUse.setTextColor("in-use".equals(filter) ? active : inactive);
        btnFilterMaintenance.setTextColor("maintenance".equals(filter) ? active : inactive);

        applyBoardFilters();
    }

    // ---------------- USERS ----------------

    private void fetchUsers() {
        showState(true, false, false, false);

        db.collection("Users").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    userList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        User user = doc.toObject(User.class);
                        if (user != null) {
                            userList.add(user);
                        }
                    }
                    userAdapter.updateList(userList);

                    if (userList.isEmpty()) {
                        tvEmptyMessage.setText(R.string.no_data_available);
                        showState(false, true, false, false);
                    } else {
                        showState(false, false, false, true);
                    }
                })
                .addOnFailureListener(e -> {
                    tvErrorMessage.setText(getString(R.string.an_error_occurred));
                    Toast.makeText(this, "Failed to load users: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showState(false, false, true, false);
                });
    }

    private void filterUsers(String query) {
        List<User> filteredList = new ArrayList<>();
        for (User user : userList) {
            if (user.getEmail() != null && user.getEmail().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) {
                filteredList.add(user);
            }
        }
        userAdapter.updateList(filteredList);

        if (filteredList.isEmpty()) {
            tvEmptyMessage.setText(R.string.no_data_available);
            showState(false, true, false, false);
        } else {
            showState(false, false, false, true);
        }
    }

    private void showUserStatusDialog(User user) {
        String newStatus = "active".equalsIgnoreCase(user.getStatus()) ? "disabled" : "active";

        new AlertDialog.Builder(this)
                .setTitle(R.string.change_status)
                .setMessage("Do you want to change the status of " + user.getEmail() + " to " + newStatus.toUpperCase(Locale.ROOT) + "?")
                .setPositiveButton(R.string.yes, (dialog, which) -> updateUserStatus(user, newStatus))
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void updateUserStatus(User user, String newStatus) {
        if (!isNetworkAvailable()) {
            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_SHORT).show();
            return;
        }
        db.collection("Users").document(user.getUid())
                .update("status", newStatus)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show();
                    user.setStatus(newStatus);
                    userAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // ---------------- BOARDS ----------------

    private void fetchBoards() {
        showState(true, false, false, false);

        db.collection("Boards").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boardList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Board board = doc.toObject(Board.class);
                        if (board != null) {
                            if (board.getId() == null || board.getId().isEmpty()) {
                                board.setId(doc.getId());
                            }
                            boardList.add(board);
                        }
                    }
                    updateBoardSummary();
                    applyBoardFilters();
                })
                .addOnFailureListener(e -> {
                    tvErrorMessage.setText(getString(R.string.failed_to_load_boards, e.getMessage()));
                    showState(false, false, true, false);
                });
    }

    private void updateBoardSummary() {
        int total = boardList.size();
        int available = 0;
        int inUse = 0;
        int maintenance = 0;

        for (Board board : boardList) {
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

    private void applyBoardFilters() {
        visibleBoards.clear();
        for (Board board : boardList) {
            boolean matchesStatus = "all".equals(selectedFilter)
                    || selectedFilter.equalsIgnoreCase(board.getStatus());

            String name = board.getName() != null ? board.getName().toLowerCase(Locale.ROOT) : "";
            String family = board.getFamily() != null ? board.getFamily().toLowerCase(Locale.ROOT) : "";
            String protocol = board.getProtocol() != null ? board.getProtocol().toLowerCase(Locale.ROOT) : "";
            boolean matchesSearch = boardSearchQuery.isEmpty()
                    || name.contains(boardSearchQuery)
                    || family.contains(boardSearchQuery)
                    || protocol.contains(boardSearchQuery);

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

    private void showBoardOptionsDialog(Board board) {
        String[] options = {
                getString(R.string.view_details),
                getString(R.string.edit_board),
                getString(R.string.change_status),
                getString(R.string.archive_board),
                getString(R.string.delete_board)
        };

        new AlertDialog.Builder(this)
                .setTitle(board.getName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showBoardDetailsDialog(board);
                    } else if (which == 1) {
                        openEditBoard(board);
                    } else if (which == 2) {
                        showBoardStatusDialog(board);
                    } else if (which == 3) {
                        showArchiveBoardDialog(board);
                    } else if (which == 4) {
                        showDeleteBoardDialog(board);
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

    private void openEditBoard(Board board) {
        Intent intent = new Intent(this, AddBoardActivity.class);
        intent.putExtra(AddBoardActivity.EXTRA_BOARD_ID, board.getId());
        intent.putExtra(AddBoardActivity.EXTRA_BOARD_NAME, board.getName());
        intent.putExtra(AddBoardActivity.EXTRA_BOARD_FAMILY, board.getFamily());
        intent.putExtra(AddBoardActivity.EXTRA_BOARD_PROTOCOL, board.getProtocol());
        startActivity(intent);
    }

    private void showBoardStatusDialog(Board board) {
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
                    updateBoardStatus(board, statusValues[which], R.string.board_status_updated);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showArchiveBoardDialog(Board board) {
        String boardName = board.getName() != null ? board.getName() : "this board";

        new AlertDialog.Builder(this)
                .setTitle(R.string.archive_board)
                .setMessage(getString(R.string.archive_board_confirm, boardName))
                .setPositiveButton(R.string.archive, (dialog, which) ->
                        updateBoardStatus(board, "archived", R.string.board_archived_success))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateBoardStatus(Board board, String newStatus, int successMsgRes) {
        if (board.getId() == null || board.getId().isEmpty()) {
            return;
        }
        if (!isNetworkAvailable()) {
            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_SHORT).show();
            return;
        }
        long now = System.currentTimeMillis();
        db.collection("Boards").document(board.getId())
                .update("status", newStatus, "updatedAt", now)
                .addOnSuccessListener(aVoid -> {
                    board.setStatus(newStatus);
                    board.setUpdatedAt(now);
                    updateBoardSummary();
                    applyBoardFilters();
                    Toast.makeText(this, successMsgRes, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, getString(R.string.failed_to_update_board, e.getMessage()), Toast.LENGTH_SHORT).show());
    }

    private void showDeleteBoardDialog(Board board) {
        String boardName = board.getName() != null ? board.getName() : "this board";

        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_board)
                .setMessage(getString(R.string.delete_board_confirm, boardName))
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteBoard(board))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteBoard(Board board) {
        if (board.getId() == null || board.getId().isEmpty()) {
            return;
        }
        if (!isNetworkAvailable()) {
            Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_SHORT).show();
            return;
        }
        db.collection("Boards").document(board.getId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    boardList.remove(board);
                    updateBoardSummary();
                    applyBoardFilters();
                    Toast.makeText(this, R.string.board_deleted_success, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, getString(R.string.failed_to_delete_board, e.getMessage()), Toast.LENGTH_SHORT).show());
    }

    // ---------------- HELPERS ----------------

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
        rvContent.setVisibility(content ? View.VISIBLE : View.GONE);
    }

    private void setupBottomNav() {
        findViewById(R.id.tabUsers).setOnClickListener(v -> loadUsersTab());
        findViewById(R.id.tabBoards).setOnClickListener(v -> loadBoardsTab());
        findViewById(R.id.tabProfile).setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, ProfileActivity.class)));
    }
}
