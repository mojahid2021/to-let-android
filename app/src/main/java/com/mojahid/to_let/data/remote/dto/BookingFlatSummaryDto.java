package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class BookingFlatSummaryDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("flatNumber")
    private String flatNumber;

    @SerializedName("floorNumber")
    private int floorNumber;

    @SerializedName("rentAmount")
    private double rentAmount;

    public String getId() {
        return id;
    }

    public String getFlatNumber() {
        return flatNumber;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public double getRentAmount() {
        return rentAmount;
    }
}
