package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** A tenant's repair request. Money is BDT. */
public class MaintenanceDto {

    @SerializedName("id")
    private String id;
    @SerializedName("bookingId")
    private String bookingId;
    @SerializedName("propertyId")
    private String propertyId;
    @SerializedName("title")
    private String title;
    @SerializedName("description")
    private String description;
    @SerializedName("priority")
    private String priority;
    @SerializedName("status")
    private String status;
    @SerializedName("assignee")
    private String assignee;
    @SerializedName("images")
    private List<String> images;
    @SerializedName("cost")
    private Double cost;
    @SerializedName("resolutionNote")
    private String resolutionNote;
    @SerializedName("billId")
    private String billId;
    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public String getBookingId() { return bookingId; }
    public String getPropertyId() { return propertyId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getAssignee() { return assignee; }
    public Double getCost() { return cost; }
    public String getResolutionNote() { return resolutionNote; }
    public String getBillId() { return billId; }
    public String getCreatedAt() { return createdAt; }

    public List<String> getImages() {
        return images != null ? images : Collections.emptyList();
    }
}
