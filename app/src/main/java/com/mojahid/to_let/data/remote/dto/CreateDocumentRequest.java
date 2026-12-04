package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public class CreateDocumentRequest {
    @Nullable
    @SerializedName("propertyId")
    private final String propertyId;

    @Nullable
    @SerializedName("bookingId")
    private final String bookingId;

    @SerializedName("kind")
    private final String kind;

    @SerializedName("title")
    private final String title;

    @SerializedName("storageKey")
    private final String storageKey;

    public CreateDocumentRequest(
            @Nullable String propertyId,
            @Nullable String bookingId,
            String kind,
            String title,
            String storageKey
    ) {
        this.propertyId = propertyId;
        this.bookingId = bookingId;
        this.kind = kind;
        this.title = title;
        this.storageKey = storageKey;
    }
}
