package com.mojahid.to_let.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

import java.util.List;

public class ProfileViewModel extends AndroidViewModel {

    public enum LoginNavReason {
        LOGOUT,
        PASSWORD_CHANGED,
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

    private final AuthRepository repository;
    private final SessionManager sessionManager;

    private final MutableLiveData<UserDto> user = new MutableLiveData<>();
    private final MutableLiveData<List<String>> permissions = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> passwordUpdating = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> dialogErrorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> profileRefreshed = new MutableLiveData<>();
    private final MutableLiveData<Event<LoginNavEvent>> navigateToLogin = new MutableLiveData<>();

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        this.repository = app.getAuthRepository();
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

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Boolean> getPasswordUpdating() {
        return passwordUpdating;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<String> getDialogErrorMessage() {
        return dialogErrorMessage;
    }

    public LiveData<Event<Boolean>> getProfileRefreshed() {
        return profileRefreshed;
    }

    public LiveData<Event<LoginNavEvent>> getNavigateToLogin() {
        return navigateToLogin;
    }

    public void clearDialogError() {
        dialogErrorMessage.setValue(null);
    }

    public void refreshProfile(boolean userInitiated) {
        errorMessage.setValue(null);
        loading.setValue(true);

        repository.fetchMe(result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                user.setValue(result.getData().toUserDto());
                permissions.setValue(result.getData().getPermissions());
                if (userInitiated) {
                    profileRefreshed.setValue(new Event<>(true));
                }
            } else if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.SESSION_EXPIRED,
                        "Your session has expired. Please log in again."
                )));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    public void changePassword(@NonNull String currentPassword, @NonNull String newPassword) {
        dialogErrorMessage.setValue(null);
        passwordUpdating.setValue(true);

        repository.changePassword(currentPassword, newPassword, result -> {
            passwordUpdating.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                String msg = result.getData().getMessage();
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.PASSWORD_CHANGED,
                        msg != null ? msg : "Password changed successfully. Please log in again."
                )));
            } else if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.SESSION_EXPIRED,
                        "Your session has expired. Please log in again."
                )));
            } else {
                dialogErrorMessage.setValue(result.getMessage());
            }
        });
    }

    public void logout() {
        errorMessage.setValue(null);
        loading.setValue(true);

        repository.logout(result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS) {
                navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                        LoginNavReason.LOGOUT,
                        "You have been logged out."
                )));
            } else {
                // Even if logout API failed due to network, inform user; if session cleared, go to login
                if (!sessionManager.hasToken()) {
                    navigateToLogin.setValue(new Event<>(new LoginNavEvent(
                            LoginNavReason.LOGOUT,
                            "You have been logged out."
                    )));
                } else {
                    errorMessage.setValue(result.getMessage());
                }
            }
        });
    }
}
