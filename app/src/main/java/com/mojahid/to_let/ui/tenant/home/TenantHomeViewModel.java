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
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TenantHomeViewModel extends AndroidViewModel {

    public static final String CATEGORY_ALL = "ALL";
    public static final String CATEGORY_HOUSE = "HOUSE";
    public static final String CATEGORY_APARTMENT = "APARTMENT";
    public static final String CATEGORY_VILLA = "VILLA";

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final TourRepository tourRepository;

    private final MutableLiveData<UserDto> user = new MutableLiveData<>();
    private final MutableLiveData<List<PropertyDto>> featuredProperties = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<TourDto> nextVisit = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>(CATEGORY_ALL);
    private final MutableLiveData<String> selectedCity = new MutableLiveData<>(null);
    private final Set<String> discoveredCities = new LinkedHashSet<>();

    public TenantHomeViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        tourRepository = app.getTourRepository();
        user.setValue(sessionManager.getUser());
        discoveredCities.add("Dhaka");
        discoveredCities.add("Chattogram");
        discoveredCities.add("Sylhet");
        discoveredCities.add("Rajshahi");
        discoveredCities.add("Khulna");
    }

    public LiveData<UserDto> getUser() {
        return user;
    }

    public LiveData<List<PropertyDto>> getFeaturedProperties() {
        return featuredProperties;
    }

    public LiveData<TourDto> getNextVisit() {
        return nextVisit;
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

    public LiveData<String> getSelectedCity() {
        return selectedCity;
    }

    @NonNull
    public List<String> getAvailableCities() {
        return new ArrayList<>(discoveredCities);
    }

    public void syncUser() {
        user.setValue(sessionManager.getUser());
    }

    public boolean isPropertySaved(@NonNull String propertyId) {
        return sessionManager.isPropertySaved(propertyId);
    }

    public boolean toggleSavedProperty(@NonNull String propertyId) {
        return sessionManager.toggleSavedProperty(propertyId);
    }

    public void selectCategory(@NonNull String category) {
        if (category.equals(selectedCategory.getValue())) {
            return;
        }
        selectedCategory.setValue(category);
        loadProperties();
    }

    public void selectCity(@Nullable String city) {
        String normalized = (city != null && !city.trim().isEmpty()) ? city.trim() : null;
        String current = selectedCity.getValue();
        if ((normalized == null && current == null)
                || (normalized != null && normalized.equalsIgnoreCase(current))) {
            return;
        }
        selectedCity.setValue(normalized);
        loadProperties();
    }

    public void loadHome() {
        loadProperties();
        tourRepository.getMyTours(1, 20, result -> {
            if (result.isSuccess() && result.getData() != null) {
                nextVisit.postValue(pickNearestUpcomingTour(result.getData()));
            }
        });
    }

    private void loadProperties() {
        loading.setValue(true);
        errorMessage.setValue(null);

        final String category = selectedCategory.getValue() != null ? selectedCategory.getValue() : CATEGORY_ALL;
        final String city = selectedCity.getValue();
        final String apiPropertyType = (CATEGORY_HOUSE.equals(category) || CATEGORY_APARTMENT.equals(category))
                ? category
                : null;
        final int limit = CATEGORY_VILLA.equals(category) ? 20 : 12;

        propertyRepository.searchProperties(city, apiPropertyType, null, null, null, 1, limit, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                PagedResponse<PropertyDto> page = result.getData();
                List<PropertyDto> items = page.getItems();
                for (PropertyDto p : items) {
                    if (p.getCity() != null && !p.getCity().trim().isEmpty()) {
                        discoveredCities.add(p.getCity().trim());
                    }
                }
                if (CATEGORY_VILLA.equals(category)) {
                    List<PropertyDto> villas = new ArrayList<>();
                    for (PropertyDto p : items) {
                        String type = p.getPropertyType() != null ? p.getPropertyType() : "";
                        String title = p.getTitle() != null ? p.getTitle().toLowerCase(Locale.US) : "";
                        if ("VILLA".equalsIgnoreCase(type) || title.contains("villa")) {
                            villas.add(p);
                        }
                    }
                    featuredProperties.postValue(villas);
                } else {
                    featuredProperties.postValue(items);
                }
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public static TourDto pickNearestUpcomingTour(@NonNull List<TourDto> tours) {
        TourDto best = null;
        Date bestDate = null;
        for (TourDto tour : tours) {
            String status = tour.getStatus() != null ? tour.getStatus().toUpperCase(Locale.US) : "";
            if (!"PENDING".equals(status) && !"CONFIRMED".equals(status)) {
                continue;
            }
            if (!DateTimeUtils.isFuture(tour.getScheduledAt())) {
                continue;
            }
            Date d = DateTimeUtils.parseIsoUtc(tour.getScheduledAt());
            if (d != null && (bestDate == null || d.before(bestDate))) {
                bestDate = d;
                best = tour;
            }
        }
        return best;
    }
}
