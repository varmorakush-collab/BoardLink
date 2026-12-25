package com.example.boardlink.data.repository;

import androidx.lifecycle.MutableLiveData;

import com.example.boardlink.data.model.Board;
import com.example.boardlink.network.ApiClient;
import com.example.boardlink.network.ApiService;
import com.example.boardlink.utils.Resource;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BoardRepository {
    private final ApiService apiService;

    public BoardRepository() {
        apiService = ApiClient.getClient().create(ApiService.class);
    }

    public MutableLiveData<Resource<List<Board>>> getBoards() {
        MutableLiveData<Resource<List<Board>>> data = new MutableLiveData<>();
        data.setValue(Resource.loading(null));

        apiService.getBoards().enqueue(new Callback<List<Board>>() {
            @Override
            public void onResponse(Call<List<Board>> call, Response<List<Board>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    data.setValue(Resource.success(response.body()));
                } else {
                    data.setValue(Resource.error(response.message(), null));
                }
            }

            @Override
            public void onFailure(Call<List<Board>> call, Throwable t) {
                data.setValue(Resource.error(t.getMessage(), null));
            }
        });
        return data;
    }
}