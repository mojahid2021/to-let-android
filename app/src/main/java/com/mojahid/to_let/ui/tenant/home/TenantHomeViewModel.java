package com.mojahid.to_let.ui.tenant.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.PagedResponse;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.PropertyRepository;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Public home ViewModel: supports live city/area search, category chips, rent & bedroom filters, and saved state. */
public class TenantHomeViewModel extends AndroidViewModel {

    public static final String CATEGORY_ALL = "ALL";
    public static final String CATEGORY_APARTMENT = "APARTMENT";
    public static final String CATEGORY_HOUSE = "HOUSE";
    public static final String CATEGORY_PENTHOUSE = "PENTHOUSE";
    public static final String CATEGORY_STUDIO = "STUDIO";

    private static final int HOME_LIMIT = 10;

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;

    private final MutableLiveData<List<PropertyDto>> listings = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> total = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>(CATEGORY_ALL);
    private final MutableLiveData<Integer> filtersRevision = new MutableLiveData<>(0);

    @Nullable
    private String searchQuery;
    @Nullable
    private Double maxRent;
    @Nullable
    private Integer bedrooms;
    private int requestSeq = 0;

    public TenantHomeViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
    }

    public LiveData<List<PropertyDto>> getListings() {
        return listings;
    }

    public LiveData<Integer> getTotal() {
        return total;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<String> getSelectedCategory() {
        return selectedCategory;
    }

    public LiveData<Integer> getFiltersRevision() {
        return filtersRevision;
    }

    @Nullable
    public String getSearchQuery() {
        return searchQuery;
    }

    @Nullable
    public Double getMaxRent() {
        return maxRent;
    }

    @Nullable
    public Integer getBedrooms() {
        return bedrooms;
    }

    public boolean hasActiveSearchOrFilters() {
        return searchQuery != null || maxRent != null || bedrooms != null;
    }

    public boolean hasSheetFilters() {
        return maxRent != null || bedrooms != null;
    }

    public void loadHome() {
        loadListings();
    }

    public void selectCategory(@NonNull String category) {
        if (Objects.equals(category, selectedCategory.getValue())) {
            return;
        }
        selectedCategory.setValue(category);
        bumpFiltersRevision();
        loadListings();
    }

    public void setSearchQuery(@Nullable String rawQuery) {
        String normalized = rawQuery != null && !rawQuery.trim().isEmpty() ? rawQuery.trim() : null;
        if (Objects.equals(normalized, searchQuery)) {
            return;
        }
        searchQuery = normalized;
        bumpFiltersRevision();
        loadListings();
    }

    public void applyFilters(
            @Nullable String propertyType,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        String nextCategory = (propertyType == null || propertyType.trim().isEmpty())
                ? CATEGORY_ALL
                : propertyType.trim().toUpperCase(Locale.US);
        this.maxRent = maxRent;
        this.bedrooms = bedrooms;
        if (!Objects.equals(nextCategory, selectedCategory.getValue())) {
            selectedCategory.setValue(nextCategory);
        }
        bumpFiltersRevision();
        loadListings();
    }

    public void clearMaxRent() {
        if (maxRent == null) return;
        maxRent = null;
        bumpFiltersRevision();
        loadListings();
    }

    public void clearBedrooms() {
        if (bedrooms == null) return;
        bedrooms = null;
        bumpFiltersRevision();
        loadListings();
    }

    public void clearSearchAndFilters() {
        searchQuery = null;
        maxRent = null;
        bedrooms = null;
        selectedCategory.setValue(CATEGORY_ALL);
        bumpFiltersRevision();
        loadListings();
    }

    public boolean isPropertySaved(@NonNull String propertyId) {
        return sessionManager.isPropertySaved(propertyId);
    }

    public void toggleSavedProperty(@NonNull String propertyId) {
        boolean saved = sessionManager.toggleSavedProperty(propertyId);
        ((ToLetApplication) getApplication()).getEngagementRepository().syncFavorite(propertyId, saved);
    }

    @Nullable
    public UserDto getCurrentUser() {
        return sessionManager.hasToken() ? sessionManager.getUser() : null;
    }

    private void bumpFiltersRevision() {
        Integer current = filtersRevision.getValue();
        filtersRevision.setValue((current != null ? current : 0) + 1);
    }

    private void loadListings() {
        final int token = ++requestSeq;
        loading.setValue(true);
        errorMessage.setValue(null);
        String category = selectedCategory.getValue();
        String propertyType = CATEGORY_ALL.equals(category) ? null : category;
        propertyRepository.searchProperties(
                searchQuery,
                propertyType,
                null,
                maxRent,
                bedrooms,
                1,
                HOME_LIMIT,
                result -> {
                    if (token != requestSeq) {
                        return;
                    }
                    loading.postValue(false);
                    if (result.isSuccess() && result.getData() != null) {
                        PagedResponse<PropertyDto> page = result.getData();
                        listings.postValue(page.getItems());
                        total.postValue(page.getTotal());
                    } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        errorMessage.postValue(result.getMessage());
                    }
                }
        );
    }
}
