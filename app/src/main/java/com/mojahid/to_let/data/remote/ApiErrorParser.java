package com.mojahid.to_let.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
        return new ApiError(code, response.message(), defaultMessageForStatus(code), false, null, null);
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
            String message = resolveMessage(error, statusCode);
            return new ApiError(
                    statusCode,
                    error.getError(),
                    message,
                    error.isRequiresVerification(),
                    error.getPhone(),
                    error.getDetails()
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    @NonNull
    private static String resolveMessage(@NonNull ApiError error, int statusCode) {
        String baseMessage = error.getMessage() != null ? error.getMessage().trim() : "";
        JsonElement details = error.getDetails();
        if ("Request validation failed".equalsIgnoreCase(baseMessage) && details != null && details.isJsonArray()) {
            JsonArray arr = details.getAsJsonArray();
            if (arr.size() > 0 && arr.get(0).isJsonObject()) {
                JsonObject first = arr.get(0).getAsJsonObject();
                String detailMsg = first.has("message") && !first.get("message").isJsonNull()
                        ? first.get("message").getAsString()
                        : "";
                String path = first.has("instancePath") && !first.get("instancePath").isJsonNull()
                        ? first.get("instancePath").getAsString()
                        : "";
                if (!detailMsg.isEmpty()) {
                    String cleanField = cleanInstancePath(path);
                    return cleanField.isEmpty() ? detailMsg : cleanField + " " + detailMsg;
                }
            }
        }
        if (!baseMessage.isEmpty()) {
            return baseMessage;
        }
        return defaultMessageForStatus(statusCode);
    }

    @NonNull
    private static String cleanInstancePath(@NonNull String path) {
        String trimmed = path.replaceFirst("^/querystring/", "").replaceFirst("^/", "");
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.replace("/", ".");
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
            case 404:
                return "Requested resource was not found.";
            case 409:
                return "This action conflicts with an existing record.";
            case 413:
                return "Selected image exceeds the 5 MB limit.";
            case 415:
                return "Unsupported media format.";
            case 429:
                return "Too many attempts. Please wait a moment and try again.";
            case 503:
                return "Service temporarily unavailable. Please try again shortly.";
            default:
                return "Server error (" + statusCode + "). Please try again.";
        }
    }
}
