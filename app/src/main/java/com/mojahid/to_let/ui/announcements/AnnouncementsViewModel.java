package com.mojahid.to_let.ui.announcements;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.AnnouncementDto;
import com.mojahid.to_let.data.repository.AnnouncementRepository;

import java.util.Collections;
import java.util.List;

public class AnnouncementsViewModel extends AndroidViewModel {

    private final AnnouncementRepository repository;
    private final MutableLiveData<List<AnnouncementDto>> items = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public AnnouncementsViewModel(@NonNull Application application) {
        super(application);
        repository = ((ToLetApplication) application).getAnnouncementRepository();
    }

    public LiveData<List<AnnouncementDto>> getItems() {
        return items;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void load() {
        loading.setValue(true);
        errorMessage.setValue(null);
        repository.getAnnouncements(1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                items.postValue(result.getData());
            } else {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
