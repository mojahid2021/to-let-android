package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class StartInquiryRequest {
    @SerializedName("propertyId")
    private final String propertyId;

    @SerializedName("message")
    private final String message;

    public StartInquiryRequest(String propertyId, String message) {
        this.propertyId = propertyId;
        this.message = message;
    }
}
