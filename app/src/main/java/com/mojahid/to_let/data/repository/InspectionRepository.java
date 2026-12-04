package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.InspectionApiService;
import com.mojahid.to_let.data.remote.dto.CreateInspectionRequest;
import com.mojahid.to_let.data.remote.dto.InspectionDto;
import com.mojahid.to_let.data.remote.dto.InspectionItemDto;

import java.util.List;

public class InspectionRepository extends BaseRepository {

    private final InspectionApiService api;

    public InspectionRepository(
            @NonNull InspectionApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void createInspection(
            @NonNull String bookingId,
            @NonNull String type,
            @NonNull List<InspectionItemDto> items,
            @Nullable String notes,
            @NonNull ResultCallback<InspectionDto> callback
    ) {
        String cleanNotes = (notes != null && !notes.trim().isEmpty()) ? notes.trim() : null;
        enqueue(api.createInspection(new CreateInspectionRequest(bookingId, type, items, cleanNotes)), true, callback);
    }

    public void getInspections(
            @NonNull String bookingId,
            int page,
            int limit,
            @NonNull ResultCallback<List<InspectionDto>> callback
    ) {
        enqueue(api.getInspections(bookingId, page, limit), true, callback);
    }

    public void signInspection(@NonNull String inspectionId, @NonNull ResultCallback<InspectionDto> callback) {
        enqueue(api.signInspection(inspectionId), true, callback);
    }
}
