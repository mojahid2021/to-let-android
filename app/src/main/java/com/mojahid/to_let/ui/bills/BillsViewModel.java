package com.mojahid.to_let.ui.bills;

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
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.GenerateRentResultDto;
import com.mojahid.to_let.data.remote.dto.MeterReadingDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BillRepository;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.Event;
import com.mojahid.to_let.util.FileOpener;

import okhttp3.ResponseBody;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Bills tab state: filters, summary, bill list and rentals, plus billing actions. */
public class BillsViewModel extends AndroidViewModel {

    private final BillRepository billRepository;
    private final SessionManager sessionManager;

    private final MutableLiveData<BillsSummaryDto> summary = new MutableLiveData<>();
    private final MutableLiveData<List<BillDto>> bills = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<BillRentalDto>> rentals = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> feedback = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> error = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> actionDone = new MutableLiveData<>();
    private final MutableLiveData<Event<FileOpener.Downloaded>> file = new MutableLiveData<>();
    private final MutableLiveData<Event<List<MeterReadingDto>>> readings = new MutableLiveData<>();

    @Nullable
    private String billingMonth = BillFormat.currentBillingMonth();
    private String propertyId;
    private String status;
    private String kind;
    private boolean loaded;
    private boolean mine;

    public BillsViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        billRepository = app.getBillRepository();
        sessionManager = app.getSessionManager();
    }

    public LiveData<BillsSummaryDto> getSummary() { return summary; }
    public LiveData<List<BillDto>> getBills() { return bills; }
    public LiveData<List<BillRentalDto>> getRentals() { return rentals; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<Event<String>> getFeedback() { return feedback; }
    public LiveData<Event<String>> getError() { return error; }
    public LiveData<Event<Boolean>> getActionDone() { return actionDone; }
    public LiveData<Event<FileOpener.Downloaded>> getFile() { return file; }
    public LiveData<Event<List<MeterReadingDto>>> getReadings() { return readings; }

    /** The tenant view: the caller's own bills only. Set before the first load. */
    public void setMine(boolean mine) { this.mine = mine; }

    @Nullable public String getBillingMonth() { return billingMonth; }
    @Nullable public String getPropertyId() { return propertyId; }
    @Nullable public String getStatus() { return status; }
    @Nullable public String getKind() { return kind; }

    /** Loads once per screen; later refreshes come from pull-to-refresh, filters, and actions. */
    public void loadOnce() {
        if (!loaded) {
            loaded = true;
            load();
        }
    }

    public void setFilters(
            @Nullable String month,
            @Nullable String propertyId,
            @Nullable String status,
            @Nullable String kind
    ) {
        this.billingMonth = mine ? month : (month != null ? month : BillFormat.currentBillingMonth());
        this.propertyId = propertyId;
        this.status = status;
        this.kind = kind;
        load();
    }

    public void load() {
        if (mine) {
            loading.postValue(true);
            billRepository.getMyBills(billingMonth, status, result -> {
                if (result.isSuccess() && result.getData() != null) bills.postValue(result.getData());
                else reportError(result.getMessage());
                loading.postValue(false);
            });
            return;
        }
        String effectiveMonth = billingMonth != null ? billingMonth : BillFormat.currentBillingMonth();
        billingMonth = effectiveMonth;

        boolean wantSummary = sessionManager.hasPermission(PermissionConstants.BILL_SUMMARY_VIEW);
        boolean wantBills = sessionManager.hasPermission(PermissionConstants.BILL_BILL_VIEW);
        boolean wantRentals = sessionManager.hasPermission(PermissionConstants.BILL_RENTAL_VIEW);
        int count = (wantSummary ? 1 : 0) + (wantBills ? 1 : 0) + (wantRentals ? 1 : 0);
        if (count == 0) {
            loading.postValue(false);
            return;
        }

        AtomicInteger pending = new AtomicInteger(count);
        loading.postValue(true);
        Runnable done = () -> {
            if (pending.decrementAndGet() == 0) loading.postValue(false);
        };

        if (wantSummary) {
            billRepository.getSummary(effectiveMonth, propertyId, result -> {
                if (result.isSuccess() && result.getData() != null) summary.postValue(result.getData());
                else reportError(result.getMessage());
                done.run();
            });
        }
        if (wantBills) {
            billRepository.getBills(propertyId, effectiveMonth, status, kind, result -> {
                if (result.isSuccess() && result.getData() != null) bills.postValue(result.getData());
                else reportError(result.getMessage());
                done.run();
            });
        }
        if (wantRentals) {
            billRepository.getRentals(result -> {
                if (result.isSuccess() && result.getData() != null) rentals.postValue(result.getData());
                else reportError(result.getMessage());
                done.run();
            });
        }
    }

    public void generateRent(@NonNull String month, @NonNull String dueDate, @Nullable String buildingId) {
        billRepository.generateRent(month, dueDate, buildingId, result -> {
            GenerateRentResultDto data = result.getData();
            if (!result.isSuccess() || data == null) {
                reportError(result.getMessage());
                return;
            }
            billingMonth = data.getBillingMonth();
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_generated,
                    data.getCreated(), data.getBillingMonth(), data.getSkipped())));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    public void createBill(
            @NonNull String bookingId,
            @NonNull String kind,
            @NonNull String title,
            double amount,
            @NonNull String month,
            @NonNull String dueDate
    ) {
        billRepository.createBill(bookingId, kind, title, amount, month, dueDate, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_added,
                    bill.getTitle(), DateTimeUtils.formatCurrencyBdt(bill.getAmount()))));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    /** Only the changed fields are sent; null means unchanged. */
    public void updateBill(
            @NonNull String billId,
            @Nullable String title,
            @Nullable Double amount,
            @Nullable String dueDate
    ) {
        billRepository.updateBill(billId, title, amount, dueDate, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_updated, bill.getTitle())));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    public void voidBill(@NonNull String billId) {
        billRepository.voidBill(billId, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_voided, bill.getTitle())));
            load();
        });
    }

    public void recordPayment(
            @NonNull String billId,
            double amount,
            @NonNull String method,
            @Nullable String note
    ) {
        billRepository.recordPayment(billId, amount, method, note, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_recorded,
                    DateTimeUtils.formatCurrencyBdt(amount), bill.getTitle(),
                    BillFormat.statusLabel(getApplication(), bill.getStatus()))));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    public void reversePayment(@NonNull String paymentId, @Nullable String note) {
        billRepository.reversePayment(paymentId, note, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_reversed, bill.getTitle())));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    public void downloadInvoice(@NonNull String bookingId, @NonNull String month) {
        billRepository.getInvoice(bookingId, month,
                result -> postFile(result, "invoice-" + month + ".pdf", "application/pdf"));
    }

    public void downloadReceipt(@NonNull String paymentId) {
        billRepository.getReceipt(paymentId,
                result -> postFile(result, "receipt-" + paymentId + ".pdf", "application/pdf"));
    }

    public void exportBills(@NonNull String month) {
        billRepository.exportBills(month, result -> postFile(result, "bills-" + month + ".csv", "text/csv"));
    }

    private void postFile(
            @NonNull ApiResult<ResponseBody> result,
            @NonNull String name,
            @NonNull String mime
    ) {
        if (!result.isSuccess() || result.getData() == null) {
            reportError(result.getMessage());
            return;
        }
        try {
            file.postValue(new Event<>(new FileOpener.Downloaded(name, mime, result.getData().bytes())));
        } catch (java.io.IOException e) {
            reportError(null);
        }
    }

    public void recordMeterReading(
            @NonNull String bookingId,
            @NonNull String kind,
            double reading,
            @Nullable String readingDateIso
    ) {
        billRepository.createMeterReading(bookingId, kind, reading, readingDateIso, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_reading,
                    BillFormat.kindLabel(getApplication(), kind))));
            actionDone.postValue(new Event<>(true));
        });
    }

    public void loadMeterReadings(@NonNull String bookingId, @Nullable String kind) {
        billRepository.getMeterReadings(bookingId, kind, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                reportError(result.getMessage());
                return;
            }
            readings.postValue(new Event<>(result.getData()));
            actionDone.postValue(new Event<>(true));
        });
    }

    public void createMeterBill(
            @NonNull String bookingId,
            @NonNull String kind,
            @NonNull String month,
            double unitRate,
            @NonNull String dueDate
    ) {
        billRepository.createMeterBill(bookingId, kind, month, unitRate, dueDate, result -> {
            BillDto bill = result.getData();
            if (!result.isSuccess() || bill == null) {
                reportError(result.getMessage());
                return;
            }
            feedback.postValue(new Event<>(getApplication().getString(R.string.bills_fb_added,
                    bill.getTitle(), DateTimeUtils.formatCurrencyBdt(bill.getAmount()))));
            actionDone.postValue(new Event<>(true));
            load();
        });
    }

    private void reportError(@Nullable String message) {
        String text = message != null && !message.isEmpty()
                ? message
                : getApplication().getString(R.string.bills_err_generic);
        error.postValue(new Event<>(text));
    }
}
