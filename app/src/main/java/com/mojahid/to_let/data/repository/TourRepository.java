package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.TourApiService;
import com.mojahid.to_let.data.remote.dto.CreateTourRequest;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;

import java.util.List;

public class TourRepository extends BaseRepository {

    private final TourApiService api;

    public TourRepository(
            @NonNull TourApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void requestTour(
            @NonNull String propertyId,
            @NonNull String scheduledAtIsoUtc,
            @Nullable String note,
            @NonNull ResultCallback<TourDto> callback
    ) {
        String cleanNote = (note != null && !note.trim().isEmpty()) ? note.trim() : null;
        enqueue(api.requestTour(new CreateTourRequest(propertyId, scheduledAtIsoUtc, cleanNote)), true, callback);
    }

    public void getMyTours(int page, int limit, @NonNull ResultCallback<List<TourDto>> callback) {
        enqueue(api.getMyTours(page, limit), true, callback);
    }

    public void getPropertyTours(
            @NonNull String propertyId,
            int page,
            int limit,
            @NonNull ResultCallback<List<TourDto>> callback
    ) {
        enqueue(api.getPropertyTours(propertyId, page, limit), true, callback);
    }

    public void updateTourStatus(
            @NonNull String tourId,
            @NonNull String status,
            @NonNull ResultCallback<TourDto> callback
    ) {
        enqueue(api.updateTourStatus(tourId, new UpdateStatusRequest(status)), true, callback);
    }
}
