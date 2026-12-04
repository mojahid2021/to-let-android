package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class FavoriteDto {
    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("property")
    private PropertyDto property;

    public String getPropertyId() {
        return propertyId;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public PropertyDto getProperty() {
        return property;
    }
}
