package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class ReviewDto {
    @SerializedName("id")
    private String id;

    @SerializedName("bookingId")
    private String bookingId;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("targetRole")
    private String targetRole;

    @SerializedName("rating")
    private int rating;

    @SerializedName("comment")
    private String comment;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    /** POST body. */
    public static class CreateRequest {
        private final String bookingId;
        private final int rating;
        private final String comment;

        public CreateRequest(String bookingId, int rating, String comment) {
            this.bookingId = bookingId;
            this.rating = rating;
            this.comment = comment;
        }
    }
}
