package com.mojahid.to_let.ui.auth;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

public class ForgotPasswordViewModel extends AndroidViewModel {

    private static final long COOLDOWN_MS = 60_000L;

    private final AuthRepository repository;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> codeSentStep = new MutableLiveData<>(false);
    private final MutableLiveData<String> targetPhone = new MutableLiveData<>("");
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> successMessage = new MutableLiveData<>();
    private final MutableLiveData<Integer> cooldownSeconds = new MutableLiveData<>(0);
    private final MutableLiveData<Event<String>> resetSuccess = new MutableLiveData<>();

    private CountDownTimer timer;

    public ForgotPasswordViewModel(@NonNull Application application) {
        super(application);
        this.repository = ((ToLetApplication) application).getAuthRepository();
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Boolean> getCodeSentStep() {
        return codeSentStep;
    }

    public LiveData<String> getTargetPhone() {
        return targetPhone;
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

    public LiveData<Event<String>> getResetSuccess() {
        return resetSuccess;
    }

    public void requestResetCode(@NonNull String phone) {
        errorMessage.setValue(null);
        successMessage.setValue(null);
        loading.setValue(true);

        repository.forgotPassword(phone, result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                targetPhone.setValue(phone);
                codeSentStep.setValue(true);
                String msg = result.getData().getMessage();
                successMessage.setValue(msg != null ? msg : "Password reset code sent.");
                startCooldown();
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    public void resendResetCode() {
        String phone = targetPhone.getValue();
        if (phone == null || phone.isEmpty()) return;
        Integer remaining = cooldownSeconds.getValue();
        if (remaining != null && remaining > 0) return;

        requestResetCode(phone);
    }

    public void backToPhoneStep() {
        errorMessage.setValue(null);
        successMessage.setValue(null);
        codeSentStep.setValue(false);
    }

    public void resetPassword(@NonNull String otp, @NonNull String newPassword) {
        String phone = targetPhone.getValue();
        if (phone == null || phone.isEmpty()) return;

        errorMessage.setValue(null);
        successMessage.setValue(null);
        loading.setValue(true);

        repository.resetPassword(phone, otp, newPassword, result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                String msg = result.getData().getMessage();
                resetSuccess.setValue(new Event<>(
                        msg != null ? msg : "Password has been reset successfully. Please log in."
                ));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    private void startCooldown() {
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

    @Override
    protected void onCleared() {
        super.onCleared();
        if (timer != null) {
            timer.cancel();
        }
    }
}
