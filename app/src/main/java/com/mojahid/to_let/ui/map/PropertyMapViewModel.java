package com.mojahid.to_let.ui.map;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.PagedResponse;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.PropertyRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Loads all houses, apartments, and other properties with coordinates for the Maps tab,
 * supporting instant client-side category and availability filtering.
 */
public class PropertyMapViewModel extends AndroidViewModel {

    public static final String CATEGORY_ALL = "ALL";
    public static final String CATEGORY_APARTMENT = "APARTMENT";
    public static final String CATEGORY_HOUSE = "HOUSE";
    public static final String CATEGORY_PENTHOUSE = "PENTHOUSE";
    public static final String CATEGORY_STUDIO = "STUDIO";
    public static final String CATEGORY_OTHER = "OTHER";

    private static final int PAGE_SIZE = 50;
    private static final int MAX_PAGES = 6;

    private final PropertyRepository propertyRepository;

    private final MutableLiveData<List<PropertyDto>> pinnedProperties = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>(CATEGORY_ALL);
    private final MutableLiveData<Boolean> availableOnly = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>(null);

    private final List<PropertyDto> allLoaded = new ArrayList<>();
    private int requestSeq = 0;
    private boolean hasLoadedOnce = false;

    public PropertyMapViewModel(@NonNull Application application) {
        super(application);
        propertyRepository = ((ToLetApplication) application).getPropertyRepository();
    }

    public LiveData<List<PropertyDto>> getPinnedProperties() {
        return pinnedProperties;
    }

    public LiveData<String> getSelectedCategory() {
        return selectedCategory;
    }

    public LiveData<Boolean> getAvailableOnly() {
        return availableOnly;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void loadIfNeeded() {
        if (!hasLoadedOnce) {
            refresh();
        }
    }

    public void refresh() {
        final int token = ++requestSeq;
        allLoaded.clear();
        loading.setValue(true);
        errorMessage.setValue(null);
        fetchPage(1, token);
    }

    public void selectCategory(@NonNull String category) {
        if (category.equals(selectedCategory.getValue())) return;
        selectedCategory.setValue(category);
        applyFilter();
    }

    public void toggleAvailableOnly() {
        boolean next = !Boolean.TRUE.equals(availableOnly.getValue());
        availableOnly.setValue(next);
        applyFilter();
    }

    private void fetchPage(int page, int token) {
        propertyRepository.searchProperties(null, null, null, null, null, page, PAGE_SIZE, result -> {
            if (token != requestSeq) return;
            if (result.isSuccess() && result.getData() != null) {
                hasLoadedOnce = true;
                PagedResponse<PropertyDto> resp = result.getData();
                allLoaded.addAll(resp.getItems());
                applyFilter();

                int totalPages = Math.min(MAX_PAGES, Math.max(1, resp.getTotalPages()));
                if (page < totalPages && !resp.getItems().isEmpty()) {
                    fetchPage(page + 1, token);
                } else {
                    loading.postValue(false);
                }
            } else {
                loading.postValue(false);
                if (result.getStatus() != ApiResult.Status.UNAUTHORIZED && allLoaded.isEmpty()) {
                    errorMessage.postValue(result.getMessage());
                }
            }
        });
    }

    private void applyFilter() {
        String category = selectedCategory.getValue();
        if (category == null) category = CATEGORY_ALL;
        boolean onlyAvail = Boolean.TRUE.equals(availableOnly.getValue());

        List<PropertyDto> out = new ArrayList<>();
        for (PropertyDto prop : allLoaded) {
            if (!hasValidCoordinates(prop)) continue;
            if (onlyAvail && !isAvailable(prop)) continue;
            if (!matchesCategory(prop.getPropertyType(), category)) continue;
            out.add(prop);
        }
        pinnedProperties.postValue(out);
    }

    public static boolean hasValidCoordinates(@NonNull PropertyDto prop) {
        if (!prop.hasCoordinates()) return false;
        double lat = prop.getLatitude();
        double lng = prop.getLongitude();
        if (Double.isNaN(lat) || Double.isNaN(lng)) return false;
        if (Math.abs(lat) > 90.0 || Math.abs(lng) > 180.0) return false;
        return !(Math.abs(lat) < 0.0001 && Math.abs(lng) < 0.0001);
    }

    private static boolean isAvailable(@NonNull PropertyDto item) {
        if (item.getAvailableFlatCount() > 0) return true;
        String status = item.getStatus();
        if (status != null && !status.trim().isEmpty()) {
            return "AVAILABLE".equalsIgnoreCase(status.trim());
        }
        return item.isAvailable();
    }

    private static boolean matchesCategory(@Nullable String rawType, @NonNull String category) {
        if (CATEGORY_ALL.equals(category)) return true;
        String upper = rawType != null ? rawType.trim().toUpperCase(Locale.US) : "";
        if (CATEGORY_OTHER.equals(category)) {
            return !CATEGORY_APARTMENT.equals(upper)
                    && !CATEGORY_HOUSE.equals(upper)
                    && !CATEGORY_PENTHOUSE.equals(upper)
                    && !CATEGORY_STUDIO.equals(upper);
        }
        return category.equals(upper);
    }
}
