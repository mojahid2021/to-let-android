package com.mojahid.to_let.data.remote.dto;

/** Request bodies for the deposits API. Gson omits null fields. */
public final class DepositRequests {

    private DepositRequests() {
    }

    public static class Create {
        final String bookingId;
        final String kind;
        final double amount;
        final String note;

        public Create(String bookingId, String kind, double amount, String note) {
            this.bookingId = bookingId;
            this.kind = kind;
            this.amount = amount;
            this.note = note;
        }
    }

    public static class Transaction {
        final String type;
        final double amount;
        final String note;

        public Transaction(String type, double amount, String note) {
            this.type = type;
            this.amount = amount;
            this.note = note;
        }
    }
}
