package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class PropertyDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("landlordId")
    private String landlordId;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("propertyType")
    private String propertyType;

    @SerializedName("address")
    private String address;

    @SerializedName("city")
    private String city;

    @SerializedName("latitude")
    private Double latitude;

    @SerializedName("longitude")
    private Double longitude;

    @SerializedName("totalFloors")
    private int totalFloors;

    @SerializedName("images")
    private List<String> images;

    @SerializedName("isAvailable")
    private boolean isAvailable;

    @SerializedName("status")
    private String status;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    @SerializedName("landlord")
    private LandlordSummaryDto landlord;

    @SerializedName("flats")
    private List<FlatDto> flats;

    @SerializedName("bookings")
    private List<PropertyBookingSummaryDto> bookings;

    public String getId() {
        return id;
    }

    public String getLandlordId() {
        return landlordId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getPropertyType() {
        return propertyType;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }

    public int getTotalFloors() {
        return totalFloors;
    }

    public List<String> getImages() {
        return images != null ? images : Collections.emptyList();
    }

    public boolean isAvailable() {
        return isAvailable;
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

    public LandlordSummaryDto getLandlord() {
        return landlord;
    }

    public List<FlatDto> getFlats() {
        return flats != null ? flats : Collections.emptyList();
    }

    public List<PropertyBookingSummaryDto> getBookings() {
        return bookings != null ? bookings : Collections.emptyList();
    }

    public int getAvailableFlatCount() {
        int count = 0;
        for (FlatDto flat : getFlats()) {
            if (flat.isAvailable()) {
                count++;
            }
        }
        return count;
    }
}
