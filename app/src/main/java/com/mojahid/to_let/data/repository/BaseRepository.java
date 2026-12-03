package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.dto.ApiError;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public abstract class BaseRepository {

    public interface ResultCallback<T> {
        void onComplete(@NonNull ApiResult<T> result);
    }

    protected final SessionManager sessionManager;
    protected final ApiErrorParser errorParser;
    protected final SessionEventBus sessionEventBus;

    protected BaseRepository(
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        this.sessionManager = sessionManager;
        this.errorParser = errorParser;
        this.sessionEventBus = sessionEventBus;
    }

    protected <T> void enqueue(
            @NonNull Call<T> call,
            boolean protectedEndpoint,
            @NonNull ResultCallback<T> callback
    ) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onComplete(ApiResult.success(response.body()));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (protectedEndpoint && err.getStatusCode() == 401) {
                    if (sessionManager.hasToken()) {
                        sessionManager.clearSession();
                        sessionEventBus.emitSessionExpired("Your session has expired. Please sign in again.");
                    }
                    callback.onComplete(ApiResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(ApiResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }
}
