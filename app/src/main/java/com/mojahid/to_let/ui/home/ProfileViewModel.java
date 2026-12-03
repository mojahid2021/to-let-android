package com.mojahid.to_let.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.data.repository.UserRepository;
import com.mojahid.to_let.util.Event;

import java.util.List;

public class ProfileViewModel extends AndroidViewModel {

    public enum LoginNavReason {
        LOGOUT,
        SESSION_EXPIRED
    }

    public static class LoginNavEvent {
        public final LoginNavReason reason;
        @NonNull
        public final String message;

        public LoginNavEvent(@NonNull LoginNavReason reason, @NonNull String message) {
            this.reason = reason;
            this.message = message;
        }
    }

    private final AuthRepository authRepository;
    private final UserRepository userRepository;
    private final SessionManager sessionManager;

    private final MutableLiveData<UserDto> user = new MutableLiveData<>();
    private final MutableLiveData<List<String>> permissions = new MutableLiveData<>();
    private final MutableLiveData<LandlordUpgradeRequestDto> latestUpgradeRequest = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> profileRefreshed = new MutableLiveData<>();
    private final MutableLiveData<Event<LoginNavEvent>> navigateToLogin = new MutableLiveData<>();

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        this.authRepository = app.getAuthRepository();
        this.userRepository = app.getUserRepository();
        this.sessionManager = app.getSessionManager();

        user.setValue(sessionManager.getUser());
        permissions.setValue(sessionManager.getPermissions());
    }

    public LiveData<UserDto> getUser() {
        return user;
    }

    public LiveData<List<String>> getPermissions() {
        return permissions;
    }

    public LiveData<LandlordUpgradeRequestDto> getLatestUpgradeRequest() {
        return latestUpgradeRequest;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<Boolean>> getProfileRefreshed() {
        return profileRefreshed;
    }

    public LiveData<Event<LoginNavEvent>> getNavigateToLogin() {
        return navigateToLogin;
    }

    public boolean isLandlordCapable() {
        return sessionManager.isLandlordCapable();
    }

    public boolean isLandlordMode() {
        return sessionManager.isLandlordMode();
    }

    public boolean canViewUpgradeRequests() {
        return sessionManager.hasAnyPermission(
                PermissionConstants.USER_UPGRADE_REQUEST_CREATE,
                PermissionConstants.USER_UPGRADE_REQUEST_VIEW
        );
    }

    public void syncLocalSession() {
        user.setValue(sessionManager.getUser());
        permissions.setValue(sessionManager.getPermissions());
    }

    public void refreshProfile(boolean userInitiated) {
        errorMessage.setValue(null);
        loading.setValue(true);

        authRepository.fetchMe(result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                user.setValue(result.getData().toUserDto());
                permissions.setValue(result.getData().getPermissions());
                fetchUpgradeStatusIfPermitted();
                if (userInitiated) {
                    profileRefreshed.setValue(new Event<>(true));
                }
            } else if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.SESSION_EXPIRED,
                        "Your session has expired. Please sign in again."
                )));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    private void fetchUpgradeStatusIfPermitted() {
        if (sessionManager.isLandlordCapable()
                || !sessionManager.hasPermission(PermissionConstants.USER_UPGRADE_REQUEST_VIEW)) {
            latestUpgradeRequest.setValue(null);
            return;
        }
        userRepository.getMyUpgradeRequests(result -> {
            if (result.isSuccess() && result.getData() != null && !result.getData().isEmpty()) {
                latestUpgradeRequest.setValue(result.getData().get(0));
            } else {
                latestUpgradeRequest.setValue(null);
            }
        });
    }

    public void logout() {
        errorMessage.setValue(null);
        loading.setValue(true);

        authRepository.logout(result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS || !sessionManager.hasToken()) {
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.LOGOUT,
                        "You have been signed out."
                )));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
