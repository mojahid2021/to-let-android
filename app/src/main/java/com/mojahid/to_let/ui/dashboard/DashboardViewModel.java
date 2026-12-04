package com.mojahid.to_let.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;
import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.BillRepository;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.DashboardRepository;
import com.mojahid.to_let.data.repository.DepositRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.data.repository.MaintenanceRepository;
import com.mojahid.to_let.data.repository.NotificationRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Aggregates permission-gated API context for the Dashboard tab:
 * - Landlord analytics (/api/v1/dashboard/landlord)
 * - Monthly billing summary (/api/v1/bills/summary) or tenant bills (/api/v1/bills/my-bills)
 * - Tours & landlord tour inbox
 * - Applications / active rentals & landlord application inbox
 * - Properties & free flats
 * - Inquiry threads & unread counts
 * - Unread notifications count
 * - Deposits & open maintenance requests
 */
public class DashboardViewModel extends AndroidViewModel {

    private static final int FETCH_LIMIT = 50;

    public static final class DashboardSnapshot {
        public final boolean landlordMode;
        @Nullable
        public final LandlordDashboardDto landlordSummary;
        @Nullable
        public final BillsSummaryDto billsSummary;
        @Nullable
        public final Integer myToursCount;
        public final int upcomingToursCount;
        @Nullable
        public final TourDto nextUpcomingTour;
        @Nullable
        public final Integer landlordPendingToursCount;
        @Nullable
        public final Integer myApplicationsCount;
        public final int pendingApplicationsCount;
        public final int activeRentalsCount;
        @Nullable
        public final Integer landlordPendingAppsCount;
        @Nullable
        public final Integer myPropertiesCount;
        public final int totalFlatsCount;
        public final int freeFlatsCount;
        @Nullable
        public final Integer myBillsCount;
        public final int unpaidBillsCount;
        public final int overdueBillsCount;
        public final double myBillsBalanceDue;
        @Nullable
        public final Integer inquiryThreadsCount;
        public final int unreadInquiriesCount;
        @Nullable
        public final Integer unreadNotificationsCount;
        @Nullable
        public final Integer depositsCount;
        public final double depositBalanceTotal;
        @Nullable
        public final Integer maintenanceTotalCount;
        public final int openMaintenanceCount;

        private DashboardSnapshot(State state) {
            this.landlordMode = state.landlordMode;
            this.landlordSummary = state.landlordSummary;
            this.billsSummary = state.billsSummary;
            this.myToursCount = state.myToursCount;
            this.upcomingToursCount = state.upcomingToursCount;
            this.nextUpcomingTour = state.nextUpcomingTour;
            this.landlordPendingToursCount = state.landlordPendingToursCount;
            this.myApplicationsCount = state.myApplicationsCount;
            this.pendingApplicationsCount = state.pendingApplicationsCount;
            this.activeRentalsCount = state.activeRentalsCount;
            this.landlordPendingAppsCount = state.landlordPendingAppsCount;
            this.myPropertiesCount = state.myPropertiesCount;
            this.totalFlatsCount = state.totalFlatsCount;
            this.freeFlatsCount = state.freeFlatsCount;
            this.myBillsCount = state.myBillsCount;
            this.unpaidBillsCount = state.unpaidBillsCount;
            this.overdueBillsCount = state.overdueBillsCount;
            this.myBillsBalanceDue = state.myBillsBalanceDue;
            this.inquiryThreadsCount = state.inquiryThreadsCount;
            this.unreadInquiriesCount = state.unreadInquiriesCount;
            this.unreadNotificationsCount = state.unreadNotificationsCount;
            this.depositsCount = state.depositsCount;
            this.depositBalanceTotal = state.depositBalanceTotal;
            this.maintenanceTotalCount = state.maintenanceTotalCount;
            this.openMaintenanceCount = state.openMaintenanceCount;
        }
    }

    private static final class State {
        boolean landlordMode;
        @Nullable LandlordDashboardDto landlordSummary;
        @Nullable BillsSummaryDto billsSummary;
        @Nullable Integer myToursCount;
        int upcomingToursCount;
        @Nullable TourDto nextUpcomingTour;
        @Nullable Integer landlordPendingToursCount;
        @Nullable Integer myApplicationsCount;
        int pendingApplicationsCount;
        int activeRentalsCount;
        @Nullable Integer landlordPendingAppsCount;
        @Nullable Integer myPropertiesCount;
        int totalFlatsCount;
        int freeFlatsCount;
        @Nullable Integer myBillsCount;
        int unpaidBillsCount;
        int overdueBillsCount;
        double myBillsBalanceDue;
        @Nullable Integer inquiryThreadsCount;
        int unreadInquiriesCount;
        @Nullable Integer unreadNotificationsCount;
        @Nullable Integer depositsCount;
        double depositBalanceTotal;
        @Nullable Integer maintenanceTotalCount;
        int openMaintenanceCount;
    }

    private final SessionManager sessionManager;
    private final AuthRepository authRepository;
    private final DashboardRepository dashboardRepository;
    private final BillRepository billRepository;
    private final TourRepository tourRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final InquiryRepository inquiryRepository;
    private final NotificationRepository notificationRepository;
    private final DepositRepository depositRepository;
    private final MaintenanceRepository maintenanceRepository;

    private final State state = new State();
    private final MutableLiveData<DashboardSnapshot> snapshot = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private List<String> lastLoadedPermissions = Collections.emptyList();
    private int refreshToken = 0;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        authRepository = app.getAuthRepository();
        dashboardRepository = app.getDashboardRepository();
        billRepository = app.getBillRepository();
        tourRepository = app.getTourRepository();
        bookingRepository = app.getBookingRepository();
        propertyRepository = app.getPropertyRepository();
        inquiryRepository = app.getInquiryRepository();
        notificationRepository = app.getNotificationRepository();
        depositRepository = app.getDepositRepository();
        maintenanceRepository = app.getMaintenanceRepository();
    }

    public LiveData<DashboardSnapshot> getSnapshot() {
        return snapshot;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void refresh() {
        if (!sessionManager.hasToken()) {
            loading.setValue(false);
            errorMessage.setValue(null);
            return;
        }

        final int token = ++refreshToken;
        if (sessionManager.getPermissions().isEmpty()) {
            loading.setValue(true);
            errorMessage.setValue(null);
            authRepository.fetchMe(result -> {
                if (token != refreshToken) return;
                reloadPermissionGatedData(token);
            });
            return;
        }

        reloadPermissionGatedData(token);
        authRepository.fetchMe(result -> {
            // SessionEventBus notifies observers if effective permissions changed.
        });
    }

    public void reloadPermissionGatedData() {
        if (!sessionManager.hasToken()) {
            loading.setValue(false);
            errorMessage.setValue(null);
            return;
        }
        List<String> current = new ArrayList<>(sessionManager.getPermissions());
        if (current.equals(lastLoadedPermissions) && snapshot.getValue() != null) {
            return;
        }
        reloadPermissionGatedData(++refreshToken);
    }

    private void reloadPermissionGatedData(int token) {
        lastLoadedPermissions = new ArrayList<>(sessionManager.getPermissions());
        synchronized (state) {
            state.landlordMode = sessionManager.hasAnyPermission(
                    PermissionConstants.DASHBOARD_LANDLORD_VIEW,
                    PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                    PermissionConstants.TOUR_LANDLORD_INBOX_VIEW,
                    PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW);
        }
        emitSnapshot();

        final AtomicInteger pendingCalls = new AtomicInteger(0);
        errorMessage.setValue(null);

        boolean fetchLandlordSummary = sessionManager.hasPermission(PermissionConstants.DASHBOARD_LANDLORD_VIEW);
        boolean fetchBillsSummary = sessionManager.hasPermission(PermissionConstants.BILL_SUMMARY_VIEW);
        boolean fetchMyBills = sessionManager.hasPermission(PermissionConstants.BILL_MY_BILLS_VIEW);
        boolean fetchMyTours = sessionManager.hasPermission(PermissionConstants.TOUR_MY_REQUESTS_VIEW);
        boolean fetchLandlordTours = sessionManager.hasPermission(PermissionConstants.TOUR_LANDLORD_INBOX_VIEW);
        boolean fetchMyBookings = sessionManager.hasPermission(PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW);
        boolean fetchLandlordBookings = sessionManager.hasPermission(PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW);
        boolean fetchMyProperties = sessionManager.hasPermission(PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW);
        boolean fetchInquiries = sessionManager.hasPermission(PermissionConstants.INQUIRY_MY_THREADS_VIEW);
        boolean fetchUnreadNotifications = sessionManager.hasPermission(PermissionConstants.NOTIFICATION_UNREAD_COUNT_VIEW);
        boolean fetchMyDeposits = sessionManager.hasPermission(PermissionConstants.DEPOSIT_MY_VIEW);
        boolean fetchLandlordDeposits = !fetchMyDeposits && sessionManager.hasPermission(PermissionConstants.DEPOSIT_VIEW);
        boolean fetchMaintenance = sessionManager.hasPermission(PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW);

        int count = 0;
        if (fetchLandlordSummary) count++;
        if (fetchBillsSummary) count++;
        if (fetchMyBills) count++;
        if (fetchMyTours) count++;
        if (fetchLandlordTours) count++;
        if (fetchMyBookings) count++;
        if (fetchLandlordBookings) count++;
        if (fetchMyProperties) count++;
        if (fetchInquiries) count++;
        if (fetchUnreadNotifications) count++;
        if (fetchMyDeposits || fetchLandlordDeposits) count++;
        if (fetchMaintenance) count++;

        if (count == 0) {
            loading.setValue(false);
            return;
        }
        pendingCalls.set(count);
        loading.setValue(true);

        if (fetchLandlordSummary) {
            dashboardRepository.getLandlordDashboard(result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    synchronized (state) {
                        state.landlordSummary = result.getData();
                    }
                    emitSnapshot();
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchBillsSummary) {
            String month = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
            billRepository.getSummary(month, null, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    synchronized (state) {
                        state.billsSummary = result.getData();
                    }
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMyBills) {
            billRepository.getMyBills(null, null, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processMyBills(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMyTours) {
            tourRepository.getMyTours(1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processMyTours(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchLandlordTours) {
            tourRepository.getLandlordInbox("PENDING", 1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    synchronized (state) {
                        state.landlordPendingToursCount = result.getData().size();
                    }
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMyBookings) {
            bookingRepository.getMyBookings(1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processMyBookings(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchLandlordBookings) {
            bookingRepository.getLandlordInbox("PENDING", 1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    synchronized (state) {
                        state.landlordPendingAppsCount = result.getData().size();
                    }
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMyProperties) {
            propertyRepository.getMyProperties(1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processMyProperties(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchInquiries) {
            inquiryRepository.getMyThreads(1, FETCH_LIMIT, result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processInquiries(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchUnreadNotifications) {
            notificationRepository.getUnreadCount(result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    synchronized (state) {
                        state.unreadNotificationsCount = result.getData().getCount();
                    }
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMyDeposits) {
            depositRepository.getMyDeposits(result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processDeposits(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        } else if (fetchLandlordDeposits) {
            depositRepository.getDeposits(result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processDeposits(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }

        if (fetchMaintenance) {
            maintenanceRepository.getMyRequests(result -> {
                if (token != refreshToken) return;
                if (result.isSuccess() && result.getData() != null) {
                    processMaintenance(result.getData());
                    emitSnapshot();
                }
                finishCall(pendingCalls, token);
            });
        }
    }

    private void processMyBills(@NonNull List<BillDto> bills) {
        int unpaid = 0;
        int overdue = 0;
        double balanceDue = 0;
        SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        dateFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        String todayUtc = dateFmt.format(new Date());

        for (BillDto bill : bills) {
            String status = bill.getStatus();
            boolean isOpen = "UNPAID".equalsIgnoreCase(status) || "PARTIALLY_PAID".equalsIgnoreCase(status);
            if (isOpen) {
                unpaid++;
                balanceDue += Math.max(0, bill.getBalance());
                String due = bill.getDueDate();
                if (due != null && due.length() >= 10 && due.substring(0, 10).compareTo(todayUtc) < 0) {
                    overdue++;
                }
            }
        }
        synchronized (state) {
            state.myBillsCount = bills.size();
            state.unpaidBillsCount = unpaid;
            state.overdueBillsCount = overdue;
            state.myBillsBalanceDue = Math.round(balanceDue * 100.0) / 100.0;
        }
    }

    private void processMyTours(@NonNull List<TourDto> tours) {
        int upcoming = 0;
        TourDto earliest = null;
        Date earliestDate = null;
        for (TourDto t : tours) {
            String status = t.getStatus() != null ? t.getStatus().toUpperCase(Locale.US) : "PENDING";
            boolean activeStatus = "CONFIRMED".equals(status) || "PENDING".equals(status);
            if (activeStatus && DateTimeUtils.isFuture(t.getScheduledAt())) {
                upcoming++;
                Date dt = DateTimeUtils.parseIsoUtc(t.getScheduledAt());
                if (dt != null && (earliestDate == null || dt.before(earliestDate))) {
                    earliestDate = dt;
                    earliest = t;
                }
            }
        }
        synchronized (state) {
            state.myToursCount = tours.size();
            state.upcomingToursCount = upcoming;
            state.nextUpcomingTour = earliest;
        }
    }

    private void processMyBookings(@NonNull List<BookingDto> bookings) {
        int pending = 0;
        int active = 0;
        for (BookingDto b : bookings) {
            String status = b.getStatus() != null ? b.getStatus().toUpperCase(Locale.US) : "";
            if ("PENDING".equals(status)) {
                pending++;
            } else if ("APPROVED".equals(status) || "ACTIVE".equals(status)) {
                if (b.getEndedAt() == null) {
                    active++;
                }
            }
        }
        synchronized (state) {
            state.myApplicationsCount = bookings.size();
            state.pendingApplicationsCount = pending;
            state.activeRentalsCount = active;
        }
    }

    private void processMyProperties(@NonNull List<PropertyDto> properties) {
        int totalFlats = 0;
        int freeFlats = 0;
        for (PropertyDto p : properties) {
            List<FlatDto> flats = p.getFlats();
            totalFlats += flats.size();
            freeFlats += p.getAvailableFlatCount();
        }
        synchronized (state) {
            state.myPropertiesCount = properties.size();
            state.totalFlatsCount = totalFlats;
            state.freeFlatsCount = freeFlats;
        }
    }

    private void processInquiries(@NonNull List<InquiryThreadDto> threads) {
        int unread = 0;
        for (InquiryThreadDto t : threads) {
            unread += Math.max(0, t.getUnreadCount());
        }
        synchronized (state) {
            state.inquiryThreadsCount = threads.size();
            state.unreadInquiriesCount = unread;
        }
    }

    private void processDeposits(@NonNull List<DepositDto> deposits) {
        double balance = 0;
        for (DepositDto d : deposits) {
            balance += Math.max(0, d.getBalance());
        }
        synchronized (state) {
            state.depositsCount = deposits.size();
            state.depositBalanceTotal = balance;
        }
    }

    private void processMaintenance(@NonNull List<MaintenanceDto> requests) {
        int open = 0;
        for (MaintenanceDto m : requests) {
            String s = m.getStatus() != null ? m.getStatus().toUpperCase(Locale.US) : "OPEN";
            if ("OPEN".equals(s) || "IN_PROGRESS".equals(s)) {
                open++;
            }
        }
        synchronized (state) {
            state.maintenanceTotalCount = requests.size();
            state.openMaintenanceCount = open;
        }
    }

    private void emitSnapshot() {
        DashboardSnapshot snap;
        synchronized (state) {
            snap = new DashboardSnapshot(state);
        }
        snapshot.postValue(snap);
    }

    private void finishCall(@NonNull AtomicInteger pendingCalls, int token) {
        if (pendingCalls.decrementAndGet() <= 0 && token == refreshToken) {
            loading.postValue(false);
        }
    }
}
