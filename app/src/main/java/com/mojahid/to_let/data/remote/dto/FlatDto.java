package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class FlatDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("flatNumber")
    private String flatNumber;

    @SerializedName("floorNumber")
    private int floorNumber;

    @SerializedName("bedrooms")
    private int bedrooms;

    @SerializedName("bathrooms")
    private int bathrooms;

    @SerializedName("rentAmount")
    private double rentAmount;

    @SerializedName("sizeSqFt")
    private Integer sizeSqFt;

    @SerializedName("seats")
    private Integer seats;

    @SerializedName("status")
    private String status;

    @SerializedName("availableFrom")
    private String availableFrom;

    @SerializedName("currency")
    private String currency;

    @SerializedName("images")
    private List<String> images;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    public String getId() {
        return id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getFlatNumber() {
        return flatNumber;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getBedrooms() {
        return bedrooms;
    }

    public int getBathrooms() {
        return bathrooms;
    }

    public double getRentAmount() {
        return rentAmount;
    }

    public Integer getSizeSqFt() {
        return sizeSqFt;
    }

    public int getSeats() {
        return seats != null ? seats : 1;
    }

    public String getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return "AVAILABLE".equalsIgnoreCase(status);
    }

    public String getAvailableFrom() {
        return availableFrom;
    }

    public String getCurrency() {
        return currency;
    }

    public List<String> getImages() {
        return images != null ? images : Collections.emptyList();
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
