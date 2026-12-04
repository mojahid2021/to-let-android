package com.mojahid.to_let.ui.landlord;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.DashboardRepository;

public class LandlordSummaryViewModel extends AndroidViewModel {

    private final DashboardRepository repository;
    private final MutableLiveData<LandlordDashboardDto> summary = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LandlordSummaryViewModel(@NonNull Application application) {
        super(application);
        repository = ((ToLetApplication) application).getDashboardRepository();
    }

    public LiveData<LandlordDashboardDto> getSummary() {
        return summary;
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
        repository.getLandlordDashboard(result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                summary.postValue(result.getData());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
