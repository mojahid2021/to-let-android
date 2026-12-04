package com.mojahid.to_let.ui.engagement;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.EngagementRepository;

import java.util.Collections;
import java.util.List;

public class SavedSearchesViewModel extends AndroidViewModel {

    private final EngagementRepository repository;

    private final MutableLiveData<List<SavedSearchDto>> searches = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public SavedSearchesViewModel(@NonNull Application application) {
        super(application);
        repository = ((ToLetApplication) application).getEngagementRepository();
    }

    public LiveData<List<SavedSearchDto>> getSearches() {
        return searches;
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
        repository.listSavedSearches(result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                searches.postValue(result.getData());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void delete(@NonNull String id) {
        errorMessage.setValue(null);
        repository.deleteSavedSearch(id, result -> {
            if (result.isSuccess()) {
                load();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
