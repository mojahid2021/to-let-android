package com.mojahid.to_let.ui.maintenance;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.data.remote.dto.MediaUploadItem;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.MaintenanceRepository;
import com.mojahid.to_let.data.repository.MediaRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.util.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MaintenanceViewModel extends AndroidViewModel {

    private final MaintenanceRepository repository;
    private final MediaRepository mediaRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;

    private final MutableLiveData<List<MaintenanceDto>> requests = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<BookingDto>> rentals = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<PropertyDto>> properties = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> feedback = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> error = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> actionDone = new MutableLiveData<>();

    private boolean mine;
    private String propertyId;

    public MaintenanceViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        repository = app.getMaintenanceRepository();
        mediaRepository = app.getMediaRepository();
        bookingRepository = app.getBookingRepository();
        propertyRepository = app.getPropertyRepository();
    }

    public LiveData<List<MaintenanceDto>> getRequests() { return requests; }
    public LiveData<List<BookingDto>> getRentals() { return rentals; }
    public LiveData<List<PropertyDto>> getProperties() { return properties; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<Event<String>> getFeedback() { return feedback; }
    public LiveData<Event<String>> getError() { return error; }
    public LiveData<Event<Boolean>> getActionDone() { return actionDone; }

    public void setMine(boolean mine) { this.mine = mine; }

    /** Tenant: own requests and approved rentals. Landlord: the building list; requests load once one is picked. */
    public void loadInitial(boolean loadRentals, boolean canView) {
        if (mine) {
            if (canView) loadRequests();
            if (loadRentals) {
                bookingRepository.getMyBookings(1, 50, result -> {
                    if (!result.isSuccess() || result.getData() == null) return;
                    List<BookingDto> approved = new ArrayList<>();
                    for (BookingDto booking : result.getData()) {
                        if ("APPROVED".equals(booking.getStatus())) approved.add(booking);
                    }
                    rentals.postValue(approved);
                });
            }
        } else if (canView) {
            propertyRepository.getMyProperties(1, 50, result -> {
                if (result.isSuccess() && result.getData() != null) properties.postValue(result.getData());
                else reportError(result.getMessage());
            });
        }
    }

    public void selectProperty(@Nullable String propertyId) {
        this.propertyId = propertyId;
        loadRequests();
    }

    public void loadRequests() {
        if (!mine && propertyId == null) {
            requests.postValue(Collections.emptyList());
            return;
        }
        loading.postValue(true);
        MaintenanceRepository.ResultCallback<List<MaintenanceDto>> callback = result -> {
            if (result.isSuccess() && result.getData() != null) requests.postValue(result.getData());
            else reportError(result.getMessage());
            loading.postValue(false);
        };
        if (mine) repository.getMyRequests(callback);
        else repository.getPropertyRequests(propertyId, callback);
    }

    /** Uploads the photos first (purpose media), then sends their keys with the request. */
    public void report(
            @NonNull String bookingId,
            @NonNull String title,
            @NonNull String description,
            @NonNull String priority,
            @NonNull List<Uri> photos
    ) {
        if (photos.isEmpty()) {
            create(bookingId, title, description, priority, null);
            return;
        }
        mediaRepository.uploadImages(getApplication(), photos, MediaRepository.PURPOSE_MEDIA, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                reportError(result.getMessage());
                return;
            }
            List<String> keys = new ArrayList<>();
            for (MediaUploadItem item : result.getData()) keys.add(item.getKey());
            create(bookingId, title, description, priority, keys);
        });
    }

    private void create(String bookingId, String title, String description, String priority, List<String> keys) {
        repository.createRequest(bookingId, title, description, priority, keys, result -> {
            if (!result.isSuccess()) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.maintenance_fb_created)));
            actionDone.postValue(new Event<>(true));
            loadRequests();
        });
    }

    public void updateStatus(
            @NonNull String id,
            @NonNull String status,
            @Nullable String assignee,
            @Nullable Double cost,
            @Nullable String note,
            boolean chargeTenant
    ) {
        repository.updateStatus(id, status, assignee, cost, note, chargeTenant, result -> {
            if (!result.isSuccess()) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.maintenance_fb_updated)));
            actionDone.postValue(new Event<>(true));
            loadRequests();
        });
    }

    private void reportError(@Nullable String message) {
        error.postValue(new Event<>(message != null && !message.isEmpty()
                ? message : getApplication().getString(R.string.maintenance_err_generic)));
    }
}
