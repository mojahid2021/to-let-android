package com.mojahid.to_let.ui.tenant.applications;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.databinding.FragmentApplicationDetailBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.rental.RentalActions;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

public class ApplicationDetailFragment extends Fragment {

    private static final String ARG_ROWS = "arg_rows";

    private FragmentApplicationDetailBinding binding;
    private ApplicationDetailViewModel viewModel;
    private AppNavigator navigator;
    private ArrayList<BookingDto> initialRows;

    public static ApplicationDetailFragment newInstance(@NonNull List<BookingDto> rows) {
        ApplicationDetailFragment fragment = new ApplicationDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_ROWS, new ArrayList<>(rows));
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            initialRows = (ArrayList<BookingDto>) getArguments().getSerializable(ARG_ROWS);
        }
        if (initialRows == null) {
            initialRows = new ArrayList<>();
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentApplicationDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ApplicationDetailViewModel.class);
        viewModel.setInitialRows(initialRows);

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                "Application",
                null
        );

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getRows().observe(getViewLifecycleOwner(), this::bindRows);

        viewModel.getLoading().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnCancelApplication.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getCancelSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showInfo(requireContext(), "Application updated", msg);
            }
        });
    }

    private void bindRows(@Nullable List<BookingDto> rows) {
        if (rows == null || rows.isEmpty()) return;

        BookingDto primary = rows.get(0);
        String propertyTitle = primary.getProperty() != null ? primary.getProperty().getTitle() : "Building";

        StringBuilder flatTitle = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            BookingDto r = rows.get(i);
            String num = r.getFlat() != null && r.getFlat().getFlatNumber() != null
                    ? r.getFlat().getFlatNumber() : "-";
            if (i > 0) flatTitle.append(", ");
            flatTitle.append(num);
        }
        binding.pageHeader.setTitle((rows.size() > 1 ? "Flats " : "Flat ") + flatTitle);
        binding.pageHeader.setSubtitle(propertyTitle);
        binding.tvAppliedDate.setText(DateTimeUtils.formatDateShort(primary.getCreatedAt()));

        TenantApplicationsViewModel.ApplicationGroup group =
                new TenantApplicationsViewModel.ApplicationGroup(
                        primary.getApplicationId() != null ? primary.getApplicationId() : primary.getId(),
                        rows
                );
        String agg = group.getAggregateStatus();
        String moveInText = DateTimeUtils.formatDateShort(primary.getStartDate());

        if ("APPROVED".equals(agg)) {
            binding.cardStatusBanner.setBackgroundResource(R.drawable.bg_banner_success);
            binding.tvStatusPill.setText("Approved");
            binding.tvStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
            binding.tvStatusSummary.setText("Your application was approved. The flat is reserved for you.");

            binding.lineStep23.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.status_success));
            binding.tvStep3Badge.setBackgroundResource(R.drawable.bg_circle_mint);
            binding.tvStep3Badge.setText("✓");
            binding.tvStep3Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_on_brand));
            binding.tvStep3Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            binding.tvStep3Sub.setText("Landlord approved your application");

            binding.lineStep34.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.status_success));
            binding.tvStep4Badge.setBackgroundResource(R.drawable.bg_circle_primary);
            binding.tvStep4Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_on_primary));
            binding.tvStep4Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
            binding.tvMoveInDate.setText("Ready for move-in on " + moveInText);
        } else if ("PENDING".equals(agg)) {
            binding.cardStatusBanner.setBackgroundResource(R.drawable.bg_banner_warning);
            binding.tvStatusPill.setText("Under review");
            binding.tvStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_dark));
            binding.tvStatusSummary.setText("The landlord is checking your application.");

            binding.tvStep3Badge.setBackgroundResource(R.drawable.bg_circle_primary);
            binding.tvStep3Badge.setText("3");
            binding.tvStep3Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_on_primary));
            binding.tvStep3Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
            binding.tvStep3Sub.setText("Waiting for the landlord's reply");
            binding.tvMoveInDate.setText(moveInText + ", if approved");
        } else if ("REJECTED".equals(agg)) {
            binding.cardStatusBanner.setBackgroundResource(R.drawable.bg_banner_error);
            binding.tvStatusPill.setText("Not approved");
            binding.tvStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_dark));
            binding.tvStatusSummary.setText("This application was not approved. You can apply for other flats.");

            binding.tvStep3Badge.setBackgroundResource(R.drawable.bg_circle_red_soft);
            binding.tvStep3Badge.setText("!");
            binding.tvStep3Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_dark));
            binding.tvStep3Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_dark));
            binding.tvStep3Sub.setText("Not approved by landlord");
            binding.tvMoveInDate.setText("Closed");
        } else if ("ENDED".equals(agg)) {
            binding.cardStatusBanner.setBackgroundResource(R.drawable.bg_soft_card);
            binding.tvStatusPill.setText("Ended");
            binding.tvStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStatusSummary.setText("This tenancy has ended.");

            binding.tvStep3Badge.setBackgroundResource(R.drawable.bg_pill_grey);
            binding.tvStep3Badge.setText("—");
            binding.tvStep3Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStep3Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStep3Sub.setText("Tenancy ended");
            binding.tvMoveInDate.setText("Ended");
        } else {
            binding.cardStatusBanner.setBackgroundResource(R.drawable.bg_soft_card);
            binding.tvStatusPill.setText("Cancelled");
            binding.tvStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStatusSummary.setText("You cancelled this application.");

            binding.tvStep3Badge.setBackgroundResource(R.drawable.bg_pill_grey);
            binding.tvStep3Badge.setText("—");
            binding.tvStep3Badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStep3Title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            binding.tvStep3Sub.setText("Withdrawn before move-in");
            binding.tvMoveInDate.setText("Cancelled");
        }

        if (primary.getNote() != null && !primary.getNote().trim().isEmpty()) {
            binding.cardNote.setVisibility(View.VISIBLE);
            binding.tvNoteBody.setText(primary.getNote().trim());
        } else {
            binding.cardNote.setVisibility(View.GONE);
        }

        renderPerFlatBreakdown(rows);

        binding.layoutRentalActions.removeAllViews();
        binding.layoutRentalActions.setVisibility(View.GONE);
        for (BookingDto row : rows) {
            RentalActions.render(requireContext(), binding.layoutRentalActions, row, false, viewModel::replaceRow);
        }

        binding.btnMessageLandlord.setOnClickListener(v -> {
            if (navigator != null && primary.getPropertyId() != null) {
                navigator.openChatForProperty(primary.getPropertyId(), propertyTitle);
            }
        });

        BookingDto firstCancelable = findFirstCancelable(rows);
        if (rows.size() == 1 && firstCancelable != null) {
            binding.btnCancelApplication.setVisibility(View.VISIBLE);
            binding.btnCancelApplication.setOnClickListener(v -> confirmCancel(firstCancelable));
        } else {
            binding.btnCancelApplication.setVisibility(View.GONE);
        }
    }

    private void renderPerFlatBreakdown(@NonNull List<BookingDto> rows) {
        if (rows.size() <= 1) {
            binding.layoutFlatsBreakdown.setVisibility(View.GONE);
            return;
        }
        binding.layoutFlatsBreakdown.setVisibility(View.VISIBLE);
        binding.layoutFlatsBreakdown.removeAllViews();

        for (BookingDto row : rows) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setBackgroundResource(R.drawable.bg_card);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int pad = dp(14);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = dp(8);
            card.setLayoutParams(lp);

            TextView tvFlat = new TextView(requireContext());
            String flatNo = row.getFlat() != null ? row.getFlat().getFlatNumber() : "-";
            tvFlat.setText("Flat " + flatNo + " · " + row.getStatus());
            tvFlat.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvFlat.setTextSize(14f);
            tvFlat.setTypeface(tvFlat.getTypeface(), android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvFlat.setLayoutParams(tvLp);
            card.addView(tvFlat);

            String st = row.getStatus() != null ? row.getStatus().toUpperCase() : "";
            if ("PENDING".equals(st) || "APPROVED".equals(st)) {
                TextView btnCancel = new TextView(requireContext());
                btnCancel.setText("Cancel");
                btnCancel.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error));
                btnCancel.setTextSize(13f);
                btnCancel.setTypeface(btnCancel.getTypeface(), android.graphics.Typeface.BOLD);
                btnCancel.setBackgroundResource(R.drawable.bg_pill_red);
                btnCancel.setPadding(dp(12), dp(6), dp(12), dp(6));
                btnCancel.setOnClickListener(v -> confirmCancel(row));
                card.addView(btnCancel);
            }
            binding.layoutFlatsBreakdown.addView(card);
        }
    }

    @Nullable
    private BookingDto findFirstCancelable(@NonNull List<BookingDto> rows) {
        for (BookingDto b : rows) {
            String st = b.getStatus() != null ? b.getStatus().toUpperCase() : "";
            if ("PENDING".equals(st) || "APPROVED".equals(st)) {
                return b;
            }
        }
        return null;
    }

    private void confirmCancel(@NonNull BookingDto row) {
        String flatNo = row.getFlat() != null ? row.getFlat().getFlatNumber() : "";
        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel flat " + flatNo + "?")
                .setMessage("Are you sure you want to cancel this application?")
                .setPositiveButton("Cancel", (d, w) -> viewModel.cancelBooking(row.getId()))
                .setNegativeButton("Keep", null)
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
