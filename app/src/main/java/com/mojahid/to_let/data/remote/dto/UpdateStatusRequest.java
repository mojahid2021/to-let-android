package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class UpdateStatusRequest {
    @SerializedName("status")
    private final String status;

    @SerializedName("endDate")
    private final String endDate;

    public UpdateStatusRequest(String status) {
        this(status, null);
    }

    public UpdateStatusRequest(String status, String endDate) {
        this.status = status;
        this.endDate = endDate;
    }
}
