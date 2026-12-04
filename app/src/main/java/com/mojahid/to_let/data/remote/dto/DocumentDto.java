package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class DocumentDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("bookingId")
    private String bookingId;

    @SerializedName("kind")
    private String kind;

    @SerializedName("title")
    private String title;

    @SerializedName("uploadedById")
    private String uploadedById;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getKind() {
        return kind;
    }

    public String getTitle() {
        return title;
    }

    public String getUploadedById() {
        return uploadedById;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
