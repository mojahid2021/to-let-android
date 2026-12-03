package com.mojahid.to_let.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface AuthNavigator {
    void navigateToWelcome();
    void navigateToLogin(@Nullable String infoMessage);
    void navigateToRegister();
    void navigateToVerifyOtp(@NonNull String phone, @Nullable String infoMessage, boolean startCooldown);
    void navigateToForgotPassword();
    void navigateToProfile();
    void navigateBack();
}
