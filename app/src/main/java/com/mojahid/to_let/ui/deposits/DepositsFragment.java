package com.mojahid.to_let.ui.deposits;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.databinding.FragmentListPageBinding;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Deposits and advance rent: the landlord's list with recording, or the tenant's own deposits. */
public class DepositsFragment extends Fragment {

    private static final String ARG_MINE = "arg_mine";
    private static final List<String> KIND_VALUES = Arrays.asList("DEPOSIT", "ADVANCE");
    private static final List<String> TYPE_VALUES = Arrays.asList("RECEIVED", "DEDUCTED", "REFUNDED");

    private FragmentListPageBinding binding;
    private DepositsViewModel viewModel;
    private DepositAdapter adapter;
    private FormSheet activeSheet;
    private boolean mine;

    public static DepositsFragment newInstance() {
        return new DepositsFragment();
    }

    public static DepositsFragment newMine() {
        DepositsFragment fragment = new DepositsFragment();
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
        binding = FragmentListPageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SessionManager session = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();
        mine = getArguments() != null && getArguments().getBoolean(ARG_MINE);
        boolean canView = session.hasPermission(mine
                ? PermissionConstants.DEPOSIT_MY_VIEW : PermissionConstants.DEPOSIT_VIEW);
        boolean canCreate = !mine && session.hasPermission(PermissionConstants.DEPOSIT_CREATE);
        boolean canMove = !mine && session.hasPermission(PermissionConstants.DEPOSIT_TRANSACTION_CREATE);

        binding.tvEmpty.setText(canView ? R.string.deposits_empty : R.string.deposits_no_permission);
        if (!canView && !canCreate) {
            binding.tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        viewModel = new ViewModelProvider(this).get(DepositsViewModel.class);
        viewModel.setMine(mine);
        adapter = new DepositAdapter(canMove ? this::openMovementSheet : null);
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);
        if (canCreate) {
            binding.containerActions.addView(UiKit.createButton(requireContext(),
                    getString(R.string.deposits_btn_record), UiKit.ButtonStyle.PRIMARY, v -> openCreateSheet()));
        }

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getDeposits().observe(getViewLifecycleOwner(), list -> {
            adapter.submit(list);
            binding.tvEmpty.setVisibility(list.isEmpty() && canView ? View.VISIBLE : View.GONE);
        });
        viewModel.getFeedback().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message != null) binding.alertBanner.showSuccess(message);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            if (activeSheet != null) {
                activeSheet.setBusy(false);
                activeSheet.error(null, message);
            } else {
                binding.alertBanner.showError(message);
            }
        });
        viewModel.getActionDone().observe(getViewLifecycleOwner(), event -> {
            if (event != null && event.getContentIfNotHandled() != null && activeSheet != null) {
                activeSheet.dismiss();
                activeSheet = null;
            }
        });
        if (canView) viewModel.load();
    }

    private void openCreateSheet() {
        List<String> labels = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        labels.add(getString(R.string.bills_add_rental_pick));
        ids.add(null);
        List<BillRentalDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) {
            for (BillRentalDto rental : rentals) {
                String property = rental.getProperty() != null ? rental.getProperty().getTitle() : "";
                String flat = rental.getFlat() != null ? rental.getFlat().getFlatNumber() : "";
                labels.add(getString(R.string.bills_rental_title, property, flat));
                ids.add(rental.getBookingId());
            }
        }
        boolean pick = ids.size() > 1;
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.deposits_btn_record), null);
        if (pick) {
            sheet.dropdown("rental", getString(R.string.deposits_form_rental), labels, ids, 0);
        } else {
            sheet.text("rental", getString(R.string.deposits_form_rental_id), null, null, InputType.TYPE_CLASS_TEXT);
        }
        sheet.dropdown("kind", getString(R.string.deposits_form_kind),
                        Arrays.asList(getString(R.string.deposits_kind_deposit), getString(R.string.deposits_kind_advance)),
                        KIND_VALUES, 0)
                .text("amount", getString(R.string.deposits_form_amount), null, null, decimalInput())
                .text("note", getString(R.string.deposits_form_note), null, null, InputType.TYPE_CLASS_TEXT)
                .submit(getString(R.string.deposits_form_submit_create), s -> {
                    s.clearErrors();
                    String bookingId = pick ? s.choice("rental") : s.text("rental");
                    double amount = parseAmount(s.text("amount"));
                    boolean valid = true;
                    if (bookingId == null || bookingId.isEmpty()) {
                        s.error("rental", getString(R.string.deposits_err_rental));
                        valid = false;
                    }
                    if (!validAmount(amount)) {
                        s.error("amount", getString(R.string.deposits_err_amount));
                        valid = false;
                    }
                    if (!valid) return;
                    s.setBusy(true);
                    viewModel.create(bookingId, s.choice("kind"), amount, s.text("note"));
                });
        showSheet(sheet);
    }

    private void openMovementSheet(@NonNull DepositDto deposit) {
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.deposits_movement_title),
                getString(R.string.deposits_balance, DateTimeUtils.formatCurrencyBdt(deposit.getBalance())))
                .dropdown("type", getString(R.string.deposits_form_type),
                        Arrays.asList(getString(R.string.deposits_type_received),
                                getString(R.string.deposits_type_deducted),
                                getString(R.string.deposits_type_refunded)),
                        TYPE_VALUES, 1)
                .text("amount", getString(R.string.deposits_form_amount), null, null, decimalInput())
                .text("note", getString(R.string.deposits_form_note), null, null, InputType.TYPE_CLASS_TEXT)
                .submit(getString(R.string.deposits_form_submit_movement), s -> {
                    s.clearErrors();
                    double amount = parseAmount(s.text("amount"));
                    if (!validAmount(amount)) {
                        s.error("amount", getString(R.string.deposits_err_amount));
                        return;
                    }
                    s.setBusy(true);
                    viewModel.addTransaction(deposit.getId(), s.choice("type"), amount, s.text("note"));
                });
        showSheet(sheet);
    }

    private void showSheet(@NonNull FormSheet sheet) {
        sheet.onDismissed(() -> {
            if (activeSheet == sheet) activeSheet = null;
        });
        activeSheet = sheet;
        sheet.show();
    }

    private static int decimalInput() {
        return InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    }

    private static double parseAmount(@NonNull String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Above 0, at most two decimal places. */
    private static boolean validAmount(double amount) {
        return !Double.isNaN(amount) && amount > 0 && Math.abs(amount * 100 - Math.round(amount * 100)) < 1e-6;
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
