package com.mojahid.to_let.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.AuthResponse;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

public class LoginViewModel extends AndroidViewModel {

    public static class VerificationNavData {
        public final String phone;
        public final String message;

        public VerificationNavData(String phone, String message) {
            this.phone = phone;
            this.message = message;
        }
    }

    private final AuthRepository repository;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<AuthResponse>> loginSuccess = new MutableLiveData<>();
    private final MutableLiveData<Event<VerificationNavData>> verificationRequired = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
        this.repository = ((ToLetApplication) application).getAuthRepository();
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<AuthResponse>> getLoginSuccess() {
        return loginSuccess;
    }

    public LiveData<Event<VerificationNavData>> getVerificationRequired() {
        return verificationRequired;
    }

    public void login(@NonNull String email, @NonNull String password) {
        errorMessage.setValue(null);
        loading.setValue(true);

        repository.login(email, password, result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                loginSuccess.setValue(new Event<>(result.getData()));
            } else if (result.getStatus() == AuthResult.Status.VERIFICATION_REQUIRED
                    && result.getVerificationPhone() != null) {
                verificationRequired.setValue(new Event<>(
                        new VerificationNavData(result.getVerificationPhone(), result.getMessage())
                ));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
