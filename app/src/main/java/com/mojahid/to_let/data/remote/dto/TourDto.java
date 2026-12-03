package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class TourDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("tenantId")
    private String tenantId;

    @SerializedName("scheduledAt")
    private String scheduledAt;

    @SerializedName("note")
    private String note;

    @SerializedName("status")
    private String status;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    @SerializedName("property")
    private TourPropertySummaryDto property;

    @SerializedName("tenant")
    private ParticipantDto tenant;

    public String getId() {
        return id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getScheduledAt() {
        return scheduledAt;
    }

    public String getNote() {
        return note;
    }

    public String getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public TourPropertySummaryDto getProperty() {
        return property;
    }

    public ParticipantDto getTenant() {
        return tenant;
    }
}
