package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class TourDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("flatId")
    private String flatId;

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

    @SerializedName("flat")
    private TourFlatDto flat;

    @SerializedName("tenant")
    private ParticipantDto tenant;

    public String getId() {
        return id;
    }

    public String getFlatId() {
        return flatId;
    }

    public String getPropertyId() {
        return flat != null ? flat.getPropertyId() : null;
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

    public TourFlatDto getFlat() {
        return flat;
    }

    public ParticipantDto getTenant() {
        return tenant;
    }
}
