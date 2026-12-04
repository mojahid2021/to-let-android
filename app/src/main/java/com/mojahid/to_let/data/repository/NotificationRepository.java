package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.NotificationApiService;
import com.mojahid.to_let.data.remote.dto.NotificationCountDto;
import com.mojahid.to_let.data.remote.dto.NotificationDto;
import com.mojahid.to_let.data.remote.dto.PushDeviceDto;
import com.mojahid.to_let.data.remote.dto.RegisterDeviceRequest;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationRepository extends BaseRepository {

    private final NotificationApiService api;

    public NotificationRepository(
            @NonNull NotificationApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getNotifications(boolean unreadOnly, int page, int limit,
                                 @NonNull ResultCallback<List<NotificationDto>> callback) {
        enqueue(api.getNotifications(unreadOnly, page, limit), true, callback);
    }

    public void getUnreadCount(@NonNull ResultCallback<NotificationCountDto> callback) {
        enqueue(api.getUnreadCount(), true, callback);
    }

    public void markRead(@NonNull String id, @NonNull ResultCallback<NotificationDto> callback) {
        enqueue(api.markRead(id), true, callback);
    }

    public void markAllRead(@NonNull ResultCallback<NotificationCountDto> callback) {
        enqueue(api.markAllRead(), true, callback);
    }

    public void registerDevice(@NonNull String token, @NonNull String platform,
                               @NonNull ResultCallback<PushDeviceDto> callback) {
        enqueue(api.registerDevice(new RegisterDeviceRequest(token, platform)), true, callback);
    }

    public void removeDevice(@NonNull String id, @NonNull ResultCallback<ResponseBody> callback) {
        Call<ResponseBody> call = api.removeDevice(id);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> c, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    callback.onComplete(ApiResult.success(response.body() != null ? response.body() : ResponseBody.create(null, new byte[0])));
                    return;
                }
                var err = errorParser.parse(response);
                callback.onComplete(err.getStatusCode() == 401
                        ? ApiResult.unauthorized(err.getMessage())
                        : ApiResult.error(err.getStatusCode(), err.getMessage()));
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> c, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }
}
