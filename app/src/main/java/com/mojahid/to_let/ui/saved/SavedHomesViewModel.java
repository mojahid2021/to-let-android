package com.mojahid.to_let.ui.saved;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.PropertyRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Loads the homes saved on this device. Saved ids live in SessionManager; the details come from the API. */
public class SavedHomesViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;

    private final MutableLiveData<List<PropertyDto>> homes = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    public SavedHomesViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
    }

    public LiveData<List<PropertyDto>> getHomes() {
        return homes;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public void load() {
        List<String> ids = new ArrayList<>(sessionManager.getSavedPropertyIds());
        Collections.sort(ids);
        if (ids.isEmpty()) {
            homes.setValue(Collections.emptyList());
            return;
        }

        loading.setValue(true);
        PropertyDto[] slots = new PropertyDto[ids.size()];
        AtomicInteger remaining = new AtomicInteger(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            final int index = i;
            propertyRepository.getPropertyById(ids.get(i), result -> {
                if (result.isSuccess() && result.getData() != null) {
                    slots[index] = result.getData();
                }
                // The last callback publishes every slot; decrementing is the happens-before edge.
                if (remaining.decrementAndGet() == 0) {
                    List<PropertyDto> loaded = new ArrayList<>();
                    for (PropertyDto slot : slots) {
                        if (slot != null) loaded.add(slot);
                    }
                    homes.postValue(loaded);
                    loading.postValue(false);
                }
            });
        }
    }

    public void remove(@NonNull String propertyId) {
        if (sessionManager.isPropertySaved(propertyId)) {
            sessionManager.toggleSavedProperty(propertyId);
        }
        load();
    }
}
