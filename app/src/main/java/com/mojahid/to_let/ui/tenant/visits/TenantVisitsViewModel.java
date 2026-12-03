package com.mojahid.to_let.ui.tenant.visits;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TenantVisitsViewModel extends AndroidViewModel {

    public static final int TAB_UPCOMING = 0;
    public static final int TAB_PAST = 1;
    public static final int TAB_CANCELLED = 2;

    private final TourRepository tourRepository;

    private final MutableLiveData<List<TourDto>> filteredTours = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> actionSuccess = new MutableLiveData<>();

    private List<TourDto> allTours = Collections.emptyList();
    private int currentTab = TAB_UPCOMING;

    public TenantVisitsViewModel(@NonNull Application application) {
        super(application);
        tourRepository = ((ToLetApplication) application).getTourRepository();
    }

    public LiveData<List<TourDto>> getFilteredTours() {
        return filteredTours;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getActionSuccess() {
        return actionSuccess;
    }

    public int getCurrentTab() {
        return currentTab;
    }

    public void setTab(int tab) {
        currentTab = tab;
        filteredTours.setValue(filterToursByTab(allTours, currentTab));
    }

    public void loadMyTours() {
        loading.setValue(true);
        errorMessage.setValue(null);
        tourRepository.getMyTours(1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                allTours = result.getData();
                filteredTours.postValue(filterToursByTab(allTours, currentTab));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void cancelTour(@NonNull String tourId) {
        loading.setValue(true);
        errorMessage.setValue(null);
        tourRepository.updateTourStatus(tourId, "CANCELLED", result -> {
            loading.postValue(false);
            if (result.isSuccess()) {
                actionSuccess.postValue(new Event<>("Your visit request has been cancelled."));
                loadMyTours();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    @NonNull
    public static List<TourDto> filterToursByTab(@NonNull List<TourDto> tours, int tab) {
        List<TourDto> out = new ArrayList<>();
        for (TourDto tour : tours) {
            String status = tour.getStatus() != null ? tour.getStatus().toUpperCase() : "";
            boolean future = DateTimeUtils.isFuture(tour.getScheduledAt());

            if (tab == TAB_UPCOMING) {
                if ("PENDING".equals(status) || ("CONFIRMED".equals(status) && future)) {
                    out.add(tour);
                }
            } else if (tab == TAB_PAST) {
                if (("CONFIRMED".equals(status) && !future) || "DECLINED".equals(status)) {
                    out.add(tour);
                }
            } else if (tab == TAB_CANCELLED) {
                if ("CANCELLED".equals(status)) {
                    out.add(tour);
                }
            }
        }
        return out;
    }
}
