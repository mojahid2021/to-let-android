package com.mojahid.to_let.ui.tenant.search;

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
import com.mojahid.to_let.data.repository.BaseRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchResultsViewModel extends AndroidViewModel {

    private static final int PAGE_SIZE = 12;   // website Explore: limit 12

    private final PropertyRepository propertyRepository;

    private final MutableLiveData<List<PropertyDto>> results = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> totalCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    @Nullable
    private String city;
    @Nullable
    private String propertyType;
    @Nullable
    private Double minRent;
    @Nullable
    private Double maxRent;
    @Nullable
    private Integer bedrooms;

    /** Filters beyond the basics (division, amenities, sort...), keyed like the query parameters. */
    private Map<String, String> extras = new HashMap<>();

    private int currentPage = 1;
    private int totalPages = 1;
    private int requestSeq = 0;
    private final List<PropertyDto> accumulated = new ArrayList<>();

    public SearchResultsViewModel(@NonNull Application application) {
        super(application);
        propertyRepository = ((ToLetApplication) application).getPropertyRepository();
    }

    public LiveData<List<PropertyDto>> getResults() {
        return results;
    }

    public LiveData<Integer> getTotalCount() {
        return totalCount;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    @Nullable
    public String getCity() {
        return city;
    }

    @Nullable
    public String getPropertyType() {
        return propertyType;
    }

    @Nullable
    public Double getMinRent() {
        return minRent;
    }

    @Nullable
    public Double getMaxRent() {
        return maxRent;
    }

    @Nullable
    public Integer getBedrooms() {
        return bedrooms;
    }

    @NonNull
    public Map<String, String> getExtras() {
        return extras;
    }

    public void setExtras(@NonNull Map<String, String> extras) {
        this.extras = new HashMap<>(extras);
    }

    public void setInitialFilters(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        this.city = city != null && !city.trim().isEmpty() ? city.trim() : null;
        this.propertyType = propertyType;
        this.minRent = minRent;
        this.maxRent = maxRent;
        this.bedrooms = bedrooms;
    }

    public void setCity(@Nullable String city) {
        this.city = city != null && !city.trim().isEmpty() ? city.trim() : null;
    }

    public void setFilters(@Nullable String propertyType, @Nullable Double maxRent, @Nullable Integer bedrooms) {
        this.propertyType = propertyType;
        this.maxRent = maxRent;
        this.bedrooms = bedrooms;
    }

    public void clearAllFilters() {
        this.city = null;
        this.propertyType = null;
        this.minRent = null;
        this.maxRent = null;
        this.bedrooms = null;
        this.extras = new HashMap<>();
    }

    public void searchFirstPage() {
        currentPage = 1;
        totalPages = 1;
        accumulated.clear();
        fetchPage(1);
    }

    public void loadNextPageIfAvailable() {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        if (currentPage >= totalPages) return;
        fetchPage(currentPage + 1);
    }

    private void fetchPage(int page) {
        final int token = ++requestSeq;
        loading.setValue(true);
        errorMessage.setValue(null);

        BaseRepository.ResultCallback<PagedResponse<PropertyDto>> onResult =
                result -> {
                    if (token != requestSeq) {
                        return;
                    }
                    loading.postValue(false);
                    if (result.isSuccess() && result.getData() != null) {
                        PagedResponse<PropertyDto> resp = result.getData();
                        currentPage = resp.getPage();
                        totalPages = Math.max(1, resp.getTotalPages());
                        if (page == 1) {
                            accumulated.clear();
                        }
                        accumulated.addAll(resp.getItems());
                        results.postValue(new ArrayList<>(accumulated));
                        totalCount.postValue(resp.getTotal());
                    } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        errorMessage.postValue(result.getMessage());
                    }
                };

        if (extras.isEmpty()) {
            propertyRepository.searchProperties(city, propertyType, minRent, maxRent, bedrooms, page, PAGE_SIZE, onResult);
            return;
        }
        Map<String, String> query = new HashMap<>(extras);
        if (city != null) query.put("city", city);
        if (propertyType != null) query.put("propertyType", propertyType);
        if (minRent != null) query.put("minRent", String.valueOf(minRent));
        if (maxRent != null) query.put("maxRent", String.valueOf(maxRent));
        if (bedrooms != null) query.put("bedrooms", String.valueOf(bedrooms));
        query.put("page", String.valueOf(page));
        query.put("limit", String.valueOf(PAGE_SIZE));
        propertyRepository.searchPropertiesBy(query, onResult);
    }
}
