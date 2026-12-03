package com.mojahid.to_let.ui.tenant.flat;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Collections;
import java.util.List;

public class FlatDetailViewModel extends AndroidViewModel {

    public enum ActionMode {
        BOOK_VISIT,
        VIEW_VISIT,
        APPLY_NOW,
        VIEW_APPLICATION,
        FLAT_RENTED,
        OWN_BUILDING
    }

    public static class FlatStepState {
        public final ActionMode actionMode;
        public final String ctaText;
        public final boolean ctaEnabled;
        public final boolean step1Done;
        public final boolean step1Active;
        public final String step1Subtitle;
        public final boolean step2Done;
        public final boolean step2Active;
        public final String step2Subtitle;
        public final boolean step3Done;
        public final boolean step3Active;
        public final String step3Subtitle;
        @Nullable
        public final BookingDto relevantBooking;
        @Nullable
        public final TourDto relevantTour;

        public FlatStepState(
                ActionMode actionMode,
                String ctaText,
                boolean ctaEnabled,
                boolean step1Done,
                boolean step1Active,
                String step1Subtitle,
                boolean step2Done,
                boolean step2Active,
                String step2Subtitle,
                boolean step3Done,
                boolean step3Active,
                String step3Subtitle,
                @Nullable BookingDto relevantBooking,
                @Nullable TourDto relevantTour
        ) {
            this.actionMode = actionMode;
            this.ctaText = ctaText;
            this.ctaEnabled = ctaEnabled;
            this.step1Done = step1Done;
            this.step1Active = step1Active;
            this.step1Subtitle = step1Subtitle;
            this.step2Done = step2Done;
            this.step2Active = step2Active;
            this.step2Subtitle = step2Subtitle;
            this.step3Done = step3Done;
            this.step3Active = step3Active;
            this.step3Subtitle = step3Subtitle;
            this.relevantBooking = relevantBooking;
            this.relevantTour = relevantTour;
        }
    }

    private final SessionManager sessionManager;
    private final TourRepository tourRepository;
    private final BookingRepository bookingRepository;

    private final MutableLiveData<FlatStepState> stepState = new MutableLiveData<>();

    @Nullable
    private List<TourDto> cachedTours = Collections.emptyList();
    @Nullable
    private List<BookingDto> cachedBookings = Collections.emptyList();

    public FlatDetailViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        tourRepository = app.getTourRepository();
        bookingRepository = app.getBookingRepository();
    }

    public LiveData<FlatStepState> getStepState() {
        return stepState;
    }

    public void loadProgress(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        boolean isOwn = sessionManager.getCurrentUserId() != null
                && sessionManager.getCurrentUserId().equals(property.getLandlordId());
        if (isOwn) {
            stepState.setValue(computeStepState(property.getId(), flat, true, cachedTours, cachedBookings));
            return;
        }

        // Compute initial optimistic state while fetching tours & bookings
        stepState.setValue(computeStepState(property.getId(), flat, false, cachedTours, cachedBookings));

        tourRepository.getMyTours(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                cachedTours = result.getData();
                stepState.postValue(computeStepState(property.getId(), flat, false, cachedTours, cachedBookings));
            }
        });

        bookingRepository.getMyBookings(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                cachedBookings = result.getData();
                stepState.postValue(computeStepState(property.getId(), flat, false, cachedTours, cachedBookings));
            }
        });
    }

    @NonNull
    public static FlatStepState computeStepState(
            @NonNull String propertyId,
            @NonNull FlatDto flat,
            boolean isOwnBuilding,
            @Nullable List<TourDto> tours,
            @Nullable List<BookingDto> bookings
    ) {
        String flatLabel = flat.getFlatNumber() != null ? flat.getFlatNumber() : "";
        if (isOwnBuilding) {
            return new FlatStepState(
                    ActionMode.OWN_BUILDING,
                    "Managed by you",
                    false,
                    false, false, "Landlord listing",
                    false, false, "Review applications in Landlord mode",
                    false, false, "Manage occupancy in Buildings",
                    null, null
            );
        }

        BookingDto activeBooking = null;
        if (bookings != null) {
            for (BookingDto b : bookings) {
                if (!flat.getId().equals(b.getFlatId())) continue;
                String st = b.getStatus() != null ? b.getStatus().toUpperCase() : "";
                if ("APPROVED".equals(st) || "PENDING".equals(st)) {
                    activeBooking = b;
                    break;
                }
            }
        }

        if (activeBooking != null) {
            boolean approved = "APPROVED".equalsIgnoreCase(activeBooking.getStatus());
            return new FlatStepState(
                    ActionMode.VIEW_APPLICATION,
                    "View application status",
                    true,
                    true, false, "Visit completed",
                    true, false, approved ? "Application approved" : "Application under review",
                    approved, approved, approved ? "Ready to move in" : "Once the landlord approves",
                    activeBooking, null
            );
        }

        if (!flat.isAvailable()) {
            return new FlatStepState(
                    ActionMode.FLAT_RENTED,
                    "Currently rented",
                    false,
                    false, false, "This flat is already rented",
                    false, false, "Unavailable",
                    false, false, "Unavailable",
                    null, null
            );
        }

        TourDto pastConfirmedTour = null;
        TourDto activeUpcomingTour = null;
        if (tours != null) {
            for (TourDto t : tours) {
                if (!propertyId.equals(t.getPropertyId())) continue;
                String st = t.getStatus() != null ? t.getStatus().toUpperCase() : "";
                if ("CONFIRMED".equals(st) && DateTimeUtils.isPastOrNow(t.getScheduledAt())) {
                    pastConfirmedTour = t;
                    break;
                }
                if ("PENDING".equals(st) || ("CONFIRMED".equals(st) && DateTimeUtils.isFuture(t.getScheduledAt()))) {
                    activeUpcomingTour = t;
                }
            }
        }

        if (pastConfirmedTour != null) {
            return new FlatStepState(
                    ActionMode.APPLY_NOW,
                    "Apply for flat " + flatLabel,
                    true,
                    true, false, "Visit completed",
                    false, true, "You are here — ready to apply",
                    false, false, "Once the landlord approves",
                    null, pastConfirmedTour
            );
        }

        if (activeUpcomingTour != null) {
            boolean confirmed = "CONFIRMED".equalsIgnoreCase(activeUpcomingTour.getStatus());
            return new FlatStepState(
                    ActionMode.VIEW_VISIT,
                    "View visit",
                    true,
                    false, true,
                    (confirmed ? "Confirmed for " : "Requested for ")
                            + DateTimeUtils.formatDateTimeShort(activeUpcomingTour.getScheduledAt()),
                    false, false, "Opens after your visit time passes",
                    false, false, "Once the landlord approves",
                    null, activeUpcomingTour
            );
        }

        return new FlatStepState(
                ActionMode.BOOK_VISIT,
                "Book a visit to flat " + flatLabel,
                true,
                false, true, "You are here",
                false, false, "Opens after a confirmed visit",
                false, false, "Once the landlord approves",
                null, null
        );
    }
}
