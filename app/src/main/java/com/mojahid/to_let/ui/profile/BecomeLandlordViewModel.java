package com.mojahid.to_let.ui.profile;

import android.app.Application;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.MediaUploadItem;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.MediaRepository;
import com.mojahid.to_let.data.repository.UserRepository;
import com.mojahid.to_let.util.Event;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BecomeLandlordViewModel extends AndroidViewModel {

    private final UserRepository userRepository;
    private final MediaRepository mediaRepository;
    private final AuthRepository authRepository;
    private final SessionManager sessionManager;
    private boolean tenantMode;

    private final MutableLiveData<LandlordUpgradeRequestDto> latestRequest = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadingStatus = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<LandlordUpgradeRequestDto>> submittedSuccess = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> landlordPermissionsUnlocked = new MutableLiveData<>();

    public BecomeLandlordViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        this.userRepository = app.getUserRepository();
        this.mediaRepository = app.getMediaRepository();
        this.authRepository = app.getAuthRepository();
        this.sessionManager = app.getSessionManager();
    }

    public LiveData<LandlordUpgradeRequestDto> getLatestRequest() {
        return latestRequest;
    }

    public LiveData<Boolean> getLoadingStatus() {
        return loadingStatus;
    }

    public LiveData<Boolean> getSubmitting() {
        return submitting;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<LandlordUpgradeRequestDto>> getSubmittedSuccess() {
        return submittedSuccess;
    }

    public LiveData<Event<Boolean>> getLandlordPermissionsUnlocked() {
        return landlordPermissionsUnlocked;
    }

    public void setTenantMode(boolean tenantMode) {
        this.tenantMode = tenantMode;
    }

    public void loadExistingStatus() {
        String viewPermission = tenantMode
                ? PermissionConstants.USER_TENANT_VERIFICATION_VIEW
                : PermissionConstants.USER_UPGRADE_REQUEST_VIEW;
        if (!sessionManager.hasPermission(viewPermission)) {
            return;
        }
        loadingStatus.setValue(true);
        UserRepository.ResultCallback<List<LandlordUpgradeRequestDto>> onLoaded = result -> {
            loadingStatus.setValue(false);
            if (result.isSuccess() && result.getData() != null && !result.getData().isEmpty()) {
                LandlordUpgradeRequestDto latest = result.getData().get(0);
                latestRequest.setValue(latest);
                if (!tenantMode && "APPROVED".equalsIgnoreCase(latest.getStatus())) {
                    refreshPermissionsAfterApproval();
                }
            }
        };
        if (tenantMode) {
            userRepository.getMyTenantVerifications(onLoaded);
        } else {
            userRepository.getMyUpgradeRequests(onLoaded);
        }
    }

    private void refreshPermissionsAfterApproval() {
        authRepository.fetchMe(meResult -> {
            if (sessionManager.hasAnyPermission(
                    com.mojahid.to_let.data.local.PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                    com.mojahid.to_let.data.local.PermissionConstants.PROPERTY_CREATE)) {
                landlordPermissionsUnlocked.setValue(new Event<>(true));
            }
        });
    }

    public void submitUpgradeRequest(
            @NonNull Context context,
            @NonNull Uri frontNidUri,
            @NonNull Uri backNidUri,
            @Nullable String reason
    ) {
        errorMessage.setValue(null);
        submitting.setValue(true);

        List<Uri> uris = Arrays.asList(frontNidUri, backNidUri);
        mediaRepository.uploadImages(context, uris, MediaRepository.PURPOSE_KYC, uploadResult -> {
            if (!uploadResult.isSuccess() || uploadResult.getData() == null) {
                submitting.setValue(false);
                if (!uploadResult.getMessage().isEmpty()) {
                    errorMessage.setValue(uploadResult.getMessage());
                }
                return;
            }
            List<String> keys = new ArrayList<>();
            for (MediaUploadItem item : uploadResult.getData()) {
                if (item.getKey() != null && !item.getKey().isEmpty()) {
                    keys.add(item.getKey());
                }
            }
            if (keys.size() < 2) {
                submitting.setValue(false);
                errorMessage.setValue("Both front and back ID images are required.");
                return;
            }

            UserRepository.ResultCallback<LandlordUpgradeRequestDto> onSubmitted = submitResult -> {
                submitting.setValue(false);
                if (submitResult.isSuccess() && submitResult.getData() != null) {
                    latestRequest.setValue(submitResult.getData());
                    submittedSuccess.setValue(new Event<>(submitResult.getData()));
                } else if (!submitResult.getMessage().isEmpty()) {
                    errorMessage.setValue(submitResult.getMessage());
                }
            };
            if (tenantMode) {
                userRepository.createTenantVerification(keys, onSubmitted);
            } else {
                userRepository.createLandlordUpgradeRequest(keys, reason, onSubmitted);
            }
        });
    }
}
