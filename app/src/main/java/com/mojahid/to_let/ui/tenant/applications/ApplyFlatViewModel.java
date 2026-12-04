package com.mojahid.to_let.ui.tenant.applications;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.CreateBookingResponse;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;
import com.mojahid.to_let.util.InputValidator;

import java.util.Date;
import java.util.List;

public class ApplyFlatViewModel extends AndroidViewModel {

    private final BookingRepository bookingRepository;

    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<CreateBookingResponse>> applySuccess = new MutableLiveData<>();

    public ApplyFlatViewModel(@NonNull Application application) {
        super(application);
        bookingRepository = ((ToLetApplication) application).getBookingRepository();
    }

    public LiveData<Boolean> getSubmitting() {
        return submitting;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<CreateBookingResponse>> getApplySuccess() {
        return applySuccess;
    }

    public void submitApplication(
            @NonNull String propertyId,
            @NonNull List<String> flatIds,
            @NonNull Date startDate,
            @Nullable String note,
            @Nullable Integer occupants,
            @Nullable String occupation,
            @Nullable Double monthlyIncome,
            @Nullable Boolean hasPets,
            @Nullable Integer stayMonths,
            @Nullable String applicantReferences
    ) {
        if (flatIds.isEmpty()) {
            errorMessage.setValue("Select at least one available flat.");
            return;
        }
        if (flatIds.size() > 10) {
            errorMessage.setValue("You can apply for up to 10 flats at once.");
            return;
        }
        String noteError = InputValidator.validateNote(note);
        if (noteError != null) {
            errorMessage.setValue(noteError);
            return;
        }

        submitting.setValue(true);
        errorMessage.setValue(null);

        String startIso = DateTimeUtils.toIsoUtc(startDate);
        bookingRepository.submitApplication(propertyId, flatIds, startIso, note, occupants, occupation,
                monthlyIncome, hasPets, stayMonths, applicantReferences, result -> {
            submitting.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                applySuccess.postValue(new Event<>(result.getData()));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
