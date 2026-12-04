package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.DepositApiService;
import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.data.remote.dto.DepositRequests;

import java.util.List;

public class DepositRepository extends BaseRepository {

    private static final int PAGE_LIMIT = 50;

    private final DepositApiService api;

    public DepositRepository(
            @NonNull DepositApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void createDeposit(
            @NonNull String bookingId,
            @NonNull String kind,
            double amount,
            @Nullable String note,
            @NonNull ResultCallback<DepositDto> callback
    ) {
        enqueue(api.createDeposit(new DepositRequests.Create(bookingId, kind, amount, blankToNull(note))),
                true, callback);
    }

    public void getDeposits(@NonNull ResultCallback<List<DepositDto>> callback) {
        enqueue(api.getDeposits(null, null, 1, PAGE_LIMIT), true, callback);
    }

    public void getMyDeposits(@NonNull ResultCallback<List<DepositDto>> callback) {
        enqueue(api.getMyDeposits(1, PAGE_LIMIT), true, callback);
    }

    public void addTransaction(
            @NonNull String depositId,
            @NonNull String type,
            double amount,
            @Nullable String note,
            @NonNull ResultCallback<DepositDto> callback
    ) {
        enqueue(api.addTransaction(depositId, new DepositRequests.Transaction(type, amount, blankToNull(note))),
                true, callback);
    }

    @Nullable
    private static String blankToNull(@Nullable String text) {
        String trimmed = text != null ? text.trim() : "";
        return trimmed.isEmpty() ? null : trimmed;
    }
}
