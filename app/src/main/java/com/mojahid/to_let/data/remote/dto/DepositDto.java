package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** A security deposit or advance rent held for a rental. Money is BDT. */
public class DepositDto {

    @SerializedName("id")
    private String id;
    @SerializedName("bookingId")
    private String bookingId;
    @SerializedName("kind")
    private String kind;
    @SerializedName("amount")
    private double amount;
    @SerializedName("received")
    private double received;
    @SerializedName("deducted")
    private double deducted;
    @SerializedName("refunded")
    private double refunded;
    @SerializedName("balance")
    private double balance;
    @SerializedName("note")
    private String note;
    @SerializedName("transactions")
    private List<Transaction> transactions;
    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public String getBookingId() { return bookingId; }
    public String getKind() { return kind; }
    public double getAmount() { return amount; }
    public double getReceived() { return received; }
    public double getDeducted() { return deducted; }
    public double getRefunded() { return refunded; }
    public double getBalance() { return balance; }
    public String getNote() { return note; }
    public String getCreatedAt() { return createdAt; }

    public List<Transaction> getTransactions() {
        return transactions != null ? transactions : Collections.emptyList();
    }

    public static class Transaction {
        @SerializedName("id")
        private String id;
        @SerializedName("type")
        private String type;
        @SerializedName("amount")
        private double amount;
        @SerializedName("note")
        private String note;
        @SerializedName("createdAt")
        private String createdAt;

        public String getId() { return id; }
        public String getType() { return type; }
        public double getAmount() { return amount; }
        public String getNote() { return note; }
        public String getCreatedAt() { return createdAt; }
    }
}
