package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class PropertyBookingSummaryDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("applicationId")
    private String applicationId;

    @SerializedName("flatId")
    private String flatId;

    @SerializedName("status")
    private String status;

    @SerializedName("tenantId")
    private String tenantId;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getFlatId() {
        return flatId;
    }

    public String getStatus() {
        return status;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
