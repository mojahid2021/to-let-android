package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class UpdatePropertyRequest {
    @Nullable
    @SerializedName("title")
    private final String title;

    @Nullable
    @SerializedName("description")
    private final String description;

    @Nullable
    @SerializedName("propertyType")
    private final String propertyType;

    @Nullable
    @SerializedName("address")
    private final String address;

    @Nullable
    @SerializedName("city")
    private final String city;

    @Nullable
    @SerializedName("latitude")
    private final Double latitude;

    @Nullable
    @SerializedName("longitude")
    private final Double longitude;

    @Nullable
    @SerializedName("totalFloors")
    private final Integer totalFloors;

    @Nullable
    @SerializedName("images")
    private final List<String> images;

    public UpdatePropertyRequest(
            @Nullable String title,
            @Nullable String description,
            @Nullable String propertyType,
            @Nullable String address,
            @Nullable String city,
            @Nullable Double latitude,
            @Nullable Double longitude,
            @Nullable Integer totalFloors,
            @Nullable List<String> images
    ) {
        this.title = title;
        this.description = description;
        this.propertyType = propertyType;
        this.address = address;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.totalFloors = totalFloors;
        this.images = images;
    }
}
