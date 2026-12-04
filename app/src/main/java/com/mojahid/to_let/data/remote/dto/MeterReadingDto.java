package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** One meter reading of a rental. */
public class MeterReadingDto {

    @SerializedName("id")
    private String id;
    @SerializedName("bookingId")
    private String bookingId;
    @SerializedName("kind")
    private String kind;
    @SerializedName("reading")
    private double reading;
    @SerializedName("readingDate")
    private String readingDate;

    public String getId() { return id; }
    public String getBookingId() { return bookingId; }
    public String getKind() { return kind; }
    public double getReading() { return reading; }
    public String getReadingDate() { return readingDate; }
}
