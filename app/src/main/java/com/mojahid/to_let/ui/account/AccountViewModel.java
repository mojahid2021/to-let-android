package com.mojahid.to_let.ui.account;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.MeResponse;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.data.repository.UserRepository;
import com.mojahid.to_let.util.Event;

public class AccountViewModel extends AndroidViewModel {

    private final AuthRepository authRepository;
    private final UserRepository userRepository;
    private final SessionManager sessionManager;

    private final MutableLiveData<UserDto> profile = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loggingOut = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> loggedOut = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> sessionExpired = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> errorMessage = new MutableLiveData<>();

    public AccountViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        this.authRepository = app.getAuthRepository();
        this.userRepository = app.getUserRepository();
        this.sessionManager = app.getSessionManager();
        this.profile.setValue(sessionManager.getUser());
    }

    public LiveData<UserDto> getProfile() {
        return profile;
    }

    public LiveData<Boolean> getLoggingOut() {
        return loggingOut;
    }

    public LiveData<Event<String>> getLoggedOut() {
        return loggedOut;
    }

    public LiveData<Event<String>> getSessionExpired() {
        return sessionExpired;
    }

    public LiveData<Event<String>> getErrorMessage() {
        return errorMessage;
    }

    public void refreshProfile() {
        if (!sessionManager.hasToken()) {
            return;
        }
        profile.setValue(sessionManager.getUser());
        authRepository.fetchMe(result -> {
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                MeResponse me = result.getData();
                profile.postValue(me.toUserDto());
            } else if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                String msg = result.getMessage().isEmpty()
                        ? getApplication().getString(R.string.session_expired_message)
                        : result.getMessage();
                sessionExpired.postValue(new Event<>(msg));
            } else {
                fetchFromUserProfile();
            }
        });
    }

    private void fetchFromUserProfile() {
        userRepository.getProfile(result -> {
            if (result.isSuccess() && result.getData() != null) {
                profile.postValue(result.getData());
            } else if (result.getStatus() == ApiResult.Status.UNAUTHORIZED) {
                String msg = result.getMessage().isEmpty()
                        ? getApplication().getString(R.string.session_expired_message)
                        : result.getMessage();
                sessionExpired.postValue(new Event<>(msg));
            }
        });
    }

    public void logout() {
        loggingOut.setValue(true);
        authRepository.logout(result -> {
            loggingOut.postValue(false);
            if (result.isSuccess()) {
                loggedOut.postValue(new Event<>(getApplication().getString(R.string.account_logged_out_toast)));
            } else {
                errorMessage.postValue(new Event<>(result.getMessage()));
            }
        });
    }
}
