package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.LegalApiService;
import com.mojahid.to_let.data.remote.dto.LegalDto;

public class LegalRepository extends BaseRepository {

    private final LegalApiService api;

    public LegalRepository(
            @NonNull LegalApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getLegal(@NonNull ResultCallback<LegalDto> callback) {
        enqueue(api.getLegal(), false, callback);
    }
}
