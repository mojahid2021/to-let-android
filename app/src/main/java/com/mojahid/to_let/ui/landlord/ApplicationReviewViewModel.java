package com.mojahid.to_let.ui.landlord;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.util.Event;

public class ApplicationReviewViewModel extends AndroidViewModel {

    public interface ThreadLookupCallback {
        void onFound(@Nullable String threadId);
    }

    private final SessionManager sessionManager;
    private final BookingRepository bookingRepository;
    private final InquiryRepository inquiryRepository;

    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> decisionDone = new MutableLiveData<>();

    public ApplicationReviewViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        bookingRepository = app.getBookingRepository();
        inquiryRepository = app.getInquiryRepository();
    }

    public LiveData<Boolean> getSubmitting() {
        return submitting;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getDecisionDone() {
        return decisionDone;
    }

    public boolean canUpdateStatus() {
        return sessionManager.hasPermission(PermissionConstants.BOOKING_APPLICATION_STATUS_UPDATE);
    }

    public void decide(@NonNull String bookingId, @NonNull String targetStatus) {
        decide(bookingId, targetStatus, null);
    }

    /** endDateIsoUtc is only valid with APPROVED. */
    public void decide(@NonNull String bookingId, @NonNull String targetStatus, @Nullable String endDateIsoUtc) {
        if (Boolean.TRUE.equals(submitting.getValue())) return;
        submitting.setValue(true);
        errorMessage.setValue(null);
        bookingRepository.updateBookingStatus(bookingId, targetStatus, endDateIsoUtc, result -> {
            submitting.postValue(false);
            if (result.isSuccess()) {
                String msg = "APPROVED".equalsIgnoreCase(targetStatus)
                        ? "Application approved. The flat is now marked rented."
                        : "Application rejected.";
                decisionDone.postValue(new Event<>(msg));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void findExistingThreadId(
            @NonNull String propertyId,
            @Nullable String tenantId,
            @NonNull ThreadLookupCallback callback
    ) {
        inquiryRepository.getMyThreads(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                for (InquiryThreadDto t : result.getData()) {
                    boolean propMatches = propertyId.equals(t.getPropertyId());
                    boolean tenantMatches = tenantId == null || tenantId.equals(t.getTenantId());
                    if (propMatches && tenantMatches && t.getId() != null) {
                        callback.onFound(t.getId());
                        return;
                    }
                }
            }
            callback.onFound(null);
        });
    }
}
