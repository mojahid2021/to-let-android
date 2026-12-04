package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.BillApiService;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.BillRequests;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.GenerateRentResultDto;
import com.mojahid.to_let.data.remote.dto.MeterReadingDto;
import com.mojahid.to_let.data.local.SessionEventBus;

import java.util.List;

import okhttp3.ResponseBody;

public class BillRepository extends BaseRepository {

    private static final int RENTAL_LIMIT = 100;
    private static final int BILL_PAGE_LIMIT = 50;

    private final BillApiService api;

    public BillRepository(
            @NonNull BillApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getRentals(@NonNull ResultCallback<List<BillRentalDto>> callback) {
        enqueue(api.getRentals(RENTAL_LIMIT), true, callback);
    }

    public void getBills(
            @Nullable String propertyId,
            @Nullable String billingMonth,
            @Nullable String status,
            @Nullable String kind,
            @NonNull ResultCallback<List<BillDto>> callback
    ) {
        enqueue(api.getBills(propertyId, billingMonth, status, kind, 1, BILL_PAGE_LIMIT), true, callback);
    }

    public void getSummary(
            @NonNull String billingMonth,
            @Nullable String propertyId,
            @NonNull ResultCallback<BillsSummaryDto> callback
    ) {
        enqueue(api.getSummary(billingMonth, propertyId), true, callback);
    }

    public void generateRent(
            @NonNull String billingMonth,
            @NonNull String dueDate,
            @Nullable String propertyId,
            @NonNull ResultCallback<GenerateRentResultDto> callback
    ) {
        enqueue(api.generateRent(new BillRequests.GenerateRent(billingMonth.trim(), dueDate.trim(), propertyId)),
                true, callback);
    }

    public void createBill(
            @NonNull String bookingId,
            @NonNull String kind,
            @NonNull String title,
            double amount,
            @NonNull String billingMonth,
            @NonNull String dueDate,
            @NonNull ResultCallback<BillDto> callback
    ) {
        enqueue(api.createBill(new BillRequests.CreateBill(
                bookingId, kind, title.trim(), amount, billingMonth.trim(), dueDate.trim())), true, callback);
    }

    public void updateBill(
            @NonNull String billId,
            @Nullable String title,
            @Nullable Double amount,
            @Nullable String dueDate,
            @NonNull ResultCallback<BillDto> callback
    ) {
        enqueue(api.updateBill(billId, new BillRequests.UpdateBill(
                title != null ? title.trim() : null, amount, dueDate != null ? dueDate.trim() : null)), true, callback);
    }

    public void voidBill(@NonNull String billId, @NonNull ResultCallback<BillDto> callback) {
        enqueue(api.setBillStatus(billId, new BillRequests.SetStatus("VOID")), true, callback);
    }

    public void recordPayment(
            @NonNull String billId,
            double amount,
            @NonNull String method,
            @Nullable String note,
            @NonNull ResultCallback<BillDto> callback
    ) {
        String trimmed = note != null ? note.trim() : "";
        enqueue(api.recordPayment(billId, new BillRequests.RecordPayment(
                amount, method, trimmed.isEmpty() ? null : trimmed)), true, callback);
    }

    public void getMyBills(
            @Nullable String billingMonth,
            @Nullable String status,
            @NonNull ResultCallback<List<BillDto>> callback
    ) {
        enqueue(api.getMyBills(billingMonth, status, 1, BILL_PAGE_LIMIT), true, callback);
    }

    public void reversePayment(
            @NonNull String paymentId,
            @Nullable String note,
            @NonNull ResultCallback<BillDto> callback
    ) {
        String trimmed = note != null ? note.trim() : "";
        enqueue(api.reversePayment(paymentId, new BillRequests.Reversal(trimmed.isEmpty() ? null : trimmed)),
                true, callback);
    }

    public void getInvoice(
            @NonNull String bookingId,
            @NonNull String billingMonth,
            @NonNull ResultCallback<ResponseBody> callback
    ) {
        enqueue(api.getInvoice(bookingId, billingMonth), true, callback);
    }

    public void getReceipt(@NonNull String paymentId, @NonNull ResultCallback<ResponseBody> callback) {
        enqueue(api.getReceipt(paymentId), true, callback);
    }

    public void exportBills(@NonNull String billingMonth, @NonNull ResultCallback<ResponseBody> callback) {
        enqueue(api.exportBills(billingMonth), true, callback);
    }

    public void createMeterReading(
            @NonNull String bookingId,
            @NonNull String kind,
            double reading,
            @Nullable String readingDateIso,
            @NonNull ResultCallback<MeterReadingDto> callback
    ) {
        enqueue(api.createMeterReading(new BillRequests.MeterReading(bookingId, kind, reading, readingDateIso)),
                true, callback);
    }

    public void getMeterReadings(
            @NonNull String bookingId,
            @Nullable String kind,
            @NonNull ResultCallback<List<MeterReadingDto>> callback
    ) {
        enqueue(api.getMeterReadings(bookingId, kind, 1, BILL_PAGE_LIMIT), true, callback);
    }

    public void createMeterBill(
            @NonNull String bookingId,
            @NonNull String kind,
            @NonNull String billingMonth,
            double unitRate,
            @NonNull String dueDate,
            @NonNull ResultCallback<BillDto> callback
    ) {
        enqueue(api.createMeterBill(new BillRequests.MeterBill(bookingId, kind, billingMonth, unitRate, dueDate)),
                true, callback);
    }
}
