package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** Result of a rent-generation run: bills created and rentals skipped because a bill already existed. */
public class GenerateRentResultDto {

    @SerializedName("billingMonth")
    private String billingMonth;
    @SerializedName("created")
    private int created;
    @SerializedName("skipped")
    private int skipped;

    public String getBillingMonth() { return billingMonth; }
    public int getCreated() { return created; }
    public int getSkipped() { return skipped; }
}
