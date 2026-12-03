package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class TourPropertySummaryDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("title")
    private String title;

    @SerializedName("address")
    private String address;

    @SerializedName("city")
    private String city;

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }
}
