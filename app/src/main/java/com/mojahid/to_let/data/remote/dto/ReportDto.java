package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ReportDto {
    @SerializedName("id")
    private String id;

    @SerializedName("status")
    private String status;

    public String getId() {
        return id;
    }

    public String getStatus() {
        return status;
    }

    /** POST body. targetType is LISTING, USER or MESSAGE. */
    public static class CreateRequest {
        private final String targetType;
        private final String targetId;
        private final String reason;
        private final String details;

        public CreateRequest(String targetType, String targetId, String reason, String details) {
            this.targetType = targetType;
            this.targetId = targetId;
            this.reason = reason;
            this.details = details;
        }
    }
}
