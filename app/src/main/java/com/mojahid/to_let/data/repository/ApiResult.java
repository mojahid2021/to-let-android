package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class ApiResult<T> {

    public enum Status {
        SUCCESS,
        UNAUTHORIZED,
        ERROR
    }

    private final Status status;
    @Nullable
    private final T data;
    private final int statusCode;
    @NonNull
    private final String message;

    private ApiResult(
            @NonNull Status status,
            @Nullable T data,
            int statusCode,
            @Nullable String message
    ) {
        this.status = status;
        this.data = data;
        this.statusCode = statusCode;
        this.message = message != null ? message : "";
    }

    public static <T> ApiResult<T> success(@NonNull T data) {
        return new ApiResult<>(Status.SUCCESS, data, 200, null);
    }

    public static <T> ApiResult<T> unauthorized(@NonNull String message) {
        return new ApiResult<>(Status.UNAUTHORIZED, null, 401, message);
    }

    public static <T> ApiResult<T> error(int statusCode, @NonNull String message) {
        return new ApiResult<>(Status.ERROR, null, statusCode, message);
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
        return message;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }
}
