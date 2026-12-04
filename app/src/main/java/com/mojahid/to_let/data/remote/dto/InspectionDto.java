package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class InspectionDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("bookingId")
    private String bookingId;

    @SerializedName("createdById")
    private String createdById;

    @SerializedName("type")
    private String type;

    @SerializedName("items")
    private List<InspectionItemDto> items;

    @SerializedName("notes")
    private String notes;

    @SerializedName("tenantSignedAt")
    private String tenantSignedAt;

    @SerializedName("landlordSignedAt")
    private String landlordSignedAt;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    public String getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getCreatedById() {
        return createdById;
    }

    public String getType() {
        return type;
    }

    public List<InspectionItemDto> getItems() {
        return items != null ? items : Collections.emptyList();
    }

    public String getNotes() {
        return notes;
    }

    public String getTenantSignedAt() {
        return tenantSignedAt;
    }

    public String getLandlordSignedAt() {
        return landlordSignedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
