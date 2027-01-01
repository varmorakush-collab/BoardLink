package com.example.boardlink.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.boardlink.R;
import com.example.boardlink.data.model.Board;

import java.util.List;
import java.util.Locale;

public class BoardAdapter extends RecyclerView.Adapter<BoardAdapter.BoardViewHolder> {

    private List<Board> boardList;
    private final OnBoardClickListener listener;

    public interface OnBoardClickListener {
        void onBoardClick(Board board);
    }

    public BoardAdapter(List<Board> boardList) {
        this(boardList, null);
    }

    public BoardAdapter(List<Board> boardList, OnBoardClickListener listener) {
        this.boardList = boardList;
        this.listener = listener;
    }

    public void updateList(List<Board> newList) {
        this.boardList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BoardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_board, parent, false);
        return new BoardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BoardViewHolder holder, int position) {
        Board board = boardList.get(position);
        Context context = holder.itemView.getContext();

        String name = board.getName();
        String family = board.getFamily();
        String protocol = board.getProtocol();
        String status = board.getStatus();

        holder.tvBoardName.setText(name != null && !name.isEmpty() ? name : "Unnamed Board");

        if (family != null && !family.isEmpty()) {
            holder.tvBoardFamily.setText(family);
            holder.tvBoardFamily.setVisibility(View.VISIBLE);
        } else {
            holder.tvBoardFamily.setVisibility(View.GONE);
        }

        String protocolText = protocol != null && !protocol.isEmpty() ? protocol : "N/A";
        holder.tvBoardProtocol.setText(context.getString(R.string.board_protocol_value, protocolText));

        String statusText = status != null && !status.isEmpty() ? status.toUpperCase(Locale.ROOT) : "UNKNOWN";
        holder.tvBoardStatus.setText(statusText);

        int statusColorRes;
        if ("available".equalsIgnoreCase(status)) {
            statusColorRes = R.color.success;
        } else if ("in-use".equalsIgnoreCase(status)) {
            statusColorRes = R.color.primary;
        } else if ("maintenance".equalsIgnoreCase(status)) {
            statusColorRes = R.color.error;
        } else if ("archived".equalsIgnoreCase(status)) {
            statusColorRes = R.color.textSecondary;
        } else {
            statusColorRes = R.color.textSecondary;
        }
        holder.tvBoardStatus.setTextColor(ContextCompat.getColor(context, statusColorRes));

        if (listener != null) {
            holder.itemView.setOnClickListener(v -> listener.onBoardClick(board));
        } else {
            holder.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return boardList != null ? boardList.size() : 0;
    }

    public static class BoardViewHolder extends RecyclerView.ViewHolder {
        TextView tvBoardName, tvBoardFamily, tvBoardProtocol, tvBoardStatus;

        public BoardViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBoardName = itemView.findViewById(R.id.tvBoardName);
            tvBoardFamily = itemView.findViewById(R.id.tvBoardFamily);
            tvBoardProtocol = itemView.findViewById(R.id.tvBoardProtocol);
            tvBoardStatus = itemView.findViewById(R.id.tvBoardStatus);
        }
    }
}
