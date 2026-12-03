package com.mojahid.to_let.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

public class ChangePasswordViewModel extends AndroidViewModel {

    private final AuthRepository authRepository;
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> passwordChanged = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> sessionExpired = new MutableLiveData<>();

    public ChangePasswordViewModel(@NonNull Application application) {
        super(application);
        this.authRepository = ((ToLetApplication) application).getAuthRepository();
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getPasswordChanged() {
        return passwordChanged;
    }

    public LiveData<Event<String>> getSessionExpired() {
        return sessionExpired;
    }

    public void changePassword(@NonNull String currentPassword, @NonNull String newPassword) {
        errorMessage.setValue(null);
        saving.setValue(true);

        authRepository.changePassword(currentPassword, newPassword, result -> {
            saving.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                String msg = result.getData().getMessage();
                passwordChanged.setValue(new Event<>(
                        msg != null ? msg : "Password changed. Please sign in again."
                ));
            } else if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                sessionExpired.setValue(new Event<>("Your session has expired. Please sign in again."));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
