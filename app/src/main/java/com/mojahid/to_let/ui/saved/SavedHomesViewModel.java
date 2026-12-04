package com.mojahid.to_let.ui.saved;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FavoriteDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.EngagementRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Loads the homes saved on this device. Saved ids live in SessionManager;
 * the details come from the API.
 */
public class SavedHomesViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final EngagementRepository engagementRepository;

    private final MutableLiveData<List<PropertyDto>> homes = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>(null);

    public SavedHomesViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        engagementRepository = app.getEngagementRepository();
    }

    public LiveData<List<PropertyDto>> getHomes() {
        return homes;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void clearError() {
        errorMessage.setValue(null);
    }

    /** Syncs hearts with the server favorites first (when allowed), then loads each home's details. */
    public void load() {
        errorMessage.setValue(null);
        if (!sessionManager.hasToken() || !sessionManager.hasPermission(PermissionConstants.FAVORITE_MY_FAVORITES_VIEW)) {
            loadDetails(null);
            return;
        }
        loading.setValue(true);
        engagementRepository.listFavorites(result -> {
            String syncError = null;
            if (result.isSuccess() && result.getData() != null) {
                List<String> favoriteIds = new ArrayList<>();
                for (FavoriteDto favorite : result.getData()) {
                    favoriteIds.add(favorite.getPropertyId());
                }
                sessionManager.replaceSavedProperties(favoriteIds);
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                syncError = result.getMessage();
            }
            loadDetails(syncError);
        });
    }

    private void loadDetails(@Nullable String syncError) {
        List<String> ids = new ArrayList<>(sessionManager.getSavedPropertyIds());
        Collections.sort(ids);
        if (ids.isEmpty()) {
            homes.setValue(Collections.emptyList());
            loading.setValue(false);
            errorMessage.setValue(syncError);
            return;
        }

        loading.setValue(true);
        PropertyDto[] slots = new PropertyDto[ids.size()];
        AtomicInteger remaining = new AtomicInteger(ids.size());
        AtomicInteger failures = new AtomicInteger(0);
        for (int i = 0; i < ids.size(); i++) {
            final int index = i;
            propertyRepository.getPropertyById(ids.get(i), result -> {
                if (result.isSuccess() && result.getData() != null) {
                    slots[index] = result.getData();
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    failures.incrementAndGet();
                }
                // The last callback publishes every slot; decrementing is the happens-before edge.
                if (remaining.decrementAndGet() == 0) {
                    List<PropertyDto> loaded = new ArrayList<>();
                    for (PropertyDto slot : slots) {
                        if (slot != null) loaded.add(slot);
                    }
                    homes.postValue(loaded);
                    loading.postValue(false);
                    if (syncError != null) {
                        errorMessage.postValue(syncError);
                    } else if (failures.get() > 0) {
                        errorMessage.postValue(getApplication().getString(R.string.saved_load_error));
                    }
                }
            });
        }
    }

    public void remove(@NonNull String propertyId) {
        if (sessionManager.isPropertySaved(propertyId)) {
            sessionManager.toggleSavedProperty(propertyId);
            engagementRepository.syncFavorite(propertyId, false);
        }
        List<PropertyDto> current = homes.getValue();
        if (current != null) {
            List<PropertyDto> next = new ArrayList<>(current.size());
            for (PropertyDto item : current) {
                if (!propertyId.equals(item.getId())) {
                    next.add(item);
                }
            }
            homes.setValue(next);
        } else {
            loadDetails(null);
        }
    }

    public void clearAll() {
        List<String> ids = new ArrayList<>(sessionManager.getSavedPropertyIds());
        sessionManager.replaceSavedProperties(Collections.emptyList());
        for (String id : ids) {
            engagementRepository.syncFavorite(id, false);
        }
        homes.setValue(Collections.emptyList());
    }
}
