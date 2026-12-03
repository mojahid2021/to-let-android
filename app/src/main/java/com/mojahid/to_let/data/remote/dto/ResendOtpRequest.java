package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ResendOtpRequest {
    @SerializedName("phone")
    private final String phone;

    public ResendOtpRequest(String phone) {
        this.phone = phone;
    }

    public String getPhone() {
        return phone;
    }
}
