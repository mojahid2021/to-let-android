package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.MaintenanceApiService;
import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.data.remote.dto.MaintenanceRequests;

import java.util.List;

public class MaintenanceRepository extends BaseRepository {

    private static final int PAGE_LIMIT = 50;

    private final MaintenanceApiService api;

    public MaintenanceRepository(
            @NonNull MaintenanceApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void createRequest(
            @NonNull String bookingId,
            @NonNull String title,
            @NonNull String description,
            @NonNull String priority,
            @Nullable List<String> images,
            @NonNull ResultCallback<MaintenanceDto> callback
    ) {
        enqueue(api.createRequest(new MaintenanceRequests.Create(
                bookingId, title.trim(), description.trim(), priority,
                images == null || images.isEmpty() ? null : images)), true, callback);
    }

    public void getMyRequests(@NonNull ResultCallback<List<MaintenanceDto>> callback) {
        enqueue(api.getMyRequests(null, 1, PAGE_LIMIT), true, callback);
    }

    public void getPropertyRequests(@NonNull String propertyId, @NonNull ResultCallback<List<MaintenanceDto>> callback) {
        enqueue(api.getPropertyRequests(propertyId, null, 1, PAGE_LIMIT), true, callback);
    }

    public void updateStatus(
            @NonNull String id,
            @NonNull String status,
            @Nullable String assignee,
            @Nullable Double cost,
            @Nullable String resolutionNote,
            boolean chargeTenant,
            @NonNull ResultCallback<MaintenanceDto> callback
    ) {
        enqueue(api.updateStatus(id, new MaintenanceRequests.SetStatus(
                status, blankToNull(assignee), cost, blankToNull(resolutionNote), chargeTenant ? Boolean.TRUE : null)),
                true, callback);
    }

    @Nullable
    private static String blankToNull(@Nullable String text) {
        String trimmed = text != null ? text.trim() : "";
        return trimmed.isEmpty() ? null : trimmed;
    }
}
