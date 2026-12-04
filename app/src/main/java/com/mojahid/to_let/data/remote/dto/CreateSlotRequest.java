package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class CreateSlotRequest {
    @SerializedName("flatId")
    private final String flatId;

    @SerializedName("startsAt")
    private final String startsAt;

    @SerializedName("endsAt")
    private final String endsAt;

    public CreateSlotRequest(String flatId, String startsAt, String endsAt) {
        this.flatId = flatId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }
}
