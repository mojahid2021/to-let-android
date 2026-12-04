package com.mojahid.to_let.ui.engagement;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.ReviewDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.EngagementRepository;

import java.util.Collections;
import java.util.List;

public class ReviewsReceivedViewModel extends AndroidViewModel {

    private final EngagementRepository repository;

    private final MutableLiveData<List<ReviewDto>> reviews = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public ReviewsReceivedViewModel(@NonNull Application application) {
        super(application);
        repository = ((ToLetApplication) application).getEngagementRepository();
    }

    public LiveData<List<ReviewDto>> getReviews() {
        return reviews;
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
        repository.receivedReviews(result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                reviews.postValue(result.getData());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
