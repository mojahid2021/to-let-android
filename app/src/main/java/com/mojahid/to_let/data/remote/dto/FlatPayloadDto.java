package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class FlatPayloadDto implements Serializable {
    @SerializedName("flatNumber")
    private String flatNumber;

    @SerializedName("floorNumber")
    private Integer floorNumber;

    @SerializedName("bedrooms")
    private Integer bedrooms;

    @SerializedName("bathrooms")
    private Integer bathrooms;

    @SerializedName("rentAmount")
    private Double rentAmount;

    @Nullable
    @SerializedName("sizeSqFt")
    private Integer sizeSqFt;

    @SerializedName("images")
    private List<String> images;

    @Nullable
    @SerializedName("status")
    private String status;

    @Nullable
    @SerializedName("seats")
    private Integer seats;

    public FlatPayloadDto() {
    }

    public FlatPayloadDto(
            String flatNumber,
            Integer floorNumber,
            Integer bedrooms,
            Integer bathrooms,
            Double rentAmount,
            @Nullable Integer sizeSqFt,
            List<String> images,
            @Nullable String status
    ) {
        this.flatNumber = flatNumber;
        this.floorNumber = floorNumber;
        this.bedrooms = bedrooms;
        this.bathrooms = bathrooms;
        this.rentAmount = rentAmount;
        this.sizeSqFt = sizeSqFt;
        this.images = images != null ? new ArrayList<>(images) : new ArrayList<>();
        this.status = status;
    }

    public FlatPayloadDto(
            String flatNumber,
            Integer floorNumber,
            Integer bedrooms,
            Integer bathrooms,
            Double rentAmount,
            @Nullable Integer sizeSqFt,
            List<String> images,
            @Nullable String status,
            @Nullable Integer seats
    ) {
        this(flatNumber, floorNumber, bedrooms, bathrooms, rentAmount, sizeSqFt, images, status);
        this.seats = seats;
    }

    @Nullable
    public Integer getSeats() {
        return seats;
    }

    public String getFlatNumber() {
        return flatNumber;
    }

    public Integer getFloorNumber() {
        return floorNumber;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public Integer getBathrooms() {
        return bathrooms;
    }

    public Double getRentAmount() {
        return rentAmount;
    }

    @Nullable
    public Integer getSizeSqFt() {
        return sizeSqFt;
    }

    public List<String> getImages() {
        return images;
    }

    @Nullable
    public String getStatus() {
        return status;
    }
}
