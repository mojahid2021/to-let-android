package com.mojahid.to_let.ui.tenant.applications;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.util.Event;

import java.util.ArrayList;
import java.util.List;

public class ApplicationDetailViewModel extends AndroidViewModel {

    private final BookingRepository bookingRepository;

    private final MutableLiveData<List<BookingDto>> rows = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> cancelSuccess = new MutableLiveData<>();

    public ApplicationDetailViewModel(@NonNull Application application) {
        super(application);
        bookingRepository = ((ToLetApplication) application).getBookingRepository();
    }

    public LiveData<List<BookingDto>> getRows() {
        return rows;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getCancelSuccess() {
        return cancelSuccess;
    }

    public void setInitialRows(@NonNull List<BookingDto> initial) {
        if (rows.getValue() == null) {
            rows.setValue(new ArrayList<>(initial));
        }
    }

    /** Swaps in a row returned by an action (for example the signed lease). */
    public void replaceRow(@NonNull BookingDto updated) {
        List<BookingDto> current = rows.getValue();
        if (current == null) return;
        List<BookingDto> next = new ArrayList<>();
        for (BookingDto item : current) {
            next.add(updated.getId() != null && updated.getId().equals(item.getId()) ? updated : item);
        }
        rows.setValue(next);
    }

    public void cancelBooking(@NonNull String bookingId) {
        loading.setValue(true);
        errorMessage.setValue(null);
        bookingRepository.updateBookingStatus(bookingId, "CANCELLED", result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                BookingDto updated = result.getData();
                List<BookingDto> current = rows.getValue();
                if (current != null) {
                    List<BookingDto> next = new ArrayList<>();
                    for (BookingDto item : current) {
                        if (bookingId.equals(item.getId())) {
                            next.add(updated);
                        } else {
                            next.add(item);
                        }
                    }
                    rows.postValue(next);
                }
                cancelSuccess.postValue(new Event<>("Application cancelled."));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
