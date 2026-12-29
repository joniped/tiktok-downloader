package com.vyke.digital.tiktok.downloader;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface TikTokApiService {
    @GET("api/download")
    Call<TikTokResponse> downloadMedia(@Query("url") String url);
}
