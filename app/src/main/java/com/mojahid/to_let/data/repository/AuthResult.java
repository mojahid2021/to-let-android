package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class AuthResult<T> {

    public enum Status {
        SUCCESS,
        VERIFICATION_REQUIRED,
        UNAUTHORIZED,
        ERROR
    }

    private final Status status;
    @Nullable
    private final T data;
    private final int statusCode;
    @Nullable
    private final String message;
    @Nullable
    private final String verificationPhone;

    private AuthResult(
            @NonNull Status status,
            @Nullable T data,
            int statusCode,
            @Nullable String message,
            @Nullable String verificationPhone
    ) {
        this.status = status;
        this.data = data;
        this.statusCode = statusCode;
        this.message = message;
        this.verificationPhone = verificationPhone;
    }

    public static <T> AuthResult<T> success(@NonNull T data) {
        return new AuthResult<>(Status.SUCCESS, data, 200, null, null);
    }

    public static <T> AuthResult<T> verificationRequired(@NonNull String phone, @NonNull String message) {
        return new AuthResult<>(Status.VERIFICATION_REQUIRED, null, 403, message, phone);
    }

    public static <T> AuthResult<T> unauthorized(@NonNull String message) {
        return new AuthResult<>(Status.UNAUTHORIZED, null, 401, message, null);
    }

    public static <T> AuthResult<T> error(int statusCode, @NonNull String message) {
        return new AuthResult<>(Status.ERROR, null, statusCode, message, null);
    }

    @NonNull
    public Status getStatus() {
        return status;
    }

    @Nullable
    public T getData() {
        return data;
    }

    public int getStatusCode() {
        return statusCode;
    }

    @NonNull
    public String getMessage() {
        return message != null ? message : "";
    }

    @Nullable
    public String getVerificationPhone() {
        return verificationPhone;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }
}
