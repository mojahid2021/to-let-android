package com.mojahid.to_let.ui.bills;

import android.view.inputmethod.EditorInfo;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.databinding.FragmentBillsBinding;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bills tab (website /dashboard/bills): monthly summary, bills with payments, and active rentals. */
public class BillsFragment extends Fragment {

    private static final List<String> STATUS_VALUES = Arrays.asList(null, "UNPAID", "PARTIALLY_PAID", "PAID", "VOID");
    private static final List<String> KIND_VALUES = Arrays.asList(
            null, "RENT", "ELECTRICITY", "GAS", "WATER", "SERVICE_CHARGE", "INTERNET", "OTHER");
    private static final List<String> UTILITY_KIND_VALUES = Arrays.asList(
            "ELECTRICITY", "GAS", "WATER", "SERVICE_CHARGE", "INTERNET", "OTHER");
    private static final List<String> METHOD_VALUES = Arrays.asList("CASH", "BANK_TRANSFER", "MOBILE_WALLET", "OTHER");

    private FragmentBillsBinding binding;
    private BillsViewModel viewModel;
    private SessionManager sessionManager;
    private BillAdapter billAdapter;
    private RentalAdapter rentalAdapter;
    private FormSheet activeSheet;
    private String expandedBillId;
    private boolean showRentals;
    private boolean canViewRentals;
    private boolean canGenerate;
    private boolean canCreate;
    private boolean canUpdate;
    private boolean canVoid;
    private boolean canPay;

    // Building filter: parallel lists; index 0 is "All buildings" (null id).
    private final List<String> buildingIds = new ArrayList<>();
    private final List<String> buildingLabels = new ArrayList<>();
    private List<String> statusLabels;
    private List<String> kindLabels;

    public static BillsFragment newInstance() {
        return new BillsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentBillsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();

        boolean hasAccess = sessionManager.hasAnyPermission(
                PermissionConstants.BILL_BILL_VIEW,
                PermissionConstants.BILL_SUMMARY_VIEW,
                PermissionConstants.BILL_RENTAL_VIEW,
                PermissionConstants.BILL_RENT_GENERATE,
                PermissionConstants.BILL_BILL_CREATE,
                PermissionConstants.BILL_BILL_UPDATE,
                PermissionConstants.BILL_STATUS_UPDATE,
                PermissionConstants.BILL_PAYMENT_CREATE);
        if (!hasAccess) {
            binding.layoutNoPermission.setVisibility(View.VISIBLE);
            binding.layoutBillsContent.setVisibility(View.GONE);
            return;
        }

        canViewRentals = sessionManager.hasPermission(PermissionConstants.BILL_RENTAL_VIEW);
        canGenerate = sessionManager.hasPermission(PermissionConstants.BILL_RENT_GENERATE);
        canCreate = sessionManager.hasPermission(PermissionConstants.BILL_BILL_CREATE);
        canUpdate = sessionManager.hasPermission(PermissionConstants.BILL_BILL_UPDATE);
        canVoid = sessionManager.hasPermission(PermissionConstants.BILL_STATUS_UPDATE);
        canPay = sessionManager.hasPermission(PermissionConstants.BILL_PAYMENT_CREATE);

        viewModel = new ViewModelProvider(this).get(BillsViewModel.class);
        setupTabsAndActions();
        setupFilters();
        observeViewModel();
        viewModel.loadOnce();
    }

    private void setupTabsAndActions() {
        Context ctx = requireContext();

        billAdapter = new BillAdapter(new BillAdapter.Listener() {
            @Override
            public void onTogglePayments(@NonNull BillDto bill) {
                expandedBillId = bill.getId().equals(expandedBillId) ? null : bill.getId();
                billAdapter.setExpandedId(expandedBillId);
            }

            @Override
            public void onRecordPayment(@NonNull BillDto bill) {
                openPaymentSheet(bill);
            }

            @Override
            public void onEdit(@NonNull BillDto bill) {
                openEditSheet(bill);
            }

            @Override
            public void onVoid(@NonNull BillDto bill) {
                viewModel.voidBill(bill.getId());
            }
        }, canUpdate, canVoid, canPay);
        binding.recyclerBills.setLayoutManager(new LinearLayoutManager(ctx));
        binding.recyclerBills.setAdapter(billAdapter);

        rentalAdapter = new RentalAdapter(this::openCreateSheet, canCreate);
        binding.recyclerRentals.setLayoutManager(new LinearLayoutManager(ctx));
        binding.recyclerRentals.setAdapter(rentalAdapter);

        binding.actionsRow.setVisibility(canGenerate || canCreate ? View.VISIBLE : View.GONE);
        if (canGenerate) {
            binding.slotGenerate.addView(UiKit.createButton(ctx, getString(R.string.bills_btn_generate),
                    UiKit.ButtonStyle.PRIMARY, v -> openGenerateSheet()));
        } else {
            binding.slotGenerate.setVisibility(View.GONE);
        }
        if (canCreate) {
            binding.slotAdd.addView(UiKit.createButton(ctx, getString(R.string.bills_btn_add),
                    UiKit.ButtonStyle.OUTLINE, v -> openCreateSheet(null)));
        } else {
            binding.slotAdd.setVisibility(View.GONE);
        }

        binding.btnTabRentals.setVisibility(canViewRentals ? View.VISIBLE : View.GONE);
        binding.btnTabBills.setOnClickListener(v -> selectTab(false));
        binding.btnTabRentals.setOnClickListener(v -> selectTab(true));
        selectTab(false);
    }

    private void selectTab(boolean rentals) {
        showRentals = rentals;
        UiKit.markSelected(rentals ? binding.btnTabRentals : binding.btnTabBills,
                binding.btnTabBills, binding.btnTabRentals);
        renderPanels();
    }

    private void setupFilters() {
        Context ctx = requireContext();
        binding.tilFilterMonth.setText(viewModel.getBillingMonth());
        binding.tilFilterMonth.setOnInputFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) applyFilters();
        });
        binding.tilFilterMonth.setImeOptions(EditorInfo.IME_ACTION_DONE);
        binding.tilFilterMonth.setOnEditorActionListener((v, actionId, event) -> {
            v.clearFocus();
            return true;
        });

        statusLabels = Arrays.asList(
                getString(R.string.bills_all_statuses),
                getString(R.string.bills_status_unpaid),
                getString(R.string.bills_status_partial),
                getString(R.string.bills_status_paid),
                getString(R.string.bills_status_void));
        binding.tilFilterStatus.setDropdownItems(statusLabels.toArray(new String[0]));
        binding.tilFilterStatus.setText(statusLabels.get(0));
        binding.tilFilterStatus.setOnDropdownItemClick((parent, view, position, id) -> applyFilters());

        kindLabels = new ArrayList<>();
        kindLabels.add(getString(R.string.bills_all_kinds));
        for (String kind : KIND_VALUES.subList(1, KIND_VALUES.size())) {
            kindLabels.add(BillFormat.kindLabel(ctx, kind));
        }
        binding.tilFilterKind.setDropdownItems(kindLabels.toArray(new String[0]));
        binding.tilFilterKind.setText(kindLabels.get(0));
        binding.tilFilterKind.setOnDropdownItemClick((parent, view, position, id) -> applyFilters());

        buildingIds.add(null);
        buildingLabels.add(getString(R.string.bills_all_buildings));
        binding.tilFilterBuilding.setDropdownItems(buildingLabels.toArray(new String[0]));
        binding.tilFilterBuilding.setText(buildingLabels.get(0));
        binding.tilFilterBuilding.setOnDropdownItemClick((parent, view, position, id) -> applyFilters());
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.progressBills.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE);
            updateEmptyStates();
        });
        viewModel.getSummary().observe(getViewLifecycleOwner(), summary -> {
            renderSummary(summary);
            refreshBuildingOptions();
        });
        viewModel.getBills().observe(getViewLifecycleOwner(), bills -> {
            billAdapter.submit(bills, expandedBillId);
            updateEmptyStates();
        });
        viewModel.getRentals().observe(getViewLifecycleOwner(), rentals -> {
            rentalAdapter.submit(rentals);
            binding.btnTabRentals.setText(getString(R.string.bills_tab_rentals, rentals.size()));
            refreshBuildingOptions();
            updateEmptyStates();
        });
        viewModel.getFeedback().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            binding.tvBillsError.setVisibility(View.GONE);
            binding.tvBillsFeedback.setText(message);
            binding.tvBillsFeedback.setVisibility(View.VISIBLE);
            binding.tilFilterMonth.setText(viewModel.getBillingMonth());
        });
        viewModel.getError().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            if (activeSheet != null) {
                activeSheet.setBusy(false);
                activeSheet.error(null, message);
                return;
            }
            binding.tvBillsFeedback.setVisibility(View.GONE);
            binding.tvBillsError.setText(message);
            binding.tvBillsError.setVisibility(View.VISIBLE);
        });
        viewModel.getActionDone().observe(getViewLifecycleOwner(), event -> {
            if (event != null && event.getContentIfNotHandled() != null) dismissActiveSheet();
        });
    }

    private void applyFilters() {
        String month = binding.tilFilterMonth.getTrimmedText();
        if (!BillFormat.MONTH.matcher(month).matches()) {
            binding.tilFilterMonth.setErrorMessage(getString(R.string.bills_err_month));
            return;
        }
        binding.tilFilterMonth.clearError();
        viewModel.setFilters(
                month,
                valueAt(binding.tilFilterBuilding.getTrimmedText(), buildingLabels, buildingIds),
                valueAt(binding.tilFilterStatus.getTrimmedText(), statusLabels, STATUS_VALUES),
                valueAt(binding.tilFilterKind.getTrimmedText(), kindLabels, KIND_VALUES));
    }

    private void refreshBuildingOptions() {
        Set<String> seen = new HashSet<>();
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ids.add(null);
        labels.add(getString(R.string.bills_all_buildings));

        BillsSummaryDto summary = viewModel.getSummary().getValue();
        if (summary != null) {
            for (BillsSummaryDto.PropertyTotals property : summary.getProperties()) {
                if (seen.add(property.getPropertyId())) {
                    ids.add(property.getPropertyId());
                    labels.add(property.getTitle());
                }
            }
        }
        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) {
            for (BillRentalDto rental : rentals) {
                if (rental.getProperty() != null && seen.add(rental.getPropertyId())) {
                    ids.add(rental.getPropertyId());
                    labels.add(rental.getProperty().getTitle());
                }
            }
        }

        buildingIds.clear();
        buildingIds.addAll(ids);
        buildingLabels.clear();
        buildingLabels.addAll(labels);
        binding.tilFilterBuilding.setDropdownItems(labels.toArray(new String[0]));
        if (!labels.contains(binding.tilFilterBuilding.getTrimmedText())) {
            binding.tilFilterBuilding.setText(labels.get(0));
        }
    }

    private void renderSummary(@Nullable BillsSummaryDto summary) {
        boolean visible = summary != null && sessionManager.hasPermission(PermissionConstants.BILL_SUMMARY_VIEW);
        binding.sectionSummary.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) return;

        Context ctx = requireContext();
        BillsSummaryDto.Totals totals = summary.getTotals();
        binding.tvSumBilled.setText(DateTimeUtils.formatCurrencyBdt(totals.getBilled()));
        binding.tvSumCollected.setText(DateTimeUtils.formatCurrencyBdt(totals.getCollected()));
        binding.tvSumOutstanding.setText(DateTimeUtils.formatCurrencyBdt(totals.getOutstanding()));
        binding.tvSumOverdue.setText(String.valueOf(totals.getOverdueCount()));
        binding.tvSumBuildingHeader.setText(getString(R.string.bills_sum_building_header, summary.getBillingMonth()));

        binding.summaryBuildings.removeAllViews();
        for (BillsSummaryDto.PropertyTotals property : summary.getProperties()) {
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_tile);
            int pad = UiKit.dp(ctx, 14);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = UiKit.dp(ctx, 8);
            binding.summaryBuildings.addView(card, params);

            TextView title = new TextView(ctx);
            title.setText(property.getTitle());
            TextViewCompat.setTextAppearance(title, R.style.ToLetTextSectionLabel);
            card.addView(title);

            TextView figures = new TextView(ctx);
            figures.setText(getString(R.string.bills_sum_row,
                    DateTimeUtils.formatCurrencyBdt(property.getBilled()),
                    DateTimeUtils.formatCurrencyBdt(property.getCollected()),
                    DateTimeUtils.formatCurrencyBdt(property.getOutstanding()),
                    property.getOverdueCount()));
            TextViewCompat.setTextAppearance(figures, R.style.ToLetTextCaption);
            card.addView(figures);
        }
    }

    private void updateEmptyStates() {
        if (binding == null) return;
        boolean loadingNow = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        List<BillDto> bills = viewModel.getBills().getValue();
        boolean noBills = bills == null || bills.isEmpty();
        binding.layoutBillsEmpty.setVisibility(!loadingNow && noBills ? View.VISIBLE : View.GONE);
        binding.tvBillsEmptyBody.setText(getString(R.string.bills_empty_body, viewModel.getBillingMonth()));

        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        boolean noRentals = rentals == null || rentals.isEmpty();
        binding.layoutRentalsEmpty.setVisibility(!loadingNow && noRentals ? View.VISIBLE : View.GONE);
    }

    private void renderPanels() {
        binding.panelBills.setVisibility(showRentals ? View.GONE : View.VISIBLE);
        binding.panelRentals.setVisibility(showRentals ? View.VISIBLE : View.GONE);
    }

    // ----- Sheets -----

    private void openGenerateSheet() {
        String month = BillFormat.currentBillingMonth();
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.bills_gen_title), null)
                .text("month", getString(R.string.bills_gen_month), month, null, InputType.TYPE_CLASS_TEXT)
                .date("due", getString(R.string.bills_due_date), BillFormat.defaultDueDate(month))
                .dropdown("building", getString(R.string.bills_gen_building),
                        new ArrayList<>(buildingLabels), new ArrayList<>(buildingIds), 0)
                .submit(getString(R.string.bills_gen_submit), this::submitGenerate);
        showSheet(sheet);
    }

    private void submitGenerate(@NonNull FormSheet sheet) {
        sheet.clearErrors();
        String month = sheet.text("month");
        String due = sheet.text("due");
        boolean valid = true;
        if (!BillFormat.MONTH.matcher(month).matches()) {
            sheet.error("month", getString(R.string.bills_err_month));
            valid = false;
        }
        if (!BillFormat.DATE.matcher(due).matches()) {
            sheet.error("due", getString(R.string.bills_err_due));
            valid = false;
        }
        if (!valid) return;
        sheet.setBusy(true);
        viewModel.generateRent(month, due, sheet.choice("building"));
    }

    /** Opens with the rental preselected when launched from a rental card. */
    private void openCreateSheet(@Nullable BillRentalDto preselected) {
        Context ctx = requireContext();
        List<String> rentalLabels = new ArrayList<>();
        List<String> rentalIds = new ArrayList<>();
        rentalLabels.add(getString(R.string.bills_add_rental_pick));
        rentalIds.add(null);
        int selected = 0;
        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) {
            for (BillRentalDto rental : rentals) {
                if (preselected != null && rental.getBookingId().equals(preselected.getBookingId())) {
                    selected = rentalLabels.size();
                }
                rentalLabels.add(rentalLabel(ctx, rental));
                rentalIds.add(rental.getBookingId());
            }
        }

        List<String> utilityKindLabels = new ArrayList<>();
        for (String kind : UTILITY_KIND_VALUES) {
            utilityKindLabels.add(BillFormat.kindLabel(ctx, kind));
        }

        String month = BillFormat.currentBillingMonth();
        FormSheet sheet = new FormSheet(ctx, getString(R.string.bills_add_title), null)
                .dropdown("rental", getString(R.string.bills_add_rental), rentalLabels, rentalIds, selected)
                .dropdown("kind", getString(R.string.bills_add_kind), utilityKindLabels,
                        new ArrayList<>(UTILITY_KIND_VALUES), 0)
                .text("title", getString(R.string.bills_add_label), null,
                        getString(R.string.bills_add_label_hint), InputType.TYPE_CLASS_TEXT)
                .text("amount", getString(R.string.bills_add_amount), null,
                        getString(R.string.bills_add_amount_hint),
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .text("month", getString(R.string.bills_add_month), month, "YYYY-MM", InputType.TYPE_CLASS_TEXT)
                .date("due", getString(R.string.bills_due_date), BillFormat.defaultDueDate(month))
                .submit(getString(R.string.bills_add_submit), this::submitCreate);
        showSheet(sheet);
    }

    private void submitCreate(@NonNull FormSheet sheet) {
        sheet.clearErrors();
        String bookingId = sheet.choice("rental");
        String kind = sheet.choice("kind");
        String title = sheet.text("title");
        double amount = parseAmount(sheet.text("amount"));
        String month = sheet.text("month");
        String due = sheet.text("due");
        boolean valid = true;
        if (bookingId == null) {
            sheet.error("rental", getString(R.string.bills_err_rental));
            valid = false;
        }
        if (title.isEmpty() || title.length() > 120) {
            sheet.error("title", getString(R.string.bills_err_label));
            valid = false;
        }
        if (Double.isNaN(amount) || amount <= 0) {
            sheet.error("amount", getString(R.string.bills_err_amount));
            valid = false;
        }
        if (!BillFormat.MONTH.matcher(month).matches()) {
            sheet.error("month", getString(R.string.bills_err_month));
            valid = false;
        }
        if (!BillFormat.DATE.matcher(due).matches()) {
            sheet.error("due", getString(R.string.bills_err_due));
            valid = false;
        }
        if (!valid) return;
        sheet.setBusy(true);
        viewModel.createBill(bookingId, kind, title, amount, month, due);
    }

    /** Only fields that changed are sent, as on the website. */
    private void openEditSheet(@NonNull BillDto bill) {
        FormSheet sheet = new FormSheet(requireContext(),
                getString(R.string.bills_edit_title, bill.getTitle()), null)
                .text("title", getString(R.string.bills_edit_label), bill.getTitle(), null,
                        InputType.TYPE_CLASS_TEXT)
                .text("amount", getString(R.string.bills_add_amount),
                        String.format(Locale.US, "%.2f", bill.getAmount()), null,
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .date("due", getString(R.string.bills_due_date), BillFormat.datePart(bill.getDueDate()))
                .submit(getString(R.string.bills_edit_submit), sheetRef -> submitEdit(sheetRef, bill));
        showSheet(sheet);
    }

    private void submitEdit(@NonNull FormSheet sheet, @NonNull BillDto bill) {
        sheet.clearErrors();
        String title = sheet.text("title");
        String amountText = sheet.text("amount");
        String due = sheet.text("due");
        boolean valid = true;
        String newTitle = null;
        Double newAmount = null;
        String newDue = null;

        if (!title.equals(bill.getTitle())) {
            if (title.isEmpty() || title.length() > 120) {
                sheet.error("title", getString(R.string.bills_err_label));
                valid = false;
            } else {
                newTitle = title;
            }
        }
        if (!amountText.isEmpty()) {
            double amount = parseAmount(amountText);
            if (Double.isNaN(amount) || amount <= 0) {
                sheet.error("amount", getString(R.string.bills_err_amount));
                valid = false;
            } else if (amount != bill.getAmount()) {
                newAmount = amount;
            }
        }
        if (!due.equals(BillFormat.datePart(bill.getDueDate()))) {
            if (!BillFormat.DATE.matcher(due).matches()) {
                sheet.error("due", getString(R.string.bills_err_due));
                valid = false;
            } else {
                newDue = due;
            }
        }
        if (!valid) return;
        if (newTitle == null && newAmount == null && newDue == null) {
            sheet.dismiss();
            return;
        }
        sheet.setBusy(true);
        viewModel.updateBill(bill.getId(), newTitle, newAmount, newDue);
    }

    private void openPaymentSheet(@NonNull BillDto bill) {
        Context ctx = requireContext();
        List<String> methodLabels = Arrays.asList(
                getString(R.string.bills_method_cash),
                getString(R.string.bills_method_bank),
                getString(R.string.bills_method_wallet),
                getString(R.string.bills_method_other));
        FormSheet sheet = new FormSheet(ctx,
                getString(R.string.bills_pay_title, bill.getTitle()),
                getString(R.string.bills_pay_balance, DateTimeUtils.formatCurrencyBdt(bill.getBalance())))
                .text("amount", getString(R.string.bills_pay_amount), null, null,
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .dropdown("method", getString(R.string.bills_pay_method), methodLabels, METHOD_VALUES, 0)
                .text("note", getString(R.string.bills_pay_note), null,
                        getString(R.string.bills_pay_note_hint), InputType.TYPE_CLASS_TEXT)
                .submit(getString(R.string.bills_pay_submit), sheetRef -> submitPayment(sheetRef, bill));
        showSheet(sheet);
    }

    private void submitPayment(@NonNull FormSheet sheet, @NonNull BillDto bill) {
        sheet.clearErrors();
        double amount = parseAmount(sheet.text("amount"));
        if (Double.isNaN(amount) || amount < 0.01) {
            sheet.error("amount", getString(R.string.bills_err_pay_amount));
            return;
        }
        sheet.setBusy(true);
        viewModel.recordPayment(bill.getId(), amount, sheet.choice("method"), sheet.text("note"));
    }

    private void showSheet(@NonNull FormSheet sheet) {
        sheet.onDismissed(() -> {
            if (activeSheet == sheet) activeSheet = null;
        });
        activeSheet = sheet;
        sheet.show();
    }

    private void dismissActiveSheet() {
        if (activeSheet != null) {
            activeSheet.dismiss();
            activeSheet = null;
        }
    }

    // ----- Helpers -----

    private static String rentalLabel(@NonNull Context ctx, @NonNull BillRentalDto rental) {
        String property = rental.getProperty() != null ? rental.getProperty().getTitle() : "";
        String flat = rental.getFlat() != null ? rental.getFlat().getFlatNumber() : "";
        String tenant = rental.getTenant() != null
                ? rental.getTenant().getFirstName() + " " + rental.getTenant().getLastName()
                : "";
        return ctx.getString(R.string.bills_rental_title, property, flat) + " · " + tenant;
    }

    private static double parseAmount(@NonNull String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Maps a dropdown's shown label back to its value; unknown labels map to null (no filter). */
    @Nullable
    private static String valueAt(@NonNull String label, @NonNull List<String> labels, @NonNull List<String> values) {
        int index = labels.indexOf(label);
        return index >= 0 && index < values.size() ? values.get(index) : null;
    }

    @Override
    public void onDestroyView() {
        if (activeSheet != null) {
            activeSheet.dismiss();
            activeSheet = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
