package com.mojahid.to_let.ui.tenant.visits;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.VisitSlotDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.ui.tenant.building.BuildingDetailViewModel;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;
import com.mojahid.to_let.util.InputValidator;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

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

    public void checkActiveTour(@NonNull String propertyId, @NonNull String flatId) {
        tourRepository.getMyTours(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                List<TourDto> ofFlat = new ArrayList<>();
                for (TourDto t : result.getData()) {
                    if (flatId.equals(t.getFlatId())) ofFlat.add(t);
                }
                existingActiveTour.postValue(BuildingDetailViewModel.findActiveTourForProperty(propertyId, ofFlat));
            }
        });
    }

    public void loadOpenSlots(@NonNull String flatId, @NonNull Consumer<List<VisitSlotDto>> onLoaded) {
        tourRepository.getSlots(flatId, 1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                onLoaded.accept(result.getData());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    /** A 409 means the window was taken meanwhile (SLOT_TAKEN); the next load no longer lists it. */
    public void submitSlotRequest(@NonNull String flatId, @NonNull VisitSlotDto slot, @Nullable String note) {
        String noteError = InputValidator.validateNote(note);
        if (noteError != null) {
            errorMessage.setValue(noteError);
            return;
        }
        submitting.setValue(true);
        errorMessage.setValue(null);
        tourRepository.requestTour(flatId, null, slot.getId(), note, result -> {
            submitting.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                bookingSuccess.postValue(new Event<>(result.getData()));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void submitVisitRequest(
            @NonNull String flatId,
            @NonNull Date scheduledDate,
            @Nullable String note
    ) {
        if (scheduledDate.getTime() <= System.currentTimeMillis() + 60_000L) {
            errorMessage.setValue("Please pick a future date and time.");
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
        tourRepository.requestTour(flatId, isoUtc, null, note, result -> {
            submitting.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                bookingSuccess.postValue(new Event<>(result.getData()));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
