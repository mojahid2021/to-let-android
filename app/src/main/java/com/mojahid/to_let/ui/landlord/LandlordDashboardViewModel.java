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
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class LandlordDashboardViewModel extends AndroidViewModel {

    public static class DashboardKpis {
        public final int freeFlatsCount;
        public final int visitsThisWeekCount;
        public final int needsReplyCount;

        public DashboardKpis(int freeFlatsCount, int visitsThisWeekCount, int needsReplyCount) {
            this.freeFlatsCount = freeFlatsCount;
            this.visitsThisWeekCount = visitsThisWeekCount;
            this.needsReplyCount = needsReplyCount;
        }
    }

    public interface ThreadLookupCallback {
        void onFound(@Nullable String threadId);
    }

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final TourRepository tourRepository;
    private final BookingRepository bookingRepository;
    private final InquiryRepository inquiryRepository;

    private final MutableLiveData<UserDto> user = new MutableLiveData<>();
    private final MutableLiveData<List<PropertyDto>> properties = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<TourDto>> tours = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<BookingDto>> bookings = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<DashboardKpis> kpis = new MutableLiveData<>(new DashboardKpis(0, 0, 0));
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> actionSuccess = new MutableLiveData<>();

    private final Map<String, PropertyDto> propertyById = new HashMap<>();

    public LandlordDashboardViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        tourRepository = app.getTourRepository();
        bookingRepository = app.getBookingRepository();
        inquiryRepository = app.getInquiryRepository();
        user.setValue(sessionManager.getUser());
    }

    public LiveData<UserDto> getUser() {
        return user;
    }

    public LiveData<List<PropertyDto>> getProperties() {
        return properties;
    }

    public LiveData<List<TourDto>> getTours() {
        return tours;
    }

    public LiveData<List<BookingDto>> getBookings() {
        return bookings;
    }

    public LiveData<DashboardKpis> getKpis() {
        return kpis;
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

    public void syncUser() {
        user.setValue(sessionManager.getUser());
    }

    public boolean canCreateProperty() {
        return sessionManager.hasPermission(PermissionConstants.PROPERTY_CREATE);
    }

    public boolean canUpdateTourStatus() {
        return sessionManager.hasPermission(PermissionConstants.TOUR_REQUEST_STATUS_UPDATE);
    }

    @NonNull
    public String getPropertyTitle(@Nullable String propertyId) {
        if (propertyId != null) {
            PropertyDto p = propertyById.get(propertyId);
            if (p != null && p.getTitle() != null) {
                return p.getTitle();
            }
        }
        return "Building";
    }

    public void loadDashboard() {
        if (!sessionManager.hasPermission(PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW)) {
            loading.setValue(false);
            return;
        }
        loading.setValue(true);
        errorMessage.setValue(null);

        propertyRepository.getMyProperties(1, 50, propResult -> {
            if (!propResult.isSuccess() || propResult.getData() == null) {
                loading.postValue(false);
                if (propResult.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(propResult.getMessage());
                }
                return;
            }

            List<PropertyDto> loadedProps = propResult.getData();
            synchronized (propertyById) {
                propertyById.clear();
                for (PropertyDto p : loadedProps) {
                    if (p.getId() != null) {
                        propertyById.put(p.getId(), p);
                    }
                }
            }
            properties.postValue(loadedProps);

            boolean canViewTours = sessionManager.hasPermission(PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW);
            boolean canViewBookings = sessionManager.hasPermission(PermissionConstants.BOOKING_PROPERTY_APPLICATIONS_VIEW);

            int pendingCalls = 0;
            for (PropertyDto p : loadedProps) {
                if (p.getId() == null) continue;
                if (canViewTours) pendingCalls++;
                if (canViewBookings) pendingCalls++;
            }

            if (pendingCalls == 0) {
                tours.postValue(Collections.emptyList());
                bookings.postValue(Collections.emptyList());
                kpis.postValue(computeKpis(loadedProps, Collections.emptyList(), Collections.emptyList()));
                loading.postValue(false);
                return;
            }

            final AtomicInteger remaining = new AtomicInteger(pendingCalls);
            final List<TourDto> collectedTours = Collections.synchronizedList(new ArrayList<>());
            final List<BookingDto> collectedBookings = Collections.synchronizedList(new ArrayList<>());

            for (PropertyDto p : loadedProps) {
                if (p.getId() == null) continue;
                String propId = p.getId();

                if (canViewTours) {
                    tourRepository.getPropertyTours(propId, 1, 50, res -> {
                        if (res.isSuccess() && res.getData() != null) {
                            collectedTours.addAll(res.getData());
                        } else if (res.getStatus() != ApiResult.Status.UNAUTHORIZED && res.getMessage() != null) {
                            errorMessage.postValue(res.getMessage());
                        }
                        if (remaining.decrementAndGet() == 0) {
                            finishFanOut(loadedProps, collectedTours, collectedBookings);
                        }
                    });
                }

                if (canViewBookings) {
                    bookingRepository.getPropertyBookings(propId, 1, 50, res -> {
                        if (res.isSuccess() && res.getData() != null) {
                            collectedBookings.addAll(res.getData());
                        } else if (res.getStatus() != ApiResult.Status.UNAUTHORIZED && res.getMessage() != null) {
                            errorMessage.postValue(res.getMessage());
                        }
                        if (remaining.decrementAndGet() == 0) {
                            finishFanOut(loadedProps, collectedTours, collectedBookings);
                        }
                    });
                }
            }
        });
    }

    private void finishFanOut(
            @NonNull List<PropertyDto> loadedProps,
            @NonNull List<TourDto> rawTours,
            @NonNull List<BookingDto> rawBookings
    ) {
        List<TourDto> sortedTours = new ArrayList<>(rawTours);
        Collections.sort(sortedTours, (a, b) -> {
            Date da = DateTimeUtils.parseIsoUtc(a.getScheduledAt());
            Date db = DateTimeUtils.parseIsoUtc(b.getScheduledAt());
            if (da == null && db == null) return 0;
            if (da == null) return 1;
            if (db == null) return -1;
            return da.compareTo(db);
        });

        List<BookingDto> sortedBookings = new ArrayList<>(rawBookings);
        Collections.sort(sortedBookings, (a, b) -> {
            Date da = DateTimeUtils.parseIsoUtc(a.getCreatedAt());
            Date db = DateTimeUtils.parseIsoUtc(b.getCreatedAt());
            if (da == null && db == null) return 0;
            if (da == null) return 1;
            if (db == null) return -1;
            return db.compareTo(da);
        });

        tours.postValue(sortedTours);
        bookings.postValue(sortedBookings);
        kpis.postValue(computeKpis(loadedProps, sortedTours, sortedBookings));
        loading.postValue(false);
    }

    public void updateTourStatus(@NonNull String tourId, @NonNull String status) {
        loading.setValue(true);
        errorMessage.setValue(null);
        tourRepository.updateTourStatus(tourId, status, result -> {
            if (result.isSuccess()) {
                String label = "CONFIRMED".equalsIgnoreCase(status) ? "Visit confirmed." : "Visit declined.";
                actionSuccess.postValue(new Event<>(label));
                loadDashboard();
            } else {
                loading.postValue(false);
                if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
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

    @NonNull
    public static DashboardKpis computeKpis(
            @NonNull List<PropertyDto> properties,
            @NonNull List<TourDto> tours,
            @NonNull List<BookingDto> bookings
    ) {
        int freeFlats = 0;
        for (PropertyDto p : properties) {
            freeFlats += p.getAvailableFlatCount();
        }

        int visitsThisWeek = 0;
        int pendingTours = 0;
        for (TourDto t : tours) {
            String st = t.getStatus() != null ? t.getStatus().toUpperCase() : "";
            if ("PENDING".equals(st)) {
                pendingTours++;
            }
            if (("PENDING".equals(st) || "CONFIRMED".equals(st))
                    && DateTimeUtils.isWithinNextDays(t.getScheduledAt(), 7)) {
                visitsThisWeek++;
            }
        }

        int pendingBookings = 0;
        for (BookingDto b : bookings) {
            if ("PENDING".equalsIgnoreCase(b.getStatus())) {
                pendingBookings++;
            }
        }

        return new DashboardKpis(freeFlats, visitsThisWeek, pendingTours + pendingBookings);
    }
}
