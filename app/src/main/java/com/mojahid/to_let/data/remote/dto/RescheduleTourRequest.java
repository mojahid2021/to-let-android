package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class RescheduleTourRequest {
    @SerializedName("scheduledAt")
    private final String scheduledAt;

    public RescheduleTourRequest(String scheduledAt) {
        this.scheduledAt = scheduledAt;
    }
}
