package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public class CreateTourRequest {
    @SerializedName("propertyId")
    private final String propertyId;

    @SerializedName("scheduledAt")
    private final String scheduledAt;

    @Nullable
    @SerializedName("note")
    private final String note;

    public CreateTourRequest(String propertyId, String scheduledAt, @Nullable String note) {
        this.propertyId = propertyId;
        this.scheduledAt = scheduledAt;
        this.note = note;
    }
}
