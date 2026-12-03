package com.mojahid.to_let.ui.auth;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.AuthResponse;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

public class VerifyOtpViewModel extends AndroidViewModel {

    private static final long COOLDOWN_MS = 60_000L;

    private final AuthRepository repository;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> resending = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> successMessage = new MutableLiveData<>();
    private final MutableLiveData<Integer> cooldownSeconds = new MutableLiveData<>(0);
    private final MutableLiveData<Event<AuthResponse>> verifySuccess = new MutableLiveData<>();

    private CountDownTimer timer;

    public VerifyOtpViewModel(@NonNull Application application) {
        super(application);
        this.repository = ((ToLetApplication) application).getAuthRepository();
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Boolean> getResending() {
        return resending;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<String> getSuccessMessage() {
        return successMessage;
    }

    public LiveData<Integer> getCooldownSeconds() {
        return cooldownSeconds;
    }

    public LiveData<Event<AuthResponse>> getVerifySuccess() {
        return verifySuccess;
    }

    public void startCooldown() {
        if (timer != null) {
            timer.cancel();
        }
        timer = new CountDownTimer(COOLDOWN_MS, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                cooldownSeconds.setValue((int) Math.ceil(millisUntilFinished / 1000.0));
            }

            @Override
            public void onFinish() {
                cooldownSeconds.setValue(0);
            }
        }.start();
    }

    public void verifyOtp(@NonNull String phone, @NonNull String otp) {
        errorMessage.setValue(null);
        successMessage.setValue(null);
        loading.setValue(true);

        repository.verifyOtp(phone, otp, result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                verifySuccess.setValue(new Event<>(result.getData()));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    public void resendOtp(@NonNull String phone) {
        Integer remaining = cooldownSeconds.getValue();
        if (remaining != null && remaining > 0) return;

        errorMessage.setValue(null);
        successMessage.setValue(null);
        resending.setValue(true);

        repository.resendOtp(phone, result -> {
            resending.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                String msg = result.getData().getMessage();
                successMessage.setValue(msg != null ? msg : "A new verification code has been sent.");
                startCooldown();
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (timer != null) {
            timer.cancel();
        }
    }
}
