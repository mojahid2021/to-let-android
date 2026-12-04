package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class CreateInspectionRequest {
    @SerializedName("bookingId")
    private final String bookingId;

    @SerializedName("type")
    private final String type;

    @SerializedName("items")
    private final List<InspectionItemDto> items;

    @Nullable
    @SerializedName("notes")
    private final String notes;

    public CreateInspectionRequest(
            String bookingId,
            String type,
            List<InspectionItemDto> items,
            @Nullable String notes
    ) {
        this.bookingId = bookingId;
        this.type = type;
        this.items = items;
        this.notes = notes;
    }
}
