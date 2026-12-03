package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.UserApiService;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestBody;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.UpdateProfileRequest;
import com.mojahid.to_let.data.remote.dto.UserDto;

import java.util.List;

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
}
