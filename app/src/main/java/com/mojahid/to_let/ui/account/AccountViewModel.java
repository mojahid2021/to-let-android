package com.mojahid.to_let.ui.account;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.util.Event;

public class AccountViewModel extends AndroidViewModel {

    private final AuthRepository authRepository;

    private final MutableLiveData<Boolean> loggingOut = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> loggedOut = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> errorMessage = new MutableLiveData<>();

    public AccountViewModel(@NonNull Application application) {
        super(application);
        authRepository = ((ToLetApplication) application).getAuthRepository();
    }

    public LiveData<Boolean> getLoggingOut() {
        return loggingOut;
    }

    public LiveData<Event<String>> getLoggedOut() {
        return loggedOut;
    }

    public LiveData<Event<String>> getErrorMessage() {
        return errorMessage;
    }

    public void logout() {
        loggingOut.setValue(true);
        authRepository.logout(result -> {
            loggingOut.postValue(false);
            if (result.isSuccess()) {
                loggedOut.postValue(new Event<>(getApplication().getString(R.string.account_logged_out_toast)));
            } else {
                errorMessage.postValue(new Event<>(result.getMessage()));
            }
        });
    }
}
