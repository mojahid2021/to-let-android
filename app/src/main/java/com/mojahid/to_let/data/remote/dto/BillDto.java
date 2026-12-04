package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** A rent or utility bill from the bills API. Money is BDT. */
public class BillDto {

    @SerializedName("id")
    private String id;
    @SerializedName("bookingId")
    private String bookingId;
    @SerializedName("propertyId")
    private String propertyId;
    @SerializedName("kind")
    private String kind;
    @SerializedName("title")
    private String title;
    @SerializedName("billingMonth")
    private String billingMonth;
    @SerializedName("amount")
    private double amount;
    @SerializedName("paidAmount")
    private double paidAmount;
    @SerializedName("status")
    private String status;
    @SerializedName("dueDate")
    private String dueDate;
    @SerializedName("payments")
    private List<Payment> payments;
    @SerializedName("flat")
    private Flat flat;
    @SerializedName("tenant")
    private Tenant tenant;

    public String getId() { return id; }
    public String getBookingId() { return bookingId; }
    public String getPropertyId() { return propertyId; }
    public String getKind() { return kind; }
    public String getTitle() { return title; }
    public String getBillingMonth() { return billingMonth; }
    public double getAmount() { return amount; }
    public double getPaidAmount() { return paidAmount; }
    public String getStatus() { return status; }
    public String getDueDate() { return dueDate; }
    public Flat getFlat() { return flat; }
    public Tenant getTenant() { return tenant; }

    public List<Payment> getPayments() {
        return payments != null ? payments : Collections.emptyList();
    }

    /** Amount still owed, rounded to paisa. */
    public double getBalance() {
        return Math.round((amount - paidAmount) * 100) / 100.0;
    }

    public static class Payment {
        @SerializedName("id")
        private String id;
        @SerializedName("entryType")
        private String entryType;
        @SerializedName("reversesId")
        private String reversesId;
        @SerializedName("receiptNo")
        private String receiptNo;
        @SerializedName("amount")
        private double amount;
        @SerializedName("paidAt")
        private String paidAt;
        @SerializedName("method")
        private String method;
        @SerializedName("note")
        private String note;

        public String getId() { return id; }
        public String getEntryType() { return entryType; }
        public String getReversesId() { return reversesId; }
        public String getReceiptNo() { return receiptNo; }
        public boolean isReversal() { return "REVERSAL".equals(entryType); }
        public double getAmount() { return amount; }
        public String getPaidAt() { return paidAt; }
        public String getMethod() { return method; }
        public String getNote() { return note; }
    }

    public static class Flat {
        @SerializedName("id")
        private String id;
        @SerializedName("flatNumber")
        private String flatNumber;
        @SerializedName("floorNumber")
        private int floorNumber;

        public String getId() { return id; }
        public String getFlatNumber() { return flatNumber; }
        public int getFloorNumber() { return floorNumber; }
    }

    public static class Tenant {
        @SerializedName("id")
        private String id;
        @SerializedName("firstName")
        private String firstName;
        @SerializedName("lastName")
        private String lastName;
        @SerializedName("phone")
        private String phone;

        public String getId() { return id; }
        public String getFirstName() { return firstName; }
        public String getLastName() { return lastName; }
        public String getPhone() { return phone; }
    }
}
