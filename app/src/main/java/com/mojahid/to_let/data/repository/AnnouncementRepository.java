package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.AnnouncementApiService;
import com.mojahid.to_let.data.remote.dto.AnnouncementDto;

import java.util.List;

public class AnnouncementRepository extends BaseRepository {

    private final AnnouncementApiService api;

    public AnnouncementRepository(
            @NonNull AnnouncementApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void getAnnouncements(int page, int limit, @NonNull ResultCallback<List<AnnouncementDto>> callback) {
        enqueue(api.getAnnouncements(page, limit), false, callback);
    }
}
