package com.mojahid.to_let.ui.messages;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.InquiryMessageDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.util.InputValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final InquiryRepository inquiryRepository;

    private final MutableLiveData<InquiryThreadDto> thread = new MutableLiveData<>();
    private final MutableLiveData<List<InquiryMessageDto>> messages = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    @Nullable
    private String threadId;
    @Nullable
    private String propertyId;

    public ChatViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        inquiryRepository = app.getInquiryRepository();
    }

    public LiveData<InquiryThreadDto> getThread() {
        return thread;
    }

    public LiveData<List<InquiryMessageDto>> getMessages() {
        return messages;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Boolean> getSending() {
        return sending;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    @Nullable
    public String getCurrentUserId() {
        return sessionManager.getCurrentUserId();
    }

    @Nullable
    public String getThreadId() {
        return threadId;
    }

    public void init(@Nullable String initialThreadId, @Nullable String initialPropertyId) {
        this.threadId = initialThreadId != null && !initialThreadId.isEmpty() ? initialThreadId : null;
        this.propertyId = initialPropertyId != null && !initialPropertyId.isEmpty() ? initialPropertyId : null;

        if (this.threadId != null) {
            refreshThread(true);
        } else if (this.propertyId != null) {
            findExistingThreadForProperty(this.propertyId);
        }
    }

    private void findExistingThreadForProperty(@NonNull String propId) {
        loading.setValue(true);
        String myId = getCurrentUserId();
        inquiryRepository.getMyThreads(1, 50, result -> {
            if (result.isSuccess() && result.getData() != null) {
                for (InquiryThreadDto t : result.getData()) {
                    boolean sameProp = propId.equals(t.getPropertyId());
                    boolean amTenant = myId == null || myId.equals(t.getTenantId());
                    if (sameProp && amTenant && t.getId() != null) {
                        threadId = t.getId();
                        thread.postValue(t);
                        refreshThread(true);
                        return;
                    }
                }
            }
            loading.postValue(false);
        });
    }

    public void refreshThread(boolean showSpinner) {
        if (threadId == null) return;
        if (showSpinner) {
            loading.setValue(true);
        }
        errorMessage.setValue(null);
        inquiryRepository.getThreadMessages(threadId, 1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                InquiryThreadDto data = result.getData();
                thread.postValue(data);
                messages.postValue(data.getMessages());
                if (sessionManager.hasPermission(PermissionConstants.INQUIRY_THREAD_READ_UPDATE)) {
                    inquiryRepository.markThreadRead(threadId, r -> { });
                }
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public void sendMessage(@NonNull String text, @NonNull Runnable onSentClearInput) {
        String error = InputValidator.validateChatMessage(text);
        if (error != null) {
            errorMessage.setValue(error);
            return;
        }
        if (Boolean.TRUE.equals(sending.getValue())) return;

        sending.setValue(true);
        errorMessage.setValue(null);

        if (threadId != null) {
            inquiryRepository.replyToThread(threadId, text, result -> {
                sending.postValue(false);
                if (result.isSuccess() && result.getData() != null) {
                    onSentClearInput.run();
                    List<InquiryMessageDto> current = messages.getValue();
                    List<InquiryMessageDto> updated = new ArrayList<>(current != null ? current : Collections.emptyList());
                    updated.add(result.getData());
                    messages.postValue(updated);
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        } else if (propertyId != null) {
            inquiryRepository.startOrContinueInquiry(propertyId, text, result -> {
                sending.postValue(false);
                if (result.isSuccess() && result.getData() != null) {
                    onSentClearInput.run();
                    InquiryThreadDto created = result.getData();
                    threadId = created.getId();
                    thread.postValue(created);
                    messages.postValue(created.getMessages());
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        } else {
            sending.setValue(false);
            errorMessage.setValue("Missing property or conversation reference.");
        }
    }

    public static boolean isOutgoingMessage(
            @Nullable String currentUserId,
            @Nullable InquiryThreadDto thread,
            @NonNull InquiryMessageDto msg
    ) {
        if (currentUserId == null || currentUserId.isEmpty()) {
            return false;
        }
        if (currentUserId.equals(msg.getSenderId())) {
            return true;
        }
        if (thread != null && msg.getSenderSide() != null) {
            if ("inquirer".equalsIgnoreCase(msg.getSenderSide()) && currentUserId.equals(thread.getTenantId())) {
                return true;
            }
            if ("owner".equalsIgnoreCase(msg.getSenderSide()) && currentUserId.equals(thread.getLandlordId())) {
                return true;
            }
        }
        return false;
    }
}
