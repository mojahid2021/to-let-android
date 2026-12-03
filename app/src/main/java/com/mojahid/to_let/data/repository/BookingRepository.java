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
        String cleanNote = (note != null && !note.trim().isEmpty()) ? note.trim() : null;
        enqueue(
                api.submitApplication(new CreateBookingRequest(propertyId, flatIds, startDateIsoUtc, cleanNote)),
                true,
                callback
        );
    }

    public void getMyBookings(int page, int limit, @NonNull ResultCallback<List<BookingDto>> callback) {
        enqueue(api.getMyBookings(page, limit), true, callback);
    }

    public void getPropertyBookings(
            @NonNull String propertyId,
            int page,
            int limit,
            @NonNull ResultCallback<List<BookingDto>> callback
    ) {
        enqueue(api.getPropertyBookings(propertyId, page, limit), true, callback);
    }

    public void updateBookingStatus(
            @NonNull String bookingId,
            @NonNull String status,
            @NonNull ResultCallback<BookingDto> callback
    ) {
        enqueue(api.updateBookingStatus(bookingId, new UpdateStatusRequest(status)), true, callback);
    }
}
