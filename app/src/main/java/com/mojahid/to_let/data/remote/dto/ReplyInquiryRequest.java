package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ReplyInquiryRequest {
    @SerializedName("message")
    private final String message;

    public ReplyInquiryRequest(String message) {
        this.message = message;
    }
}
