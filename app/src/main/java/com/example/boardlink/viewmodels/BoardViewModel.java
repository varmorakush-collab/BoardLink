package com.example.boardlink.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.boardlink.models.Board;
import com.example.boardlink.network.ApiClient;
import com.example.boardlink.network.ApiService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BoardViewModel extends ViewModel {
    private final MutableLiveData<List<Board>> boards = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final ApiService apiService;

    public BoardViewModel() {
        apiService = ApiClient.getClient().create(ApiService.class);
    }

    public LiveData<List<Board>> getBoards() {
        return boards;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void fetchBoards() {
        apiService.getBoards().enqueue(new Callback<List<Board>>() {
            @Override
            public void onResponse(Call<List<Board>> call, Response<List<Board>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    boards.setValue(response.body());
                } else {
                    error.setValue("Failed to fetch boards: " + response.message());
                }
            }

            @Override
            public void onFailure(Call<List<Board>> call, Throwable t) {
                error.setValue("API Error: " + t.getMessage());
            }
        });
    }
}
