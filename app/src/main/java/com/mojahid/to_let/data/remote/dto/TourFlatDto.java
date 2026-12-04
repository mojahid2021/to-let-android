package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class TourFlatDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("flatNumber")
    private String flatNumber;

    @SerializedName("floorNumber")
    private int floorNumber;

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
}
