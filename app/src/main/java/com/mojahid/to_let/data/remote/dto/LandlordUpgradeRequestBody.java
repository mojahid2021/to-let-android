package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class LandlordUpgradeRequestBody {
    @SerializedName("images")
    private final List<String> images;

    @Nullable
    @SerializedName("reason")
    private final String reason;

    public LandlordUpgradeRequestBody(List<String> images, @Nullable String reason) {
        this.images = images;
        this.reason = reason;
    }
}
