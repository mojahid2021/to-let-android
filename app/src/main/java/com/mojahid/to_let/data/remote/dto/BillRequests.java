package com.mojahid.to_let.data.remote.dto;

/** Request bodies for the bills API. Gson omits null fields, so optional values stay null. */
public final class BillRequests {

    private BillRequests() {
    }

    public static class GenerateRent {
        final String billingMonth;
        final String dueDate;
        final String propertyId;

        public GenerateRent(String billingMonth, String dueDate, String propertyId) {
            this.billingMonth = billingMonth;
            this.dueDate = dueDate;
            this.propertyId = propertyId;
        }
    }

    public static class CreateBill {
        final String bookingId;
        final String kind;
        final String title;
        final double amount;
        final String billingMonth;
        final String dueDate;

        public CreateBill(String bookingId, String kind, String title, double amount,
                          String billingMonth, String dueDate) {
            this.bookingId = bookingId;
            this.kind = kind;
            this.title = title;
            this.amount = amount;
            this.billingMonth = billingMonth;
            this.dueDate = dueDate;
        }
    }

    public static class UpdateBill {
        final String title;
        final Double amount;
        final String dueDate;

        public UpdateBill(String title, Double amount, String dueDate) {
            this.title = title;
            this.amount = amount;
            this.dueDate = dueDate;
        }
    }

    public static class SetStatus {
        final String status;

        public SetStatus(String status) {
            this.status = status;
        }
    }

    public static class RecordPayment {
        final double amount;
        final String method;
        final String note;

        public RecordPayment(double amount, String method, String note) {
            this.amount = amount;
            this.method = method;
            this.note = note;
        }
    }

    public static class Reversal {
        final String note;

        public Reversal(String note) {
            this.note = note;
        }
    }

    public static class MeterReading {
        final String bookingId;
        final String kind;
        final double reading;
        final String readingDate;

        public MeterReading(String bookingId, String kind, double reading, String readingDate) {
            this.bookingId = bookingId;
            this.kind = kind;
            this.reading = reading;
            this.readingDate = readingDate;
        }
    }

    public static class MeterBill {
        final String bookingId;
        final String kind;
        final String billingMonth;
        final double unitRate;
        final String dueDate;

        public MeterBill(String bookingId, String kind, String billingMonth, double unitRate, String dueDate) {
            this.bookingId = bookingId;
            this.kind = kind;
            this.billingMonth = billingMonth;
            this.unitRate = unitRate;
            this.dueDate = dueDate;
        }
    }
}
