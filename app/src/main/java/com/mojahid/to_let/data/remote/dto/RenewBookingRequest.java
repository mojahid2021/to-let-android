package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class RenewBookingRequest {
    @SerializedName("endDate")
    private final String endDate;

    public RenewBookingRequest(String endDate) {
        this.endDate = endDate;
    }
}
