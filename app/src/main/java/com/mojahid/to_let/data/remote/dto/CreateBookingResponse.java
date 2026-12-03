package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class CreateBookingResponse {
    @SerializedName("applicationId")
    private String applicationId;

    @SerializedName("bookings")
    private List<BookingDto> bookings;

    public String getApplicationId() {
        return applicationId;
    }

    public List<BookingDto> getBookings() {
        return bookings != null ? bookings : Collections.emptyList();
    }
}
