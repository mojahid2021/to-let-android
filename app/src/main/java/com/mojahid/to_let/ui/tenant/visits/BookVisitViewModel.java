package com.mojahid.to_let.ui.tenant.visits;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.ui.tenant.building.BuildingDetailViewModel;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;
import com.mojahid.to_let.util.InputValidator;

import java.util.Date;

public class BookVisitViewModel extends AndroidViewModel {

    private final TourRepository tourRepository;

    private final MutableLiveData<TourDto> existingActiveTour = new MutableLiveData<>();
    private final MutableLiveData<Boolean> submitting = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<TourDto>> bookingSuccess = new MutableLiveData<>();

    public BookVisitViewModel(@NonNull Application application) {
        super(application);
        tourRepository = ((ToLetApplication) application).getTourRepository();
    }

    public LiveData<TourDto> getExistingActiveTour() {
        return existingActiveTour;
    }

    public LiveData<Boolean> getSubmitting() {
        return submitting;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<TourDto>> getBookingSuccess() {
        return bookingSuccess;
    }

    public void checkActiveTour(@NonNull String propertyId) {
        tourRepository.getMyTours(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                existingActiveTour.postValue(
                        BuildingDetailViewModel.findActiveTourForProperty(propertyId, result.getData())
                );
            }
        });
    }

    public void submitVisitRequest(
            @NonNull String propertyId,
            @NonNull Date scheduledDate,
            @Nullable String note
    ) {
        if (scheduledDate.getTime() <= System.currentTimeMillis() + 60_000L) {
            errorMessage.setValue("Please pick a date and time in the future.");
            return;
        }
        String noteError = InputValidator.validateNote(note);
        if (noteError != null) {
            errorMessage.setValue(noteError);
            return;
        }

        submitting.setValue(true);
        errorMessage.setValue(null);

        String isoUtc = DateTimeUtils.toIsoUtc(scheduledDate);
        tourRepository.requestTour(propertyId, isoUtc, note, result -> {
            submitting.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                bookingSuccess.postValue(new Event<>(result.getData()));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
