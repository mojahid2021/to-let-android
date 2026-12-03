package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ForgotPasswordRequest {
    @SerializedName("phone")
    private final String phone;

    public ForgotPasswordRequest(String phone) {
        this.phone = phone;
    }

    public String getPhone() {
        return phone;
    }
}
