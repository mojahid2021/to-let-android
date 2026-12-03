package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class InquiryMessageDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("senderId")
    private String senderId;

    @SerializedName("senderName")
    private String senderName;

    @SerializedName("senderSide")
    private String senderSide;

    @SerializedName("message")
    private String message;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getSenderSide() {
        return senderSide;
    }

    public String getMessage() {
        return message;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
