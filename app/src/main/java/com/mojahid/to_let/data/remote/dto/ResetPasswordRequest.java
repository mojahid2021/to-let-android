package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ResetPasswordRequest {
    @SerializedName("phone")
    private final String phone;

    @SerializedName("otp")
    private final String otp;

    @SerializedName("newPassword")
    private final String newPassword;

    public ResetPasswordRequest(String phone, String otp, String newPassword) {
        this.phone = phone;
        this.otp = otp;
        this.newPassword = newPassword;
    }

    public String getPhone() {
        return phone;
    }

    public String getOtp() {
        return otp;
    }

    public String getNewPassword() {
        return newPassword;
    }
}
