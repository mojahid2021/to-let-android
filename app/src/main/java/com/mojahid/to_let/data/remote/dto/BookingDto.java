package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class BookingDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("applicationId")
    private String applicationId;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("flatId")
    private String flatId;

    @SerializedName("tenantId")
    private String tenantId;

    @SerializedName("startDate")
    private String startDate;

    @SerializedName("endDate")
    private String endDate;

    @SerializedName("endedAt")
    private String endedAt;

    @SerializedName("agreementSignedAt")
    private String agreementSignedAt;

    @SerializedName("outstandingAmount")
    private Double outstandingAmount;

    @SerializedName("currency")
    private String currency;

    @SerializedName("note")
    private String note;

    @SerializedName("status")
    private String status;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    @SerializedName("flat")
    private BookingFlatSummaryDto flat;

    @SerializedName("property")
    private TourPropertySummaryDto property;

    @SerializedName("tenant")
    private ParticipantDto tenant;

    public String getId() {
        return id;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getFlatId() {
        return flatId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getEndedAt() {
        return endedAt;
    }

    public String getAgreementSignedAt() {
        return agreementSignedAt;
    }

    public Double getOutstandingAmount() {
        return outstandingAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getNote() {
        return note;
    }

    public String getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public BookingFlatSummaryDto getFlat() {
        return flat;
    }

    public TourPropertySummaryDto getProperty() {
        return property;
    }

    public ParticipantDto getTenant() {
        return tenant;
    }
}
