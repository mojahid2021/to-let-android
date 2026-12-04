package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class PropertyReviewsDto {
    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("averageRating")
    private Double averageRating;

    @SerializedName("count")
    private int count;

    @SerializedName("reviews")
    private List<Item> reviews;

    public Double getAverageRating() {
        return averageRating;
    }

    public int getCount() {
        return count;
    }

    public List<Item> getReviews() {
        return reviews != null ? reviews : Collections.emptyList();
    }

    public static class Item {
        @SerializedName("id")
        private String id;

        @SerializedName("rating")
        private int rating;

        @SerializedName("comment")
        private String comment;

        @SerializedName("reviewerName")
        private String reviewerName;

        @SerializedName("createdAt")
        private String createdAt;

        public int getRating() {
            return rating;
        }

        public String getComment() {
            return comment;
        }

        public String getReviewerName() {
            return reviewerName;
        }

        public String getCreatedAt() {
            return createdAt;
        }
    }
}
