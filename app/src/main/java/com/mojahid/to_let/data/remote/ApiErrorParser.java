package com.mojahid.to_let.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.mojahid.to_let.data.remote.dto.ApiError;

import okhttp3.ResponseBody;
import retrofit2.Response;

public class ApiErrorParser {

    private final Gson gson;

    public ApiErrorParser(@NonNull Gson gson) {
        this.gson = gson;
    }

    @NonNull
    public ApiError parse(@NonNull Response<?> response) {
        int code = response.code();
        String rawBody = null;
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody != null) {
                rawBody = errorBody.string();
            }
        } catch (Exception ignored) {
        }

        ApiError parsed = parseJson(rawBody, code);
        if (parsed != null) {
            return parsed;
        }
        return new ApiError(code, response.message(), defaultMessageForStatus(code), false, null);
    }

    @Nullable
    public ApiError parseJson(@Nullable String rawJson, int fallbackCode) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return null;
        }
        try {
            ApiError error = gson.fromJson(rawJson, ApiError.class);
            if (error == null) {
                return null;
            }
            int statusCode = error.getStatusCode() != 0 ? error.getStatusCode() : fallbackCode;
            String message = (error.getMessage() != null && !error.getMessage().trim().isEmpty())
                    ? error.getMessage()
                    : defaultMessageForStatus(statusCode);
            return new ApiError(
                    statusCode,
                    error.getError(),
                    message,
                    error.isRequiresVerification(),
                    error.getPhone()
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    @NonNull
    public static String defaultMessageForStatus(int statusCode) {
        switch (statusCode) {
            case 400:
                return "Invalid request. Please check your details.";
            case 401:
                return "Invalid credentials or expired session.";
            case 403:
                return "You do not have permission to perform this action.";
            case 409:
                return "This account detail is already registered.";
            case 429:
                return "Too many attempts. Please wait a moment and try again.";
            case 503:
                return "Service temporarily unavailable. Please try again shortly.";
            default:
                return "Server error (" + statusCode + "). Please try again.";
        }
    }
}
