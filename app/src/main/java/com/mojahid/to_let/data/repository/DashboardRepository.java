package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.DashboardApiService;
import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;

public class DashboardRepository extends BaseRepository {

    private final DashboardApiService api;

    public DashboardRepository(
            @NonNull DashboardApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getLandlordDashboard(@NonNull ResultCallback<LandlordDashboardDto> callback) {
        enqueue(api.getLandlordDashboard(), true, callback);
    }
}
