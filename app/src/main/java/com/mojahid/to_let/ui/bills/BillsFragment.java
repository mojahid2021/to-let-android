package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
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
import com.mojahid.to_let.data.remote.dto.MeterReadingDto;
import com.mojahid.to_let.databinding.FragmentBillsBinding;
import com.mojahid.to_let.databinding.ViewBillsHeroBinding;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.FileOpener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bills & payments screen (website /dashboard/bills): hero summary, filters, bill ledger, and active rentals. */
public class BillsFragment extends Fragment {

    private static final List<String> STATUS_VALUES = Arrays.asList(null, "UNPAID", "PARTIALLY_PAID", "PAID", "VOID");
    private static final List<String> KIND_VALUES = Arrays.asList(
            null, "RENT", "ELECTRICITY", "GAS", "WATER", "SERVICE_CHARGE", "INTERNET", "OTHER");
    private static final List<String> UTILITY_KIND_VALUES = Arrays.asList(
            "ELECTRICITY", "GAS", "WATER", "SERVICE_CHARGE", "INTERNET", "OTHER");
    private static final List<String> METHOD_VALUES = Arrays.asList("CASH", "BANK_TRANSFER", "MOBILE_WALLET", "OTHER");
    private static final List<String> METER_KIND_VALUES = Arrays.asList("ELECTRICITY", "GAS", "WATER");
    private static final String ARG_MINE = "arg_mine";

    private FragmentBillsBinding binding;
    private BillsViewModel viewModel;
    private SessionManager sessionManager;
    private BillAdapter billAdapter;
    private RentalAdapter rentalAdapter;
    private FormSheet activeSheet;
    private String expandedBillId;
    private boolean showRentals;
    private boolean canViewSummary;
    private boolean canViewRentals;
    private boolean canGenerate;
    private boolean canCreate;
    private boolean canUpdate;
    private boolean canVoid;
    private boolean canPay;
    private boolean canReverse;
    private boolean canInvoice;
    private boolean canReceipt;
    private boolean canExport;
    private boolean mine;

    private final List<String> buildingIds = new ArrayList<>();
    private final List<String> buildingLabels = new ArrayList<>();
    private List<String> statusLabels;
    private List<String> kindLabels;
    private final List<TextView> statusChips = new ArrayList<>();

    public static BillsFragment newInstance() {
        return new BillsFragment();
    }

    /** The tenant's own bills (bill.my-bills.view). */
    public static BillsFragment newMine() {
        BillsFragment fragment = new BillsFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_MINE, true);
        fragment.setArguments(args);
        return fragment;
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

        mine = getArguments() != null && getArguments().getBoolean(ARG_MINE);
        boolean hasAccess = mine ? sessionManager.hasPermission(PermissionConstants.BILL_MY_BILLS_VIEW)
                : sessionManager.hasAnyPermission(
                PermissionConstants.BILL_BILL_VIEW,
                PermissionConstants.BILL_SUMMARY_VIEW,
                PermissionConstants.BILL_RENTAL_VIEW,
                PermissionConstants.BILL_RENT_GENERATE,
                PermissionConstants.BILL_BILL_CREATE,
                PermissionConstants.BILL_BILL_UPDATE,
                PermissionConstants.BILL_STATUS_UPDATE,
                PermissionConstants.BILL_PAYMENT_CREATE);
        if (!hasAccess) {
            binding.swipeRefresh.setEnabled(false);
            binding.layoutNoPermission.setVisibility(View.VISIBLE);
            binding.layoutBillsContent.setVisibility(View.GONE);
            return;
        }

        canViewSummary = !mine && sessionManager.hasPermission(PermissionConstants.BILL_SUMMARY_VIEW);
        canViewRentals = !mine && sessionManager.hasPermission(PermissionConstants.BILL_RENTAL_VIEW);
        canGenerate = !mine && sessionManager.hasPermission(PermissionConstants.BILL_RENT_GENERATE);
        canCreate = !mine && sessionManager.hasPermission(PermissionConstants.BILL_BILL_CREATE);
        canUpdate = !mine && sessionManager.hasPermission(PermissionConstants.BILL_BILL_UPDATE);
        canVoid = !mine && sessionManager.hasPermission(PermissionConstants.BILL_STATUS_UPDATE);
        canPay = !mine && sessionManager.hasPermission(PermissionConstants.BILL_PAYMENT_CREATE);
        canReverse = !mine && sessionManager.hasPermission(PermissionConstants.BILL_PAYMENT_REVERSE);
        canInvoice = sessionManager.hasPermission(PermissionConstants.BILL_INVOICE_VIEW);
        canReceipt = sessionManager.hasPermission(PermissionConstants.BILL_RECEIPT_VIEW);
        canExport = !mine && sessionManager.hasPermission(PermissionConstants.BILL_EXPORT_VIEW);

        viewModel = new ViewModelProvider(this).get(BillsViewModel.class);
        viewModel.setMine(mine);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary, R.color.cta_mint);
        binding.swipeRefresh.setOnRefreshListener(() -> {
            binding.alertBanner.hide();
            viewModel.load();
        });

        setupTabsAndActions();
        setupTools();
        setupFilterControls();
        observeViewModel();
        viewModel.loadOnce();
    }

    private void setupTabsAndActions() {
        Context ctx = requireContext();

        billAdapter = new BillAdapter(new BillAdapter.Listener() {
            @Override
            public void onTogglePayments(@NonNull BillDto bill) {
                expandedBillId = bill.getId() != null && bill.getId().equals(expandedBillId) ? null : bill.getId();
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
                confirmVoidBill(bill);
            }

            @Override
            public void onInvoice(@NonNull BillDto bill) {
                viewModel.downloadInvoice(bill.getBookingId(), bill.getBillingMonth());
            }

            @Override
            public void onPayment(@NonNull BillDto bill, @NonNull BillDto.Payment payment) {
                openPaymentActions(bill, payment);
            }
        }, canUpdate, canVoid, canPay, canInvoice, canReceipt, canReverse);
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

        binding.toggleTabs.setVisibility(canViewRentals ? View.VISIBLE : View.GONE);
        UiKit.attachPressScale(binding.btnTabBills);
        UiKit.attachPressScale(binding.btnTabRentals);
        binding.btnTabBills.setOnClickListener(v -> selectTab(false));
        binding.btnTabRentals.setOnClickListener(v -> selectTab(true));
        selectTab(false);
    }

    private void setupTools() {
        if (sessionManager.hasPermission(PermissionConstants.BILL_METER_READING_CREATE) && !mine) {
            addToolChip(R.drawable.ic_edit, getString(R.string.bills_tool_reading),
                    v -> openMeterReadingSheet());
        }
        if (sessionManager.hasPermission(PermissionConstants.BILL_METER_READING_VIEW) && !mine) {
            addToolChip(R.drawable.ic_list_view, getString(R.string.bills_tool_readings),
                    v -> openReadingsSheet());
        }
        if (sessionManager.hasPermission(PermissionConstants.BILL_METER_BILL_CREATE) && !mine) {
            addToolChip(R.drawable.ic_document_check, getString(R.string.bills_tool_meter_bill),
                    v -> openMeterBillSheet());
        }
        if (canExport) {
            addToolChip(R.drawable.ic_document, getString(R.string.bills_tool_export), v -> {
                String month = viewModel.getBillingMonth();
                if (month != null) viewModel.exportBills(month);
            });
        }
        binding.toolsRow.setVisibility(binding.toolsContainer.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void addToolChip(@DrawableRes int iconRes, @NonNull String label, @NonNull View.OnClickListener onClick) {
        Context ctx = requireContext();
        LinearLayout chip = new LinearLayout(ctx);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(R.drawable.bg_bill_chip_outlined);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 8), UiKit.dp(ctx, 14), UiKit.dp(ctx, 8));
        chip.setOnClickListener(onClick);
        UiKit.attachPressScale(chip);

        ImageView iv = new ImageView(ctx);
        iv.setImageResource(iconRes);
        iv.setColorFilter(ContextCompat.getColor(ctx, R.color.brand_primary));
        iv.setContentDescription(null);
        chip.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(ctx, 15), UiKit.dp(ctx, 15)));

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setTextSize(12.5f);
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvLp.setMarginStart(UiKit.dp(ctx, 6));
        chip.addView(tv, tvLp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(UiKit.dp(ctx, 8));
        binding.toolsContainer.addView(chip, lp);
    }

    private void selectTab(boolean rentals) {
        showRentals = rentals;
        styleSegment(binding.btnTabBills, !rentals);
        styleSegment(binding.btnTabRentals, rentals);
        renderPanels();
    }

    private void styleSegment(@NonNull TextView tab, boolean selected) {
        Context ctx = requireContext();
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_seg_selected);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        } else {
            tab.setBackgroundResource(0);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        }
    }

    private void setupFilterControls() {
        Context ctx = requireContext();
        statusLabels = Arrays.asList(
                getString(R.string.bills_all_statuses),
                getString(R.string.bills_status_unpaid),
                getString(R.string.bills_status_partial),
                getString(R.string.bills_status_paid),
                getString(R.string.bills_status_void));

        kindLabels = new ArrayList<>();
        kindLabels.add(getString(R.string.bills_all_kinds));
        for (String kind : KIND_VALUES.subList(1, KIND_VALUES.size())) {
            kindLabels.add(BillFormat.kindLabel(ctx, kind));
        }

        buildingIds.add(null);
        buildingLabels.add(getString(R.string.bills_all_buildings));

        UiKit.attachPressScale(binding.btnMonthPrev);
        UiKit.attachPressScale(binding.btnMonthNext);
        UiKit.attachPressScale(binding.btnMonthPicker);
        UiKit.attachPressScale(binding.btnOpenFilters);

        binding.btnMonthPrev.setOnClickListener(v -> shiftMonth(-1));
        binding.btnMonthNext.setOnClickListener(v -> shiftMonth(1));
        binding.btnMonthPicker.setOnClickListener(v -> openMonthPickerSheet());
        binding.btnOpenFilters.setOnClickListener(v -> openFiltersSheet());

        // 1-tap horizontal Status chips
        binding.statusChipsContainer.removeAllViews();
        statusChips.clear();
        for (int i = 0; i < statusLabels.size(); i++) {
            final String targetStatus = STATUS_VALUES.get(i);
            TextView chip = UiKit.createChip(ctx, statusLabels.get(i), v -> {
                viewModel.setFilters(
                        viewModel.getBillingMonth(),
                        viewModel.getPropertyId(),
                        targetStatus,
                        viewModel.getKind()
                );
                syncFilterUi();
            });
            statusChips.add(chip);
            binding.statusChipsContainer.addView(chip);
        }

        syncFilterUi();
    }

    private void shiftMonth(int delta) {
        String shifted = BillFormat.shiftMonth(viewModel.getBillingMonth(), delta);
        viewModel.setFilters(shifted, viewModel.getPropertyId(), viewModel.getStatus(), viewModel.getKind());
        syncFilterUi();
    }

    private void syncFilterUi() {
        if (binding == null) return;
        Context ctx = requireContext();

        String month = viewModel.getBillingMonth();
        binding.tvMonthLabel.setText(month != null
                ? BillFormat.formatMonthDisplay(month)
                : getString(R.string.bills_month_all));

        // Status chips selection
        String activeStatus = viewModel.getStatus();
        int activeStatusIdx = Math.max(0, STATUS_VALUES.indexOf(activeStatus));
        for (int i = 0; i < statusChips.size(); i++) {
            UiKit.setChipSelected(statusChips.get(i), i == activeStatusIdx);
        }

        // Filters button badge (count active building + kind, or month if "All months")
        int activeExtra = 0;
        if (!mine && viewModel.getPropertyId() != null) activeExtra++;
        if (!mine && viewModel.getKind() != null) activeExtra++;
        if (mine && viewModel.getBillingMonth() == null) activeExtra++;

        if (activeExtra > 0) {
            binding.tvFilterBtn.setText(getString(R.string.bills_filter_btn_active, activeExtra));
            binding.btnOpenFilters.setBackgroundResource(R.drawable.bg_chip_selected);
            int onPrimary = ContextCompat.getColor(ctx, R.color.brand_on_primary);
            binding.tvFilterBtn.setTextColor(onPrimary);
            binding.ivFilterIcon.setColorFilter(onPrimary);
        } else {
            binding.tvFilterBtn.setText(R.string.bills_filter_btn);
            binding.btnOpenFilters.setBackgroundResource(R.drawable.bg_bill_chip_outlined);
            int primary = ContextCompat.getColor(ctx, R.color.text_primary);
            binding.tvFilterBtn.setTextColor(primary);
            binding.ivFilterIcon.setColorFilter(primary);
        }

        // Active building / kind strip
        binding.activeFiltersContainer.removeAllViews();
        if (!mine && viewModel.getPropertyId() != null) {
            int idx = buildingIds.indexOf(viewModel.getPropertyId());
            String bLabel = idx >= 0 ? buildingLabels.get(idx) : getString(R.string.bills_filter_building);
            addRemovableFilterChip(bLabel, v -> {
                viewModel.setFilters(viewModel.getBillingMonth(), null, viewModel.getStatus(), viewModel.getKind());
                syncFilterUi();
            });
        }
        if (!mine && viewModel.getKind() != null) {
            addRemovableFilterChip(BillFormat.kindLabel(ctx, viewModel.getKind()), v -> {
                viewModel.setFilters(viewModel.getBillingMonth(), viewModel.getPropertyId(), viewModel.getStatus(), null);
                syncFilterUi();
            });
        }
        if (binding.activeFiltersContainer.getChildCount() > 0) {
            addClearAllChip();
            binding.activeFiltersRow.setVisibility(View.VISIBLE);
        } else {
            binding.activeFiltersRow.setVisibility(View.GONE);
        }
    }

    private void addRemovableFilterChip(@NonNull String label, @NonNull View.OnClickListener onRemove) {
        Context ctx = requireContext();
        LinearLayout chip = new LinearLayout(ctx);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(R.drawable.bg_pill_blue);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 5), UiKit.dp(ctx, 8), UiKit.dp(ctx, 5));
        chip.setOnClickListener(onRemove);
        UiKit.attachPressScale(chip);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.status_info));
        tv.setTextSize(12f);
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        chip.addView(tv);

        ImageView close = new ImageView(ctx);
        close.setImageResource(R.drawable.ic_close);
        close.setColorFilter(ContextCompat.getColor(ctx, R.color.status_info));
        close.setContentDescription(null);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                UiKit.dp(ctx, 13), UiKit.dp(ctx, 13));
        closeLp.setMarginStart(UiKit.dp(ctx, 5));
        chip.addView(close, closeLp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(UiKit.dp(ctx, 8));
        binding.activeFiltersContainer.addView(chip, lp);
    }

    private void addClearAllChip() {
        Context ctx = requireContext();
        TextView clear = new TextView(ctx);
        clear.setText(R.string.bills_filter_clear);
        clear.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        clear.setTextSize(12f);
        clear.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        clear.setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 5), UiKit.dp(ctx, 8), UiKit.dp(ctx, 5));
        clear.setClickable(true);
        clear.setFocusable(true);
        clear.setOnClickListener(v -> {
            viewModel.setFilters(BillFormat.currentBillingMonth(), null, null, null);
            syncFilterUi();
        });
        binding.activeFiltersContainer.addView(clear);
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progressBills.setVisibility(
                    isLoading && !binding.swipeRefresh.isRefreshing() ? View.VISIBLE : View.GONE);
            if (!isLoading) {
                binding.swipeRefresh.setRefreshing(false);
            }
            updateEmptyStates();
        });

        viewModel.getSummary().observe(getViewLifecycleOwner(), summary -> {
            refreshBuildingOptions();
            renderSummaryAndHero();
            syncFilterUi();
        });

        viewModel.getBills().observe(getViewLifecycleOwner(), bills -> {
            billAdapter.submit(bills, expandedBillId);
            if (bills.isEmpty()) {
                binding.tvBillsListHeader.setVisibility(View.GONE);
            } else {
                binding.tvBillsListHeader.setVisibility(View.VISIBLE);
                binding.tvBillsListHeader.setText(getString(R.string.bills_list_header, bills.size()));
            }
            renderSummaryAndHero();
            updateEmptyStates();
        });

        viewModel.getRentals().observe(getViewLifecycleOwner(), rentals -> {
            rentalAdapter.submit(rentals);
            binding.btnTabRentals.setText(getString(R.string.bills_tab_rentals, rentals.size()));
            refreshBuildingOptions();
            syncFilterUi();
            updateEmptyStates();
        });

        viewModel.getFeedback().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            binding.alertBanner.showSuccess(message);
            syncFilterUi();
        });

        viewModel.getError().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            if (activeSheet != null) {
                activeSheet.setBusy(false);
                activeSheet.error(null, message);
                return;
            }
            binding.alertBanner.showError(message);
        });

        viewModel.getFile().observe(getViewLifecycleOwner(), event -> {
            FileOpener.Downloaded file = event != null ? event.getContentIfNotHandled() : null;
            if (file == null) return;
            try {
                FileOpener.open(requireContext(), file);
            } catch (IOException | RuntimeException e) {
                binding.alertBanner.showError(getString(R.string.bills_err_generic));
            }
        });

        viewModel.getReadings().observe(getViewLifecycleOwner(), event -> {
            List<MeterReadingDto> list = event != null ? event.getContentIfNotHandled() : null;
            if (list == null) return;
            StringBuilder text = new StringBuilder();
            for (MeterReadingDto reading : list) {
                text.append(BillFormat.kindLabel(requireContext(), reading.getKind())).append(": ")
                        .append(reading.getReading()).append(" · ")
                        .append(BillFormat.datePart(reading.getReadingDate())).append('\n');
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.bills_tool_readings)
                    .setMessage(list.isEmpty() ? getString(R.string.bills_readings_empty) : text.toString().trim())
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });

        viewModel.getActionDone().observe(getViewLifecycleOwner(), event -> {
            if (event != null && event.getContentIfNotHandled() != null) dismissActiveSheet();
        });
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
    }

    private void renderSummaryAndHero() {
        if (binding == null) return;
        BillsSummaryDto summary = viewModel.getSummary().getValue();
        List<BillDto> bills = viewModel.getBills().getValue();

        ViewBillsHeroBinding hb = binding.heroCard;
        UiKit.attachPressScale(hb.btnHeroAction);
        UiKit.attachPressScale(hb.btnHeroCallout);

        if (!mine && canViewSummary && summary != null && summary.getTotals() != null) {
            hb.getRoot().setVisibility(View.VISIBLE);
            BillsSummaryDto.Totals totals = summary.getTotals();
            String monthDisplay = BillFormat.formatMonthDisplay(summary.getBillingMonth());
            hb.tvHeroBadge.setText(getString(R.string.bills_hero_badge_landlord, monthDisplay));

            if (canExport) {
                hb.btnHeroAction.setVisibility(View.VISIBLE);
                hb.tvHeroAction.setText(R.string.bills_tool_export);
                hb.btnHeroAction.setOnClickListener(v -> viewModel.exportBills(summary.getBillingMonth()));
            } else if (canGenerate) {
                hb.btnHeroAction.setVisibility(View.VISIBLE);
                hb.tvHeroAction.setText(R.string.bills_btn_generate);
                hb.btnHeroAction.setOnClickListener(v -> openGenerateSheet());
            } else {
                hb.btnHeroAction.setVisibility(View.GONE);
            }

            double billed = totals.getBilled();
            double collected = totals.getCollected();
            double outstanding = totals.getOutstanding();
            int pct = billed > 0 ? (int) Math.max(0, Math.min(100, Math.round((collected * 100.0) / billed))) : 0;

            hb.tvHeroMetricLabel.setText(R.string.bills_hero_collected_label);
            hb.tvHeroMetricValue.setText(DateTimeUtils.formatCurrencyBdt(collected));
            hb.tvHeroMetricSub.setText(getString(
                    R.string.bills_hero_billed_sub,
                    String.valueOf(pct),
                    DateTimeUtils.formatCurrencyBdt(billed)
            ));
            if (billed > 0) {
                hb.progressHero.setVisibility(View.VISIBLE);
                hb.progressHero.setProgress(pct);
            } else {
                hb.progressHero.setVisibility(View.GONE);
            }

            hb.tvStat1Label.setText(R.string.bills_hero_stat_billed);
            hb.tvStat1Value.setText(DateTimeUtils.formatCurrencyBdt(billed));

            hb.tvStat2Label.setText(R.string.bills_hero_stat_outstanding);
            hb.tvStat2Value.setText(DateTimeUtils.formatCurrencyBdt(outstanding));

            hb.tvStat3Label.setText(R.string.bills_hero_stat_overdue);
            hb.tvStat3Value.setText(getString(R.string.bills_hero_overdue_val, totals.getOverdueCount()));

            if (totals.getOverdueCount() > 0) {
                hb.btnHeroCallout.setVisibility(View.VISIBLE);
                hb.tvHeroCallout.setText(getString(R.string.bills_hero_callout_overdue, totals.getOverdueCount()));
                hb.btnHeroCallout.setOnClickListener(v -> filterToUnpaid());
            } else if (outstanding > 0) {
                hb.btnHeroCallout.setVisibility(View.VISIBLE);
                hb.tvHeroCallout.setText(getString(
                        R.string.bills_hero_callout_unpaid,
                        DateTimeUtils.formatCurrencyBdt(outstanding)));
                hb.btnHeroCallout.setOnClickListener(v -> filterToUnpaid());
            } else {
                hb.btnHeroCallout.setVisibility(View.GONE);
            }

            renderBuildingBreakdown(summary);
            return;
        }

        // Tenant mode (or landlord without BILL_SUMMARY_VIEW): compute live hero totals from fetched bills
        binding.sectionSummary.setVisibility(View.GONE);
        if (bills == null) {
            hb.getRoot().setVisibility(View.GONE);
            return;
        }

        hb.getRoot().setVisibility(View.VISIBLE);
        String month = viewModel.getBillingMonth();
        String monthLabel = month != null ? BillFormat.formatMonthDisplay(month) : getString(R.string.bills_month_all);
        hb.tvHeroBadge.setText(getString(
                mine ? R.string.bills_hero_badge_tenant : R.string.bills_hero_badge_landlord,
                monthLabel));

        if (mine) {
            hb.btnHeroAction.setVisibility(View.VISIBLE);
            hb.tvHeroAction.setText(month == null ? R.string.bills_month_reset_current : R.string.bills_month_all);
            hb.btnHeroAction.setOnClickListener(v -> {
                String nextMonth = viewModel.getBillingMonth() == null ? BillFormat.currentBillingMonth() : null;
                viewModel.setFilters(nextMonth, null, viewModel.getStatus(), null);
                syncFilterUi();
            });
        } else {
            hb.btnHeroAction.setVisibility(View.GONE);
        }

        double totalBilled = 0;
        double totalPaid = 0;
        double totalDue = 0;
        int openCount = 0;
        int overdueCount = 0;
        for (BillDto b : bills) {
            if ("VOID".equals(b.getStatus())) continue;
            totalBilled += Math.max(0, b.getAmount());
            totalPaid += Math.max(0, b.getPaidAmount());
            if (BillFormat.isOpen(b)) {
                openCount++;
                totalDue += Math.max(0, b.getBalance());
                if (BillFormat.isOverdue(b)) overdueCount++;
            }
        }

        hb.tvHeroMetricLabel.setText(R.string.bills_hero_due_label);
        hb.tvHeroMetricValue.setText(totalDue > 0
                ? DateTimeUtils.formatCurrencyBdt(totalDue)
                : getString(R.string.bills_hero_caught_up));
        hb.tvHeroMetricSub.setText(getString(
                R.string.bills_hero_tenant_sub,
                DateTimeUtils.formatCurrencyBdt(totalPaid),
                DateTimeUtils.formatCurrencyBdt(totalBilled)));

        if (totalBilled > 0) {
            int pct = (int) Math.max(0, Math.min(100, Math.round((totalPaid * 100.0) / totalBilled)));
            hb.progressHero.setVisibility(View.VISIBLE);
            hb.progressHero.setProgress(pct);
        } else {
            hb.progressHero.setVisibility(View.GONE);
        }

        hb.tvStat1Label.setText(R.string.bills_hero_stat_billed);
        hb.tvStat1Value.setText(DateTimeUtils.formatCurrencyBdt(totalBilled));

        hb.tvStat2Label.setText(R.string.bills_hero_stat_paid);
        hb.tvStat2Value.setText(DateTimeUtils.formatCurrencyBdt(totalPaid));

        hb.tvStat3Label.setText(R.string.bills_hero_stat_open);
        hb.tvStat3Value.setText(getString(R.string.bills_hero_overdue_val, openCount));

        if (overdueCount > 0) {
            hb.btnHeroCallout.setVisibility(View.VISIBLE);
            hb.tvHeroCallout.setText(getString(R.string.bills_hero_callout_tenant_overdue, overdueCount));
            hb.btnHeroCallout.setOnClickListener(v -> filterToUnpaid());
        } else if (openCount > 0) {
            hb.btnHeroCallout.setVisibility(View.VISIBLE);
            hb.tvHeroCallout.setText(getString(R.string.bills_hero_callout_tenant_unpaid, openCount));
            hb.btnHeroCallout.setOnClickListener(v -> filterToUnpaid());
        } else {
            hb.btnHeroCallout.setVisibility(View.GONE);
        }
    }

    private void renderBuildingBreakdown(@NonNull BillsSummaryDto summary) {
        List<BillsSummaryDto.PropertyTotals> properties = summary.getProperties();
        if (properties.isEmpty()) {
            binding.sectionSummary.setVisibility(View.GONE);
            return;
        }
        Context ctx = requireContext();
        binding.sectionSummary.setVisibility(View.VISIBLE);
        binding.tvSumBuildingHeader.setText(getString(
                R.string.bills_sum_building_header,
                BillFormat.formatMonthDisplay(summary.getBillingMonth())));

        binding.summaryBuildings.removeAllViews();
        String activePropertyId = viewModel.getPropertyId();

        for (int i = 0; i < properties.size(); i++) {
            BillsSummaryDto.PropertyTotals property = properties.get(i);
            boolean isSelected = property.getPropertyId() != null
                    && property.getPropertyId().equals(activePropertyId);

            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_dashboard_card_outlined);
            int pad = UiKit.dp(ctx, 14);
            card.setPadding(pad, pad, pad, pad);
            card.setClickable(true);
            card.setFocusable(true);
            UiKit.attachPressScale(card);
            card.setOnClickListener(v -> {
                String nextProp = isSelected ? null : property.getPropertyId();
                viewModel.setFilters(viewModel.getBillingMonth(), nextProp, viewModel.getStatus(), viewModel.getKind());
                syncFilterUi();
            });

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView title = new TextView(ctx);
            title.setText(property.getTitle());
            title.setTextSize(14f);
            title.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            double bBilled = property.getBilled();
            int pct = bBilled > 0
                    ? (int) Math.max(0, Math.min(100, Math.round((property.getCollected() * 100.0) / bBilled)))
                    : 0;
            TextView pill = new TextView(ctx);
            pill.setText(isSelected
                    ? getString(R.string.bills_building_filtered_tag)
                    : getString(R.string.bills_building_rate, pct));
            pill.setBackgroundResource(isSelected ? R.drawable.bg_pill_blue : R.drawable.bg_pill_mint);
            pill.setTextColor(ContextCompat.getColor(ctx,
                    isSelected ? R.color.status_info : R.color.status_success_dark));
            pill.setTextSize(11f);
            pill.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            pill.setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 3), UiKit.dp(ctx, 8), UiKit.dp(ctx, 3));
            top.addView(pill);
            card.addView(top);

            if (bBilled > 0) {
                ProgressBar bar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
                bar.setMax(100);
                bar.setProgress(pct);
                bar.setProgressDrawable(ContextCompat.getDrawable(ctx, R.drawable.bg_bill_progress));
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 5));
                barLp.topMargin = UiKit.dp(ctx, 8);
                card.addView(bar, barLp);
            }

            TextView figures = new TextView(ctx);
            figures.setText(getString(R.string.bills_sum_row,
                    DateTimeUtils.formatCurrencyBdt(property.getBilled()),
                    DateTimeUtils.formatCurrencyBdt(property.getCollected()),
                    DateTimeUtils.formatCurrencyBdt(property.getOutstanding()),
                    property.getOverdueCount()));
            TextViewCompat.setTextAppearance(figures, R.style.ToLetTextCaption);
            LinearLayout.LayoutParams figLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            figLp.topMargin = UiKit.dp(ctx, 7);
            card.addView(figures, figLp);

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) cardLp.topMargin = UiKit.dp(ctx, 8);
            binding.summaryBuildings.addView(card, cardLp);
        }
    }

    private void filterToUnpaid() {
        viewModel.setFilters(viewModel.getBillingMonth(), viewModel.getPropertyId(), "UNPAID", viewModel.getKind());
        syncFilterUi();
    }

    private void updateEmptyStates() {
        if (binding == null) return;
        boolean loadingNow = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        List<BillDto> bills = viewModel.getBills().getValue();
        boolean noBills = bills == null || bills.isEmpty();
        binding.layoutBillsEmpty.setVisibility(!loadingNow && noBills ? View.VISIBLE : View.GONE);
        String month = viewModel.getBillingMonth();
        binding.tvBillsEmptyBody.setText(month != null
                ? getString(R.string.bills_empty_body, BillFormat.formatMonthDisplay(month))
                : getString(R.string.bills_empty_body_all));

        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        boolean noRentals = rentals == null || rentals.isEmpty();
        binding.layoutRentalsEmpty.setVisibility(!loadingNow && noRentals ? View.VISIBLE : View.GONE);
    }

    private void renderPanels() {
        binding.panelBills.setVisibility(showRentals ? View.GONE : View.VISIBLE);
        binding.panelRentals.setVisibility(showRentals ? View.VISIBLE : View.GONE);
    }

    // ----- Filter & Action Sheets -----

    private void openMonthPickerSheet() {
        Context ctx = requireContext();
        String current = viewModel.getBillingMonth();
        FormSheet sheet = new FormSheet(ctx, getString(R.string.bills_month_picker_title),
                mine ? getString(R.string.bills_filter_month_hint) : null)
                .text("month", getString(R.string.bills_gen_month),
                        current != null ? current : "", "YYYY-MM", InputType.TYPE_CLASS_TEXT)
                .submit(getString(R.string.bills_filter_apply), s -> {
                    s.clearErrors();
                    String val = s.text("month");
                    if (val.isEmpty() && mine) {
                        viewModel.setFilters(null, null, viewModel.getStatus(), null);
                        syncFilterUi();
                        s.dismiss();
                        return;
                    }
                    if (!BillFormat.MONTH.matcher(val).matches()) {
                        s.error("month", getString(R.string.bills_err_month));
                        return;
                    }
                    viewModel.setFilters(val, viewModel.getPropertyId(), viewModel.getStatus(), viewModel.getKind());
                    syncFilterUi();
                    s.dismiss();
                });
        showSheet(sheet);
    }

    private void openFiltersSheet() {
        Context ctx = requireContext();
        String currentMonth = viewModel.getBillingMonth();
        int statusIdx = Math.max(0, STATUS_VALUES.indexOf(viewModel.getStatus()));
        int buildingIdx = Math.max(0, buildingIds.indexOf(viewModel.getPropertyId()));
        int kindIdx = Math.max(0, KIND_VALUES.indexOf(viewModel.getKind()));

        FormSheet sheet = new FormSheet(ctx, getString(R.string.bills_filter_sheet_title), null)
                .text("month", getString(R.string.bills_filter_month),
                        currentMonth != null ? currentMonth : "",
                        mine ? getString(R.string.bills_filter_month_hint) : "YYYY-MM",
                        InputType.TYPE_CLASS_TEXT)
                .dropdown("status", getString(R.string.bills_filter_status),
                        statusLabels, STATUS_VALUES, statusIdx);

        if (!mine) {
            sheet.dropdown("building", getString(R.string.bills_filter_building),
                    new ArrayList<>(buildingLabels), new ArrayList<>(buildingIds), buildingIdx);
            sheet.dropdown("kind", getString(R.string.bills_filter_kind),
                    new ArrayList<>(kindLabels), new ArrayList<>(KIND_VALUES), kindIdx);
        }

        sheet.submit(getString(R.string.bills_filter_apply), s -> {
            s.clearErrors();
            String monthVal = s.text("month");
            if (monthVal.isEmpty() && mine) {
                monthVal = null;
            } else if (!BillFormat.MONTH.matcher(monthVal).matches()) {
                s.error("month", getString(R.string.bills_err_month));
                return;
            }
            String buildingVal = mine ? null : s.choice("building");
            String kindVal = mine ? null : s.choice("kind");
            viewModel.setFilters(monthVal, buildingVal, s.choice("status"), kindVal);
            syncFilterUi();
            s.dismiss();
        });
        showSheet(sheet);
    }

    private void openGenerateSheet() {
        String month = viewModel.getBillingMonth() != null
                ? viewModel.getBillingMonth()
                : BillFormat.currentBillingMonth();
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

        String month = viewModel.getBillingMonth() != null
                ? viewModel.getBillingMonth()
                : BillFormat.currentBillingMonth();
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
        viewModel.createBill(bookingId, kind != null ? kind : "OTHER", title, amount, month, due);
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

    private void confirmVoidBill(@NonNull BillDto bill) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.bills_void_confirm_title)
                .setMessage(getString(R.string.bills_void_confirm_body, bill.getTitle()))
                .setPositiveButton(R.string.bills_btn_void, (d, w) -> viewModel.voidBill(bill.getId()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openPaymentSheet(@NonNull BillDto bill) {
        Context ctx = requireContext();
        List<String> methodLabels = Arrays.asList(
                getString(R.string.bills_method_cash),
                getString(R.string.bills_method_bank),
                getString(R.string.bills_method_wallet),
                getString(R.string.bills_method_other));
        String defaultAmount = bill.getBalance() > 0
                ? String.format(Locale.US, "%.2f", bill.getBalance())
                : null;
        FormSheet sheet = new FormSheet(ctx,
                getString(R.string.bills_pay_title, bill.getTitle()),
                getString(R.string.bills_pay_balance, DateTimeUtils.formatCurrencyBdt(bill.getBalance())))
                .text("amount", getString(R.string.bills_pay_amount), defaultAmount, null,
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
        String method = sheet.choice("method");
        viewModel.recordPayment(bill.getId(), amount, method != null ? method : "CASH", sheet.text("note"));
    }

    /** Receipt for anyone with the permission; reversal for a payment that is not a reversal or already reversed. */
    private void openPaymentActions(@NonNull BillDto bill, @NonNull BillDto.Payment payment) {
        boolean reversed = false;
        for (BillDto.Payment other : bill.getPayments()) {
            if (payment.getId() != null && payment.getId().equals(other.getReversesId())) reversed = true;
        }
        boolean reversible = canReverse && !payment.isReversal() && !reversed;
        List<String> labels = new ArrayList<>();
        if (canReceipt) labels.add(getString(R.string.bills_pay_receipt));
        if (reversible) labels.add(getString(R.string.bills_pay_reverse));
        if (labels.isEmpty()) return;
        new AlertDialog.Builder(requireContext())
                .setTitle(DateTimeUtils.formatCurrencyBdt(payment.getAmount()))
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    if (labels.get(which).equals(getString(R.string.bills_pay_receipt))) {
                        viewModel.downloadReceipt(payment.getId());
                    } else {
                        openReverseSheet(payment);
                    }
                })
                .show();
    }

    private void openReverseSheet(@NonNull BillDto.Payment payment) {
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.bills_pay_reverse),
                getString(R.string.bills_reverse_hint))
                .text("note", getString(R.string.bills_pay_note), null, getString(R.string.bills_pay_note_hint),
                        InputType.TYPE_CLASS_TEXT)
                .submit(getString(R.string.bills_reverse_submit), sheetRef -> {
                    sheetRef.clearErrors();
                    sheetRef.setBusy(true);
                    viewModel.reversePayment(payment.getId(), sheetRef.text("note"));
                });
        showSheet(sheet);
    }

    private List<String> rentalLabelList() {
        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.bills_add_rental_pick));
        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) for (BillRentalDto rental : rentals) labels.add(rentalLabel(requireContext(), rental));
        return labels;
    }

    private List<String> rentalIdList() {
        List<String> ids = new ArrayList<>();
        ids.add(null);
        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) for (BillRentalDto rental : rentals) ids.add(rental.getBookingId());
        return ids;
    }

    private List<String> meterKindLabels() {
        List<String> labels = new ArrayList<>();
        for (String kind : METER_KIND_VALUES) labels.add(BillFormat.kindLabel(requireContext(), kind));
        return labels;
    }

    private void openMeterReadingSheet() {
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.bills_tool_reading), null)
                .dropdown("rental", getString(R.string.bills_add_rental), rentalLabelList(), rentalIdList(), 0)
                .dropdown("kind", getString(R.string.bills_add_kind), meterKindLabels(),
                        new ArrayList<>(METER_KIND_VALUES), 0)
                .text("reading", getString(R.string.bills_reading_value), null, null,
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .date("date", getString(R.string.bills_reading_date), BillFormat.today())
                .submit(getString(R.string.bills_reading_submit), this::submitMeterReading);
        showSheet(sheet);
    }

    private void submitMeterReading(@NonNull FormSheet sheet) {
        sheet.clearErrors();
        String bookingId = sheet.choice("rental");
        double reading = parseAmount(sheet.text("reading"));
        String date = sheet.text("date");
        boolean valid = true;
        if (bookingId == null) {
            sheet.error("rental", getString(R.string.bills_err_rental));
            valid = false;
        }
        if (Double.isNaN(reading) || reading < 0) {
            sheet.error("reading", getString(R.string.bills_err_reading));
            valid = false;
        }
        if (!BillFormat.DATE.matcher(date).matches()) {
            sheet.error("date", getString(R.string.bills_err_due));
            valid = false;
        }
        if (!valid) return;
        sheet.setBusy(true);
        String iso = date.equals(BillFormat.today()) ? null : date + "T06:00:00.000Z";
        String meterKind = sheet.choice("kind");
        viewModel.recordMeterReading(bookingId, meterKind != null ? meterKind : "ELECTRICITY", reading, iso);
    }

    private void openReadingsSheet() {
        List<String> kindLabelsAll = new ArrayList<>();
        List<String> kindValuesAll = new ArrayList<>();
        kindLabelsAll.add(getString(R.string.bills_all_kinds));
        kindValuesAll.add(null);
        kindLabelsAll.addAll(meterKindLabels());
        kindValuesAll.addAll(METER_KIND_VALUES);
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.bills_tool_readings), null)
                .dropdown("rental", getString(R.string.bills_add_rental), rentalLabelList(), rentalIdList(), 0)
                .dropdown("kind", getString(R.string.bills_filter_kind), kindLabelsAll, kindValuesAll, 0)
                .submit(getString(R.string.bills_readings_submit), sheetRef -> {
                    sheetRef.clearErrors();
                    String bookingId = sheetRef.choice("rental");
                    if (bookingId == null) {
                        sheetRef.error("rental", getString(R.string.bills_err_rental));
                        return;
                    }
                    sheetRef.setBusy(true);
                    viewModel.loadMeterReadings(bookingId, sheetRef.choice("kind"));
                });
        showSheet(sheet);
    }

    private void openMeterBillSheet() {
        String month = viewModel.getBillingMonth() != null
                ? viewModel.getBillingMonth()
                : BillFormat.currentBillingMonth();
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.bills_tool_meter_bill), null)
                .dropdown("rental", getString(R.string.bills_add_rental), rentalLabelList(), rentalIdList(), 0)
                .dropdown("kind", getString(R.string.bills_add_kind), meterKindLabels(),
                        new ArrayList<>(METER_KIND_VALUES), 0)
                .text("month", getString(R.string.bills_add_month), month, "YYYY-MM", InputType.TYPE_CLASS_TEXT)
                .text("rate", getString(R.string.bills_unit_rate), null, getString(R.string.bills_unit_rate_hint),
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .date("due", getString(R.string.bills_due_date), BillFormat.defaultDueDate(month))
                .submit(getString(R.string.bills_meter_bill_submit), this::submitMeterBill);
        showSheet(sheet);
    }

    private void submitMeterBill(@NonNull FormSheet sheet) {
        sheet.clearErrors();
        String bookingId = sheet.choice("rental");
        String month = sheet.text("month");
        double rate = parseAmount(sheet.text("rate"));
        String due = sheet.text("due");
        boolean valid = true;
        if (bookingId == null) {
            sheet.error("rental", getString(R.string.bills_err_rental));
            valid = false;
        }
        if (!BillFormat.MONTH.matcher(month).matches()) {
            sheet.error("month", getString(R.string.bills_err_month));
            valid = false;
        }
        if (Double.isNaN(rate) || rate <= 0) {
            sheet.error("rate", getString(R.string.bills_err_rate));
            valid = false;
        }
        if (!BillFormat.DATE.matcher(due).matches()) {
            sheet.error("due", getString(R.string.bills_err_due));
            valid = false;
        }
        if (!valid) return;
        sheet.setBusy(true);
        String meterKind = sheet.choice("kind");
        viewModel.createMeterBill(bookingId, meterKind != null ? meterKind : "ELECTRICITY", month, rate, due);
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
