package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class CreateBookingRequest {
    @SerializedName("propertyId")
    private final String propertyId;

    @SerializedName("flatIds")
    private final List<String> flatIds;

    @SerializedName("startDate")
    private final String startDate;

    @Nullable
    @SerializedName("note")
    private final String note;

    @Nullable
    @SerializedName("occupants")
    private Integer occupants;

    @Nullable
    @SerializedName("occupation")
    private String occupation;

    @Nullable
    @SerializedName("monthlyIncome")
    private Double monthlyIncome;

    @Nullable
    @SerializedName("hasPets")
    private Boolean hasPets;

    @Nullable
    @SerializedName("stayMonths")
    private Integer stayMonths;

    @Nullable
    @SerializedName("applicantReferences")
    private String applicantReferences;

    public CreateBookingRequest(
            String propertyId,
            List<String> flatIds,
            String startDate,
            @Nullable String note
    ) {
        this.propertyId = propertyId;
        this.flatIds = flatIds;
        this.startDate = startDate;
        this.note = note;
    }

    /** Optional applicant details; null values are left out of the request. */
    public CreateBookingRequest withApplicant(
            @Nullable Integer occupants,
            @Nullable String occupation,
            @Nullable Double monthlyIncome,
            @Nullable Boolean hasPets,
            @Nullable Integer stayMonths,
            @Nullable String applicantReferences
    ) {
        this.occupants = occupants;
        this.occupation = occupation;
        this.monthlyIncome = monthlyIncome;
        this.hasPets = hasPets;
        this.stayMonths = stayMonths;
        this.applicantReferences = applicantReferences;
        return this;
    }
}
