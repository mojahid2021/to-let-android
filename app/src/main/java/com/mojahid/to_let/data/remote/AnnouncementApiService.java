package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.AnnouncementDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface AnnouncementApiService {

    @GET("api/v1/announcements")
    Call<List<AnnouncementDto>> getAnnouncements(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );
}
