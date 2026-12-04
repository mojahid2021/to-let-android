package com.mojahid.to_let.ui.notifications;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.NotificationDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.NotificationRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotificationsViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final NotificationRepository repository;

    private final MutableLiveData<List<NotificationDto>> items = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> unreadCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public NotificationsViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        repository = app.getNotificationRepository();
    }

    public LiveData<List<NotificationDto>> getItems() {
        return items;
    }

    public LiveData<Integer> getUnreadCount() {
        return unreadCount;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public boolean canMarkRead() {
        return sessionManager.hasPermission(PermissionConstants.NOTIFICATION_READ_STATUS_UPDATE);
    }

    public boolean canMarkAllRead() {
        return sessionManager.hasPermission(PermissionConstants.NOTIFICATION_READ_ALL_UPDATE);
    }

    public void load() {
        if (!sessionManager.hasPermission(PermissionConstants.NOTIFICATION_MY_NOTIFICATIONS_VIEW)) {
            return;
        }
        loading.setValue(true);
        errorMessage.setValue(null);
        repository.getNotifications(false, 1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                items.postValue(result.getData());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
        if (sessionManager.hasPermission(PermissionConstants.NOTIFICATION_UNREAD_COUNT_VIEW)) {
            repository.getUnreadCount(result -> {
                if (result.isSuccess() && result.getData() != null) {
                    unreadCount.postValue(result.getData().getCount());
                }
            });
        }
    }

    public void markRead(@NonNull NotificationDto notification) {
        if (notification.isRead() || notification.getId() == null || !canMarkRead()) return;
        repository.markRead(notification.getId(), result -> {
            if (result.isSuccess()) {
                load();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void markAllRead() {
        repository.markAllRead(result -> {
            if (result.isSuccess()) {
                load();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
