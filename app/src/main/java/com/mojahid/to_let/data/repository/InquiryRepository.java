package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.InquiryApiService;
import com.mojahid.to_let.data.remote.dto.InquiryMessageDto;
import com.mojahid.to_let.data.remote.dto.InquiryReadDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.ReplyInquiryRequest;
import com.mojahid.to_let.data.remote.dto.StartInquiryRequest;

import java.util.List;

public class InquiryRepository extends BaseRepository {

    private final InquiryApiService api;

    public InquiryRepository(
            @NonNull InquiryApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void startOrContinueInquiry(
            @NonNull String propertyId,
            @NonNull String message,
            @NonNull ResultCallback<InquiryThreadDto> callback
    ) {
        enqueue(api.startOrContinueInquiry(new StartInquiryRequest(propertyId, message.trim())), true, callback);
    }

    public void getMyThreads(int page, int limit, @NonNull ResultCallback<List<InquiryThreadDto>> callback) {
        enqueue(api.getMyThreads(page, limit), true, callback);
    }

    public void getThreadMessages(
            @NonNull String threadId,
            int page,
            int limit,
            @NonNull ResultCallback<InquiryThreadDto> callback
    ) {
        enqueue(api.getThreadMessages(threadId, page, limit), true, callback);
    }

    public void markThreadRead(@NonNull String threadId, @NonNull ResultCallback<InquiryReadDto> callback) {
        enqueue(api.markThreadRead(threadId), true, callback);
    }

    public void replyToThread(
            @NonNull String threadId,
            @NonNull String message,
            @NonNull ResultCallback<InquiryMessageDto> callback
    ) {
        enqueue(api.replyToThread(threadId, new ReplyInquiryRequest(message.trim())), true, callback);
    }
}
