package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.BookingApiService;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.CreateBookingRequest;
import com.mojahid.to_let.data.remote.dto.CreateBookingResponse;
import com.mojahid.to_let.data.remote.dto.RenewBookingRequest;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;

import java.util.List;

public class BookingRepository extends BaseRepository {

    private final BookingApiService api;

    public BookingRepository(
            @NonNull BookingApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void submitApplication(
            @NonNull String propertyId,
            @NonNull List<String> flatIds,
            @NonNull String startDateIsoUtc,
            @Nullable String note,
            @NonNull ResultCallback<CreateBookingResponse> callback
    ) {
        submitApplication(propertyId, flatIds, startDateIsoUtc, note, null, null, null, null, null, null, callback);
    }

    public void submitApplication(
            @NonNull String propertyId,
            @NonNull List<String> flatIds,
            @NonNull String startDateIsoUtc,
            @Nullable String note,
            @Nullable Integer occupants,
            @Nullable String occupation,
            @Nullable Double monthlyIncome,
            @Nullable Boolean hasPets,
            @Nullable Integer stayMonths,
            @Nullable String applicantReferences,
            @NonNull ResultCallback<CreateBookingResponse> callback
    ) {
        String cleanNote = (note != null && !note.trim().isEmpty()) ? note.trim() : null;
        CreateBookingRequest request = new CreateBookingRequest(propertyId, flatIds, startDateIsoUtc, cleanNote)
                .withApplicant(occupants, occupation, monthlyIncome, hasPets, stayMonths, applicantReferences);
        enqueue(api.submitApplication(request), true, callback);
    }

    public void getMyBookings(int page, int limit, @NonNull ResultCallback<List<BookingDto>> callback) {
        enqueue(api.getMyBookings(page, limit), true, callback);
    }

    public void getLandlordInbox(
            @Nullable String status,
            int page,
            int limit,
            @NonNull ResultCallback<List<BookingDto>> callback
    ) {
        enqueue(api.getLandlordInbox(status, page, limit), true, callback);
    }

    public void getFlatBookings(
            @NonNull String flatId,
            int page,
            int limit,
            @NonNull ResultCallback<List<BookingDto>> callback
    ) {
        enqueue(api.getFlatBookings(flatId, page, limit), true, callback);
    }

    public void updateBookingStatus(
            @NonNull String bookingId,
            @NonNull String status,
            @NonNull ResultCallback<BookingDto> callback
    ) {
        updateBookingStatus(bookingId, status, null, callback);
    }

    /** endDate is only valid with APPROVED. */
    public void updateBookingStatus(
            @NonNull String bookingId,
            @NonNull String status,
            @Nullable String endDateIsoUtc,
            @NonNull ResultCallback<BookingDto> callback
    ) {
        enqueue(api.updateBookingStatus(bookingId, new UpdateStatusRequest(status, endDateIsoUtc)), true, callback);
    }

    public void renewBooking(
            @NonNull String bookingId,
            @NonNull String endDateIsoUtc,
            @NonNull ResultCallback<BookingDto> callback
    ) {
        enqueue(api.renewBooking(bookingId, new RenewBookingRequest(endDateIsoUtc)), true, callback);
    }

    public void signAgreement(@NonNull String bookingId, @NonNull ResultCallback<BookingDto> callback) {
        enqueue(api.signAgreement(bookingId), true, callback);
    }
}
