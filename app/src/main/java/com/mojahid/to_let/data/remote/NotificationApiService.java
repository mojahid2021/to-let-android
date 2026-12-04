package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.NotificationCountDto;
import com.mojahid.to_let.data.remote.dto.NotificationDto;
import com.mojahid.to_let.data.remote.dto.PushDeviceDto;
import com.mojahid.to_let.data.remote.dto.RegisterDeviceRequest;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface NotificationApiService {

    @GET("api/v1/notifications")
    Call<List<NotificationDto>> getNotifications(
            @Nullable @Query("unreadOnly") Boolean unreadOnly,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/notifications/unread-count")
    Call<NotificationCountDto> getUnreadCount();

    @PATCH("api/v1/notifications/{id}/read")
    Call<NotificationDto> markRead(@Path("id") String id);

    @POST("api/v1/notifications/read-all")
    Call<NotificationCountDto> markAllRead();

    @POST("api/v1/notifications/devices")
    Call<PushDeviceDto> registerDevice(@Body RegisterDeviceRequest request);

    // 204 has no body, so BaseRepository.enqueue (which needs a body) cannot be used for it.
    @DELETE("api/v1/notifications/devices/{id}")
    Call<ResponseBody> removeDevice(@Path("id") String id);
}
