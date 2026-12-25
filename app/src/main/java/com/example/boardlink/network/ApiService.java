package com.example.boardlink.network;

import com.example.boardlink.data.model.Board;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface ApiService {
    @GET("boards")
    Call<List<Board>> getBoards();

    @GET("boards/{family}")
    Call<List<Board>> getBoardsByFamily(@Path("family") String family);
}
