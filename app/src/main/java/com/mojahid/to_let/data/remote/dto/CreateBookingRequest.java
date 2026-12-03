package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class CreateBookingRequest {
    @SerializedName("propertyId")
    private final String propertyId;

    @SerializedName("flatIds")
    private final List<String> flatIds;

    @SerializedName("startDate")
    private final String startDate;

    @Nullable
    @SerializedName("note")
    private final String note;

    public CreateBookingRequest(
            String propertyId,
            List<String> flatIds,
            String startDate,
            @Nullable String note
    ) {
        this.propertyId = propertyId;
        this.flatIds = flatIds;
        this.startDate = startDate;
        this.note = note;
    }
}
