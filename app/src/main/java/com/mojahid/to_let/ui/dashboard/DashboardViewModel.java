package com.mojahid.to_let.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;

/** Counts shown on the dashboard tiles. Each count loads only when the user may see that list. */
public class DashboardViewModel extends AndroidViewModel {

    private static final int COUNT_LIMIT = 100;

    private final SessionManager sessionManager;
    private final TourRepository tourRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final InquiryRepository inquiryRepository;

    private final MutableLiveData<Integer> tourCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> applicationCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> propertyCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> inquiryCount = new MutableLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        tourRepository = app.getTourRepository();
        bookingRepository = app.getBookingRepository();
        propertyRepository = app.getPropertyRepository();
        inquiryRepository = app.getInquiryRepository();
    }

    public LiveData<Integer> getTourCount() {
        return tourCount;
    }

    public LiveData<Integer> getApplicationCount() {
        return applicationCount;
    }

    public LiveData<Integer> getPropertyCount() {
        return propertyCount;
    }

    public LiveData<Integer> getInquiryCount() {
        return inquiryCount;
    }

    public void refresh() {
        if (!sessionManager.hasToken()) return;

        if (sessionManager.hasAnyPermission(
                PermissionConstants.TOUR_MY_REQUESTS_VIEW,
                PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW)) {
            tourRepository.getMyTours(1, COUNT_LIMIT, result -> {
                if (result.isSuccess() && result.getData() != null) {
                    tourCount.postValue(result.getData().size());
                }
            });
        }
        if (sessionManager.hasAnyPermission(PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW)) {
            bookingRepository.getMyBookings(1, COUNT_LIMIT, result -> {
                if (result.isSuccess() && result.getData() != null) {
                    applicationCount.postValue(result.getData().size());
                }
            });
        }
        if (sessionManager.hasAnyPermission(PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW)) {
            propertyRepository.getMyProperties(1, COUNT_LIMIT, result -> {
                if (result.isSuccess() && result.getData() != null) {
                    propertyCount.postValue(result.getData().size());
                }
            });
        }
        if (sessionManager.hasAnyPermission(PermissionConstants.INQUIRY_MY_THREADS_VIEW)) {
            inquiryRepository.getMyThreads(1, COUNT_LIMIT, result -> {
                if (result.isSuccess() && result.getData() != null) {
                    inquiryCount.postValue(result.getData().size());
                }
            });
        }
    }
}
