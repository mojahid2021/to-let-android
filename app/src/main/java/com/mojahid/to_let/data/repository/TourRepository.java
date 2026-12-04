package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.TourApiService;
import com.mojahid.to_let.data.remote.dto.CreateSlotRequest;
import com.mojahid.to_let.data.remote.dto.CreateTourRequest;
import com.mojahid.to_let.data.remote.dto.RescheduleTourRequest;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;
import com.mojahid.to_let.data.remote.dto.VisitSlotDto;

import com.mojahid.to_let.data.remote.dto.ApiError;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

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

    /** Give exactly one of scheduledAtIsoUtc or slotId. */
    public void requestTour(
            @NonNull String flatId,
            @Nullable String scheduledAtIsoUtc,
            @Nullable String slotId,
            @Nullable String note,
            @NonNull ResultCallback<TourDto> callback
    ) {
        String cleanNote = (note != null && !note.trim().isEmpty()) ? note.trim() : null;
        enqueue(api.requestTour(new CreateTourRequest(flatId, scheduledAtIsoUtc, slotId, cleanNote)), true, callback);
    }

    public void getMyTours(int page, int limit, @NonNull ResultCallback<List<TourDto>> callback) {
        enqueue(api.getMyTours(page, limit), true, callback);
    }

    public void getLandlordInbox(
            @Nullable String status,
            int page,
            int limit,
            @NonNull ResultCallback<List<TourDto>> callback
    ) {
        enqueue(api.getLandlordInbox(status, page, limit), true, callback);
    }

    public void getFlatTours(
            @NonNull String flatId,
            int page,
            int limit,
            @NonNull ResultCallback<List<TourDto>> callback
    ) {
        enqueue(api.getFlatTours(flatId, page, limit), true, callback);
    }

    public void rescheduleTour(
            @NonNull String tourId,
            @NonNull String scheduledAtIsoUtc,
            @NonNull ResultCallback<TourDto> callback
    ) {
        enqueue(api.rescheduleTour(tourId, new RescheduleTourRequest(scheduledAtIsoUtc)), true, callback);
    }

    public void createSlot(
            @NonNull String flatId,
            @NonNull String startsAtIsoUtc,
            @NonNull String endsAtIsoUtc,
            @NonNull ResultCallback<VisitSlotDto> callback
    ) {
        enqueue(api.createSlot(new CreateSlotRequest(flatId, startsAtIsoUtc, endsAtIsoUtc)), true, callback);
    }

    public void getSlots(
            @NonNull String flatId,
            int page,
            int limit,
            @NonNull ResultCallback<List<VisitSlotDto>> callback
    ) {
        enqueue(api.getSlots(flatId, page, limit), true, callback);
    }

    /** enqueue() treats an empty 204 body as a failure, so DELETE needs its own path. */
    public void deleteSlot(@NonNull String slotId, @NonNull ResultCallback<Boolean> callback) {
        api.deleteSlot(slotId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onComplete(ApiResult.success(Boolean.TRUE));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 401) {
                    if (sessionManager.hasToken()) {
                        sessionManager.clearSession();
                        sessionEventBus.emitSessionExpired("Your session has expired. Please sign in again.");
                    }
                    callback.onComplete(ApiResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(ApiResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }

    public void updateTourStatus(
            @NonNull String tourId,
            @NonNull String status,
            @NonNull ResultCallback<TourDto> callback
    ) {
        enqueue(api.updateTourStatus(tourId, new UpdateStatusRequest(status)), true, callback);
    }
}
