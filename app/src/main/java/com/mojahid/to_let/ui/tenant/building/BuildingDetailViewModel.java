package com.mojahid.to_let.ui.tenant.building;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class BuildingDetailViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final TourRepository tourRepository;

    private final MutableLiveData<PropertyDto> property = new MutableLiveData<>();
    private final MutableLiveData<List<FlatDto>> sortedFlats = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<TourDto> activeTour = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public BuildingDetailViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        tourRepository = app.getTourRepository();
    }

    public LiveData<PropertyDto> getProperty() {
        return property;
    }

    public LiveData<List<FlatDto>> getSortedFlats() {
        return sortedFlats;
    }

    public LiveData<TourDto> getActiveTour() {
        return activeTour;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public boolean isSaved(@NonNull String propertyId) {
        return sessionManager.isPropertySaved(propertyId);
    }

    public boolean toggleSaved(@NonNull String propertyId) {
        boolean saved = sessionManager.toggleSavedProperty(propertyId);
        ((ToLetApplication) getApplication()).getEngagementRepository().syncFavorite(propertyId, saved);
        return saved;
    }

    public boolean isOwnBuilding(@Nullable PropertyDto prop) {
        if (prop == null) return false;
        String myId = sessionManager.getCurrentUserId();
        return myId != null && myId.equals(prop.getLandlordId());
    }

    public void loadBuilding(@NonNull String propertyId) {
        loading.setValue(true);
        errorMessage.setValue(null);

        propertyRepository.getPropertyById(propertyId, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                PropertyDto prop = result.getData();
                property.postValue(prop);

                List<FlatDto> flats = new ArrayList<>(prop.getFlats());
                Collections.sort(flats, new Comparator<FlatDto>() {
                    @Override
                    public int compare(FlatDto a, FlatDto b) {
                        int cmp = Integer.compare(a.getFloorNumber(), b.getFloorNumber());
                        if (cmp != 0) return cmp;
                        String fa = a.getFlatNumber() != null ? a.getFlatNumber() : "";
                        String fb = b.getFlatNumber() != null ? b.getFlatNumber() : "";
                        return fa.compareToIgnoreCase(fb);
                    }
                });
                sortedFlats.postValue(flats);
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });

        tourRepository.getMyTours(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                activeTour.postValue(findActiveTourForProperty(propertyId, result.getData()));
            }
        });
    }

    @Nullable
    public static TourDto findActiveTourForProperty(
            @NonNull String propertyId,
            @NonNull List<TourDto> tours
    ) {
        for (TourDto tour : tours) {
            if (!propertyId.equals(tour.getPropertyId())) continue;
            String status = tour.getStatus() != null ? tour.getStatus().toUpperCase() : "";
            if ("PENDING".equals(status)) {
                return tour;
            }
            if ("CONFIRMED".equals(status) && DateTimeUtils.isFuture(tour.getScheduledAt())) {
                return tour;
            }
        }
        return null;
    }

    /** Website canApply: the account may send flat applications. */
    public boolean canApplyForFlats() {
        return sessionManager.hasPermission(PermissionConstants.BOOKING_APPLICATION_CREATE);
    }
}
