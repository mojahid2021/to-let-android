package com.mojahid.to_let.ui.deposits;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.data.repository.BillRepository;
import com.mojahid.to_let.data.repository.DepositRepository;
import com.mojahid.to_let.util.Event;

import java.util.Collections;
import java.util.List;

public class DepositsViewModel extends AndroidViewModel {

    private final DepositRepository repository;
    private final BillRepository billRepository;
    private final SessionManager sessionManager;

    private final MutableLiveData<List<DepositDto>> deposits = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<BillRentalDto>> rentals = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> feedback = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> error = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> actionDone = new MutableLiveData<>();

    private boolean mine;

    public DepositsViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        repository = app.getDepositRepository();
        billRepository = app.getBillRepository();
        sessionManager = app.getSessionManager();
    }

    public LiveData<List<DepositDto>> getDeposits() { return deposits; }
    public LiveData<List<BillRentalDto>> getRentals() { return rentals; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<Event<String>> getFeedback() { return feedback; }
    public LiveData<Event<String>> getError() { return error; }
    public LiveData<Event<Boolean>> getActionDone() { return actionDone; }

    public void setMine(boolean mine) { this.mine = mine; }

    public void load() {
        loading.postValue(true);
        BillRepository.ResultCallback<List<DepositDto>> callback = result -> {
            if (result.isSuccess() && result.getData() != null) deposits.postValue(result.getData());
            else reportError(result.getMessage());
            loading.postValue(false);
        };
        if (mine) repository.getMyDeposits(callback);
        else repository.getDeposits(callback);

        if (!mine && sessionManager.hasPermission(PermissionConstants.BILL_RENTAL_VIEW)) {
            billRepository.getRentals(result -> {
                if (result.isSuccess() && result.getData() != null) rentals.postValue(result.getData());
            });
        }
    }

    public void create(@NonNull String bookingId, @NonNull String kind, double amount, @Nullable String note) {
        repository.createDeposit(bookingId, kind, amount, note, result -> {
            if (!result.isSuccess()) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.deposits_fb_created)));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    public void addTransaction(@NonNull String depositId, @NonNull String type, double amount, @Nullable String note) {
        repository.addTransaction(depositId, type, amount, note, result -> {
            if (!result.isSuccess()) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.deposits_fb_movement)));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    private void reportError(@Nullable String message) {
        error.postValue(new Event<>(message != null && !message.isEmpty()
                ? message : getApplication().getString(R.string.deposits_err_generic)));
    }
}
