package com.example.boardlink.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.boardlink.data.model.Board;
import com.example.boardlink.data.repository.BoardRepository;
import com.example.boardlink.utils.Resource;

import java.util.List;

public class BoardViewModel extends ViewModel {
    private final BoardRepository repository;
    private LiveData<Resource<List<Board>>> boards;

    public BoardViewModel() {
        repository = new BoardRepository();
    }

    public LiveData<Resource<List<Board>>> getBoards() {
        if (boards == null) {
            boards = repository.getBoards();
        }
        return boards;
    }
}