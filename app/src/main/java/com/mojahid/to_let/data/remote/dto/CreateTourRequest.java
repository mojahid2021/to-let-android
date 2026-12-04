package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public class CreateTourRequest {
    @SerializedName("flatId")
    private final String flatId;

    @Nullable
    @SerializedName("scheduledAt")
    private final String scheduledAt;

    @Nullable
    @SerializedName("slotId")
    private final String slotId;

    @Nullable
    @SerializedName("note")
    private final String note;

    public CreateTourRequest(
            String flatId,
            @Nullable String scheduledAt,
            @Nullable String slotId,
            @Nullable String note
    ) {
        this.flatId = flatId;
        this.scheduledAt = scheduledAt;
        this.slotId = slotId;
        this.note = note;
    }
}
