package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.UserApiService;
import com.google.gson.JsonObject;
import com.mojahid.to_let.data.remote.dto.ApiError;
import com.mojahid.to_let.data.remote.dto.DeleteAccountRequest;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestBody;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.UpdateProfileRequest;
import com.mojahid.to_let.data.remote.dto.UserDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserRepository extends BaseRepository {

    private final UserApiService api;

    public UserRepository(
            @NonNull UserApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getProfile(@NonNull ResultCallback<UserDto> callback) {
        enqueue(api.getProfile(), true, result -> {
            if (result.isSuccess() && result.getData() != null) {
                sessionManager.saveUserOnly(result.getData());
                if (result.getData().getPermissions() != null) {
                    sessionEventBus.emitSessionUpdated();
                }
            }
            callback.onComplete(result);
        });
    }

    public void updateProfile(
            @NonNull String firstName,
            @NonNull String lastName,
            @NonNull ResultCallback<UserDto> callback
    ) {
        enqueue(api.updateProfile(new UpdateProfileRequest(firstName, lastName)), true, result -> {
            if (result.isSuccess() && result.getData() != null) {
                sessionManager.saveUserOnly(result.getData());
                if (result.getData().getPermissions() != null) {
                    sessionEventBus.emitSessionUpdated();
                }
            }
            callback.onComplete(result);
        });
    }

    public void createLandlordUpgradeRequest(
            @NonNull List<String> imageKeys,
            @Nullable String reason,
            @NonNull ResultCallback<LandlordUpgradeRequestDto> callback
    ) {
        String cleanReason = (reason != null && !reason.trim().isEmpty()) ? reason.trim() : null;
        enqueue(api.createUpgradeRequest(new LandlordUpgradeRequestBody(imageKeys, cleanReason)), true, callback);
    }

    public void getMyUpgradeRequests(@NonNull ResultCallback<List<LandlordUpgradeRequestDto>> callback) {
        enqueue(api.getMyUpgradeRequests(), true, callback);
    }

    public void createTenantVerification(
            @NonNull List<String> imageKeys,
            @NonNull ResultCallback<LandlordUpgradeRequestDto> callback
    ) {
        enqueue(api.createTenantVerification(new LandlordUpgradeRequestBody(imageKeys, null)), true, callback);
    }

    public void getMyTenantVerifications(@NonNull ResultCallback<List<LandlordUpgradeRequestDto>> callback) {
        enqueue(api.getMyTenantVerifications(), true, callback);
    }

    public void exportMyData(@NonNull ResultCallback<JsonObject> callback) {
        enqueue(api.exportMyData(), true, callback);
    }

    // 204 has no body, which enqueue() treats as a failure.
    public void deleteMyAccount(@NonNull String password, @NonNull ResultCallback<Boolean> callback) {
        api.deleteMyAccount(new DeleteAccountRequest(password)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    sessionManager.clearSession();
                    callback.onComplete(ApiResult.success(Boolean.TRUE));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 401) {
                    callback.onComplete(ApiResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(ApiResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }
}
