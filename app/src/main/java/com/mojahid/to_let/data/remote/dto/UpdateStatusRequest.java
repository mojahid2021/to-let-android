package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class UpdateStatusRequest {
    @SerializedName("status")
    private final String status;

    public UpdateStatusRequest(String status) {
        this.status = status;
    }
}
