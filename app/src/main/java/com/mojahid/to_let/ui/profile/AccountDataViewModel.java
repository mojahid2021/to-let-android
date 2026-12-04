package com.mojahid.to_let.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.repository.UserRepository;
import com.mojahid.to_let.util.Event;

public class AccountDataViewModel extends AndroidViewModel {

    private final UserRepository userRepository;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> exported = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> deleted = new MutableLiveData<>();

    public AccountDataViewModel(@NonNull Application application) {
        super(application);
        this.userRepository = ((ToLetApplication) application).getUserRepository();
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getExported() {
        return exported;
    }

    public LiveData<Event<Boolean>> getDeleted() {
        return deleted;
    }

    public void exportData() {
        errorMessage.setValue(null);
        busy.setValue(true);
        userRepository.exportMyData(result -> {
            busy.setValue(false);
            if (result.isSuccess() && result.getData() != null) {
                exported.setValue(new Event<>(result.getData().toString()));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }

    public void deleteAccount(@NonNull String password) {
        errorMessage.setValue(null);
        busy.setValue(true);
        userRepository.deleteMyAccount(password, result -> {
            busy.setValue(false);
            if (result.isSuccess()) {
                deleted.setValue(new Event<>(true));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
