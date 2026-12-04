package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.ParticipantDto;
import com.mojahid.to_let.databinding.FragmentApplicationReviewBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.rental.RentalActions;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.InputValidator;

import java.util.Locale;

public class ApplicationReviewFragment extends Fragment {

    private static final String ARG_BOOKING = "arg_booking";

    private FragmentApplicationReviewBinding binding;
    private ApplicationReviewViewModel viewModel;
    private AppNavigator navigator;
    private BookingDto booking;

    public static ApplicationReviewFragment newInstance(@NonNull BookingDto booking) {
        ApplicationReviewFragment fragment = new ApplicationReviewFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_BOOKING, booking);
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

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentApplicationReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ApplicationReviewViewModel.class);

        if (getArguments() != null) {
            booking = (BookingDto) getArguments().getSerializable(ARG_BOOKING);
        }
        if (booking == null) {
            if (navigator != null) navigator.navigateBack();
            return;
        }

        bindBooking(booking);

        String propertyTitle = booking.getProperty() != null ? booking.getProperty().getTitle() : null;
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.application_review_title),
                propertyTitle
        );

        binding.btnApprove.setOnClickListener(v -> {
            if (booking.getId() == null) return;
            FormSheet sheet = new FormSheet(requireContext(), getString(R.string.rental_approve_submit), null);
            sheet.date("end", getString(R.string.rental_approve_end_label), "");
            sheet.submit(getString(R.string.rental_approve_submit), s -> {
                s.clearErrors();
                String end = s.text("end");
                if (!end.isEmpty() && !end.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    s.error("end", getString(R.string.rental_date_invalid));
                    return;
                }
                s.dismiss();
                viewModel.decide(booking.getId(), "APPROVED", end.isEmpty() ? null : end + "T00:00:00.000Z");
            });
            sheet.show();
        });

        binding.btnReject.setOnClickListener(v -> {
            if (booking.getId() == null) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Reject application?")
                    .setMessage("The flat will stay free for other applicants.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Reject", (d, w) -> viewModel.decide(booking.getId(), "REJECTED"))
                    .show();
        });

        binding.btnMessageApplicant.setOnClickListener(v -> openChatWithApplicant());

        viewModel.getSubmitting().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnApprove.setLoading(loading);
            binding.btnReject.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getDecisionDone().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), "Decision saved", msg);
                if (navigator != null) navigator.navigateBack();
            }
        });
    }

    private void bindBooking(@NonNull BookingDto b) {
        ParticipantDto tenant = b.getTenant();
        String fullName = tenant != null && !tenant.getFullName().isEmpty() ? tenant.getFullName() : "Applicant";
        String firstName = tenant != null && tenant.getFirstName() != null && !tenant.getFirstName().isEmpty()
                ? tenant.getFirstName()
                : fullName;

        binding.tvApplicantName.setText(fullName);
        binding.tvApplicantAvatar.setText(computeInitials(fullName));
        binding.tvApplicantPhone.setText(
                tenant != null && tenant.getPhone() != null
                        ? InputValidator.maskPhone(tenant.getPhone())
                        : "Phone hidden"
        );
        binding.tvBuildingName.setText(
                b.getProperty() != null && b.getProperty().getTitle() != null
                        ? b.getProperty().getTitle()
                        : ""
        );

        String flatNum = b.getFlat() != null && b.getFlat().getFlatNumber() != null
                ? b.getFlat().getFlatNumber()
                : "-";
        int floor = b.getFlat() != null ? b.getFlat().getFloorNumber() : 0;
        binding.tvFactFlat.setText(floor > 0 ? flatNum + ", Floor " + floor : flatNum);
        binding.tvFactRent.setText(
                b.getFlat() != null ? DateTimeUtils.formatCurrencyBdt(b.getFlat().getRentAmount()) : "-"
        );
        binding.tvFactMoveIn.setText(DateTimeUtils.formatDateShort(b.getStartDate()));

        String status = b.getStatus() != null ? b.getStatus().toUpperCase(Locale.US) : "PENDING";
        binding.tvFactStatus.setText(capitalizeStatus(status));

        binding.tvNoteLabel.setText("Message from " + firstName);
        String note = b.getNote();
        binding.tvNoteBody.setText(note != null && !note.trim().isEmpty() ? note.trim() : "No message provided.");

        boolean isPending = "PENDING".equals(status);
        binding.cardDecisionInfo.setVisibility(isPending ? View.VISIBLE : View.GONE);
        binding.tvDecisionInfoBody.setText(
                "Approving marks flat " + flatNum + " as rented. Rejecting leaves it free for other applicants."
        );
        boolean canDecide = isPending && viewModel.canUpdateStatus();
        binding.layoutDecisionFooter.setVisibility(canDecide ? View.VISIBLE : View.GONE);
        binding.btnMessageApplicant.setText("Message " + firstName);

        binding.layoutRentalActions.removeAllViews();
        binding.layoutRentalActions.setVisibility(View.GONE);
        RentalActions.render(requireContext(), binding.layoutRentalActions, b, true, updated -> {
            if (navigator != null) navigator.navigateBack();
        });
    }

    private void openChatWithApplicant() {
        String propId = booking.getPropertyId() != null ? booking.getPropertyId() : "";
        String propTitle = booking.getProperty() != null && booking.getProperty().getTitle() != null
                ? booking.getProperty().getTitle()
                : "Building";
        viewModel.findExistingThreadId(propId, booking.getTenantId(), threadId -> {
            if (!isAdded()) return;
            if (threadId != null && navigator != null) {
                navigator.openChatByThread(threadId, propId, propTitle);
            } else {
                CustomToast.showInfo(
                        requireContext(),
                        "No messages yet",
                        "This applicant hasn't sent an inquiry message on " + propTitle + " yet."
                );
            }
        });
    }

    @NonNull
    private static String capitalizeStatus(@NonNull String status) {
        switch (status) {
            case "APPROVED":
                return "Approved";
            case "REJECTED":
                return "Rejected";
            case "CANCELLED":
                return "Cancelled";
            case "ENDED":
                return "Ended";
            default:
                return "Pending review";
        }
    }

    @NonNull
    private static String computeInitials(@NonNull String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return "A";
        String first = parts[0].substring(0, 1).toUpperCase(Locale.US);
        String second = parts.length > 1 && !parts[1].isEmpty()
                ? parts[1].substring(0, 1).toUpperCase(Locale.US)
                : "";
        return first + second;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
