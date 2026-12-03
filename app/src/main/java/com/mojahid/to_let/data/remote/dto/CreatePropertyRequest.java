package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class CreatePropertyRequest {
    @SerializedName("title")
    private final String title;

    @SerializedName("description")
    private final String description;

    @SerializedName("propertyType")
    private final String propertyType;

    @SerializedName("address")
    private final String address;

    @SerializedName("city")
    private final String city;

    @SerializedName("latitude")
    private final double latitude;

    @SerializedName("longitude")
    private final double longitude;

    @SerializedName("totalFloors")
    private final int totalFloors;

    @SerializedName("images")
    private final List<String> images;

    @SerializedName("flats")
    private final List<FlatPayloadDto> flats;

    public CreatePropertyRequest(
            String title,
            String description,
            String propertyType,
            String address,
            String city,
            double latitude,
            double longitude,
            int totalFloors,
            List<String> images,
            List<FlatPayloadDto> flats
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
        this.flats = flats;
    }
}
