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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TenantApplicationsViewModel extends AndroidViewModel {

    public static final int FILTER_ALL = 0;
    public static final int FILTER_OPEN = 1;
    public static final int FILTER_CLOSED = 2;

    public static class ApplicationGroup {
        @NonNull
        public final String groupId;
        @NonNull
        public final List<BookingDto> rows;

        public ApplicationGroup(@NonNull String groupId, @NonNull List<BookingDto> rows) {
            this.groupId = groupId;
            this.rows = rows;
        }

        @NonNull
        public BookingDto primary() {
            return rows.get(0);
        }

        public boolean hasCancelableRow() {
            for (BookingDto b : rows) {
                String st = b.getStatus() != null ? b.getStatus().toUpperCase() : "";
                if ("PENDING".equals(st) || "APPROVED".equals(st)) {
                    return true;
                }
            }
            return false;
        }

        @NonNull
        public String getAggregateStatus() {
            boolean hasApproved = false;
            boolean hasPending = false;
            boolean hasRejected = false;
            boolean hasEnded = false;
            for (BookingDto b : rows) {
                String st = b.getStatus() != null ? b.getStatus().toUpperCase() : "";
                if ("ENDED".equals(st)) hasEnded = true;
                else if ("APPROVED".equals(st)) hasApproved = true;
                else if ("PENDING".equals(st)) hasPending = true;
                else if ("REJECTED".equals(st)) hasRejected = true;
            }
            if (hasApproved) return "APPROVED";
            if (hasPending) return "PENDING";
            if (hasEnded) return "ENDED";
            if (hasRejected) return "REJECTED";
            return "CANCELLED";
        }
    }

    private final BookingRepository bookingRepository;

    private final MutableLiveData<List<ApplicationGroup>> groups = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> actionSuccess = new MutableLiveData<>();

    private List<ApplicationGroup> allGroups = Collections.emptyList();
    private int currentFilter = FILTER_ALL;

    public TenantApplicationsViewModel(@NonNull Application application) {
        super(application);
        bookingRepository = ((ToLetApplication) application).getBookingRepository();
    }

    public LiveData<List<ApplicationGroup>> getGroups() {
        return groups;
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

    public int getCurrentFilter() {
        return currentFilter;
    }

    public void setFilter(int filter) {
        currentFilter = filter;
        groups.setValue(filterApplicationGroups(allGroups, currentFilter));
    }

    public void loadMyBookings() {
        loading.setValue(true);
        errorMessage.setValue(null);
        bookingRepository.getMyBookings(1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                allGroups = groupBookingsByApplicationId(result.getData());
                groups.postValue(filterApplicationGroups(allGroups, currentFilter));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void cancelBookingRow(@NonNull String bookingId) {
        loading.setValue(true);
        errorMessage.setValue(null);
        bookingRepository.updateBookingStatus(bookingId, "CANCELLED", result -> {
            loading.postValue(false);
            if (result.isSuccess()) {
                actionSuccess.postValue(new Event<>("Application cancelled."));
                loadMyBookings();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    @NonNull
    public static List<ApplicationGroup> groupBookingsByApplicationId(@NonNull List<BookingDto> rows) {
        Map<String, List<BookingDto>> grouped = new LinkedHashMap<>();
        for (BookingDto row : rows) {
            String key = (row.getApplicationId() != null && !row.getApplicationId().isEmpty())
                    ? row.getApplicationId()
                    : row.getId();
            if (key == null) key = String.valueOf(grouped.size());
            List<BookingDto> bucket = grouped.get(key);
            if (bucket == null) {
                bucket = new ArrayList<>();
                grouped.put(key, bucket);
            }
            bucket.add(row);
        }

        List<ApplicationGroup> result = new ArrayList<>(grouped.size());
        for (Map.Entry<String, List<BookingDto>> entry : grouped.entrySet()) {
            result.add(new ApplicationGroup(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    @NonNull
    public static List<ApplicationGroup> filterApplicationGroups(
            @NonNull List<ApplicationGroup> source,
            int filter
    ) {
        if (filter == FILTER_ALL) {
            return source;
        }
        List<ApplicationGroup> out = new ArrayList<>();
        for (ApplicationGroup group : source) {
            boolean open = group.hasCancelableRow();
            if (filter == FILTER_OPEN && open) {
                out.add(group);
            } else if (filter == FILTER_CLOSED && !open) {
                out.add(group);
            }
        }
        return out;
    }
}
