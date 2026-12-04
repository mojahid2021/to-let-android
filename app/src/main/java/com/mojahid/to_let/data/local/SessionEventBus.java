package com.mojahid.to_let.data.local;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.util.Event;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Application-wide session event channel for global 401 session expiration
 * and permission/profile refresh notifications.
 */
public class SessionEventBus {

    private final MutableLiveData<Event<String>> sessionExpired = new MutableLiveData<>();
    private final MutableLiveData<Integer> sessionVersion = new MutableLiveData<>(0);
    private final AtomicInteger versionCounter = new AtomicInteger(0);

    public void emitSessionExpired(@NonNull String message) {
        sessionExpired.postValue(new Event<>(message));
    }

    @NonNull
    public LiveData<Event<String>> getSessionExpired() {
        return sessionExpired;
    }

    public void emitSessionUpdated() {
        sessionVersion.postValue(versionCounter.incrementAndGet());
    }

    @NonNull
    public LiveData<Integer> getSessionVersion() {
        return sessionVersion;
    }
}
