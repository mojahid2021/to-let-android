package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.DocumentApiService;
import com.mojahid.to_let.data.remote.dto.CreateDocumentRequest;
import com.mojahid.to_let.data.remote.dto.DocumentDto;

import java.util.List;

import okhttp3.ResponseBody;

public class DocumentRepository extends BaseRepository {

    private final DocumentApiService api;

    public DocumentRepository(
            @NonNull DocumentApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    /** Give exactly one of propertyId or bookingId. storageKey comes from POST media/uploads?purpose=document. */
    public void createDocument(
            @Nullable String propertyId,
            @Nullable String bookingId,
            @NonNull String kind,
            @NonNull String title,
            @NonNull String storageKey,
            @NonNull ResultCallback<DocumentDto> callback
    ) {
        enqueue(api.createDocument(new CreateDocumentRequest(propertyId, bookingId, kind, title.trim(), storageKey)),
                true, callback);
    }

    public void getDocuments(
            @Nullable String propertyId,
            @Nullable String bookingId,
            int page,
            int limit,
            @NonNull ResultCallback<List<DocumentDto>> callback
    ) {
        enqueue(api.getDocuments(propertyId, bookingId, page, limit), true, callback);
    }

    /** Streamed body: the caller must read and close it off the main thread. */
    public void downloadFile(@NonNull String documentId, @NonNull ResultCallback<ResponseBody> callback) {
        enqueue(api.downloadFile(documentId), true, callback);
    }
}
