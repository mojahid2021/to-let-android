package com.mojahid.to_let.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.data.repository.UserRepository;
import com.mojahid.to_let.util.Event;

public class EditProfileViewModel extends AndroidViewModel {

    private final UserRepository userRepository;
    private final SessionManager sessionManager;

    private final MutableLiveData<UserDto> user = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> savedSuccess = new MutableLiveData<>();

    public EditProfileViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        this.userRepository = app.getUserRepository();
        this.sessionManager = app.getSessionManager();
        this.user.setValue(sessionManager.getUser());
    }

    public LiveData<UserDto> getUser() {
        return user;
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<Boolean>> getSavedSuccess() {
        return savedSuccess;
    }

    public void loadProfile() {
        userRepository.getProfile(result -> {
            if (result.isSuccess() && result.getData() != null) {
                user.setValue(result.getData());
            }
        });
    }

    public void saveProfile(@NonNull String firstName, @NonNull String lastName) {
        errorMessage.setValue(null);
        saving.setValue(true);

        userRepository.updateProfile(firstName.trim(), lastName.trim(), result -> {
            saving.setValue(false);
            if (result.isSuccess() && result.getData() != null) {
                user.setValue(result.getData());
                savedSuccess.setValue(new Event<>(true));
            } else if (!result.getMessage().isEmpty()) {
                errorMessage.setValue(result.getMessage());
            }
        });
    }
}
