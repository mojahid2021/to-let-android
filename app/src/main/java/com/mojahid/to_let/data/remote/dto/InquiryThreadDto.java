package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class InquiryThreadDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("propertyTitle")
    private String propertyTitle;

    @SerializedName("tenantId")
    private String tenantId;

    @SerializedName("landlordId")
    private String landlordId;

    @SerializedName("lastMessage")
    private String lastMessage;

    @SerializedName("unreadCount")
    private int unreadCount;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    @SerializedName("messages")
    private List<InquiryMessageDto> messages;

    public String getId() {
        return id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getPropertyTitle() {
        return propertyTitle;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getLandlordId() {
        return landlordId;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public List<InquiryMessageDto> getMessages() {
        return messages != null ? messages : Collections.emptyList();
    }
}
