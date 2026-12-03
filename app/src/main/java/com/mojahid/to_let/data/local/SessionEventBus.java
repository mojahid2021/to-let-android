package com.mojahid.to_let.data.local;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.util.Event;

/**
 * Application-wide session event channel for global 401 session expiration handling.
 */
public class SessionEventBus {

    private final MutableLiveData<Event<String>> sessionExpired = new MutableLiveData<>();

    public void emitSessionExpired(@NonNull String message) {
        sessionExpired.postValue(new Event<>(message));
    }

    @NonNull
    public LiveData<Event<String>> getSessionExpired() {
        return sessionExpired;
    }
}
