package com.mojahid.to_let.data.remote.dto;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

public class ApiError {
    @SerializedName("statusCode")
    private int statusCode;

    @SerializedName("error")
    private String error;

    @SerializedName("message")
    private String message;

    @SerializedName("requiresVerification")
    private boolean requiresVerification;

    @SerializedName("phone")
    private String phone;

    @SerializedName("details")
    private JsonElement details;

    public ApiError() {
    }

    public ApiError(int statusCode, String error, String message, boolean requiresVerification, String phone) {
        this.statusCode = statusCode;
        this.error = error;
        this.message = message;
        this.requiresVerification = requiresVerification;
        this.phone = phone;
    }

    public ApiError(
            int statusCode,
            String error,
            String message,
            boolean requiresVerification,
            String phone,
            JsonElement details
    ) {
        this.statusCode = statusCode;
        this.error = error;
        this.message = message;
        this.requiresVerification = requiresVerification;
        this.phone = phone;
        this.details = details;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRequiresVerification() {
        return requiresVerification;
    }

    public String getPhone() {
        return phone;
    }

    public JsonElement getDetails() {
        return details;
    }
}
