package com.mojahid.to_let.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.LegalDto;
import com.mojahid.to_let.data.remote.dto.RegisterResponse;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.util.Event;

public class RegisterViewModel extends AndroidViewModel {

    private final AuthRepository repository;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<LegalDto> legal = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<RegisterResponse>> registerSuccess = new MutableLiveData<>();

    public RegisterViewModel(@NonNull Application application) {
        super(application);
        this.repository = ((ToLetApplication) application).getAuthRepository();
        ((ToLetApplication) application).getLegalRepository().getLegal(result -> {
            if (result.isSuccess() && result.getData() != null) {
                legal.setValue(result.getData());
            }
        });
    }

    public LiveData<LegalDto> getLegal() {
        return legal;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<RegisterResponse>> getRegisterSuccess() {
        return registerSuccess;
    }

    public void register(
            @NonNull String firstName,
            @NonNull String lastName,
            @NonNull String email,
            @NonNull String phone,
            @NonNull String password
    ) {
        errorMessage.setValue(null);
        loading.setValue(true);

        repository.register(firstName, lastName, email, phone, password, result -> {
            loading.setValue(false);
            if (result.getStatus() == AuthResult.Status.SUCCESS && result.getData() != null) {
                registerSuccess.setValue(new Event<>(result.getData()));
            } else {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
