package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class VisitSlotDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("flatId")
    private String flatId;

    @SerializedName("startsAt")
    private String startsAt;

    @SerializedName("endsAt")
    private String endsAt;

    @SerializedName("tourRequestId")
    private String tourRequestId;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getFlatId() {
        return flatId;
    }

    public String getStartsAt() {
        return startsAt;
    }

    public String getEndsAt() {
        return endsAt;
    }

    public String getTourRequestId() {
        return tourRequestId;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
