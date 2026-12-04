package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class RentChangeDto {
    @SerializedName("id")
    private String id;

    @SerializedName("flatId")
    private String flatId;

    @SerializedName("oldRent")
    private double oldRent;

    @SerializedName("newRent")
    private double newRent;

    @SerializedName("changedById")
    private String changedById;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("currency")
    private String currency;

    public String getId() {
        return id;
    }

    public String getFlatId() {
        return flatId;
    }

    public double getOldRent() {
        return oldRent;
    }

    public double getNewRent() {
        return newRent;
    }

    public String getChangedById() {
        return changedById;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getCurrency() {
        return currency;
    }
}
