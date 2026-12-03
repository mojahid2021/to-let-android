package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class LandlordUpgradeRequestDto {
    @SerializedName("id")
    private String id;

    @SerializedName("status")
    private String status;

    @SerializedName("reason")
    private String reason;

    @SerializedName("images")
    private List<String> images;

    @SerializedName("reviewNote")
    private String reviewNote;

    @SerializedName("reviewedAt")
    private String reviewedAt;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    public String getId() {
        return id;
    }

    public String getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public List<String> getImages() {
        return images != null ? images : Collections.emptyList();
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
