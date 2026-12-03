package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** Monthly totals across the landlord's buildings. */
public class BillsSummaryDto {

    @SerializedName("billingMonth")
    private String billingMonth;
    @SerializedName("totals")
    private Totals totals;
    @SerializedName("properties")
    private List<PropertyTotals> properties;

    public String getBillingMonth() { return billingMonth; }
    public Totals getTotals() { return totals; }

    public List<PropertyTotals> getProperties() {
        return properties != null ? properties : Collections.emptyList();
    }

    public static class Totals {
        @SerializedName("billed")
        private double billed;
        @SerializedName("collected")
        private double collected;
        @SerializedName("outstanding")
        private double outstanding;
        @SerializedName("overdueCount")
        private int overdueCount;

        public double getBilled() { return billed; }
        public double getCollected() { return collected; }
        public double getOutstanding() { return outstanding; }
        public int getOverdueCount() { return overdueCount; }
    }

    public static class PropertyTotals {
        @SerializedName("propertyId")
        private String propertyId;
        @SerializedName("title")
        private String title;
        @SerializedName("billed")
        private double billed;
        @SerializedName("collected")
        private double collected;
        @SerializedName("outstanding")
        private double outstanding;
        @SerializedName("overdueCount")
        private int overdueCount;

        public String getPropertyId() { return propertyId; }
        public String getTitle() { return title; }
        public double getBilled() { return billed; }
        public double getCollected() { return collected; }
        public double getOutstanding() { return outstanding; }
        public int getOverdueCount() { return overdueCount; }
    }
}
