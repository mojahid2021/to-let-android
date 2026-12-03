package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class RegisterResponse {
    @SerializedName("message")
    private String message;

    @SerializedName("userId")
    private String userId;

    @SerializedName("phone")
    private String phone;

    @SerializedName("isVerified")
    private boolean isVerified;

    public String getMessage() {
        return message;
    }

    public String getUserId() {
        return userId;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isVerified() {
        return isVerified;
    }
}
