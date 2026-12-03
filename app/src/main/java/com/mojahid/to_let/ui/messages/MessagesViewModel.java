package com.mojahid.to_let.ui.messages;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.InquiryRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MessagesViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final InquiryRepository inquiryRepository;

    private final MutableLiveData<List<InquiryThreadDto>> filteredThreads = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    private List<InquiryThreadDto> allThreads = Collections.emptyList();
    private String searchQuery = "";

    public MessagesViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        inquiryRepository = app.getInquiryRepository();
    }

    public LiveData<List<InquiryThreadDto>> getFilteredThreads() {
        return filteredThreads;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    @Nullable
    public String getCurrentUserId() {
        return sessionManager.getCurrentUserId();
    }

    public void setSearchQuery(@Nullable String query) {
        searchQuery = query != null ? query.trim() : "";
        filteredThreads.setValue(filterThreads(allThreads, searchQuery));
    }

    public void loadThreads() {
        loading.setValue(true);
        errorMessage.setValue(null);
        inquiryRepository.getMyThreads(1, 50, result -> {
            loading.postValue(false);
            if (result.isSuccess() && result.getData() != null) {
                allThreads = result.getData();
                filteredThreads.postValue(filterThreads(allThreads, searchQuery));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    @NonNull
    public static List<InquiryThreadDto> filterThreads(
            @NonNull List<InquiryThreadDto> source,
            @NonNull String query
    ) {
        if (query.isEmpty()) {
            return source;
        }
        String needle = query.toLowerCase(Locale.ROOT);
        List<InquiryThreadDto> out = new ArrayList<>();
        for (InquiryThreadDto thread : source) {
            String title = thread.getPropertyTitle() != null ? thread.getPropertyTitle().toLowerCase(Locale.ROOT) : "";
            String last = thread.getLastMessage() != null ? thread.getLastMessage().toLowerCase(Locale.ROOT) : "";
            if (title.contains(needle) || last.contains(needle)) {
                out.add(thread);
            }
        }
        return out;
    }
}
