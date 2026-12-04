package com.mojahid.to_let.ui.profile;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.databinding.FragmentBecomeLandlordBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

public class BecomeLandlordFragment extends Fragment {

    private FragmentBecomeLandlordBinding binding;
    private BecomeLandlordViewModel viewModel;
    private AppNavigator navigator;

    @Nullable
    private Uri frontUri;
    @Nullable
    private Uri backUri;
    private boolean pickingFront = true;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null || binding == null) return;
                if (pickingFront) {
                    frontUri = uri;
                    updateFrontPreview();
                } else {
                    backUri = uri;
                    updateBackPreview();
                }
            });

    private static final String ARG_TENANT = "tenant";

    public static BecomeLandlordFragment newInstance() {
        return new BecomeLandlordFragment();
    }

    public static BecomeLandlordFragment newTenantInstance() {
        BecomeLandlordFragment fragment = new BecomeLandlordFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_TENANT, true);
        fragment.setArguments(args);
        return fragment;
    }

    private boolean isTenantMode() {
        return getArguments() != null && getArguments().getBoolean(ARG_TENANT);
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
        binding = FragmentBecomeLandlordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BecomeLandlordViewModel.class);
        boolean tenantMode = isTenantMode();
        viewModel.setTenantMode(tenantMode);

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(tenantMode ? R.string.tenant_verification_title : R.string.become_landlord_title),
                getString(R.string.account_title)
        );
        if (tenantMode) {
            binding.tvSubtitle.setText(R.string.tenant_verification_subtitle);
            binding.layoutReason.setVisibility(View.GONE);
        }
        binding.btnPickFront.setOnClickListener(v -> launchPicker(true));
        binding.btnPickBack.setOnClickListener(v -> launchPicker(false));
        binding.btnSubmit.setOnClickListener(v -> submit());

        viewModel.getLatestRequest().observe(getViewLifecycleOwner(), this::bindExistingRequest);
        viewModel.getSubmitting().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnSubmit.setLoading(loading);
            binding.btnPickFront.setEnabled(!loading);
            binding.btnPickBack.setEnabled(!loading);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });
        viewModel.getSubmittedSuccess().observe(getViewLifecycleOwner(), event -> {
            if (event.getContentIfNotHandled() != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        "Request sent",
                        getString(tenantMode ? R.string.tenant_verification_submitted : R.string.become_landlord_submitted)
                );
            }
        });
        viewModel.getLandlordPermissionsUnlocked().observe(getViewLifecycleOwner(), event -> {
            if (Boolean.TRUE.equals(event.getContentIfNotHandled())) {
                CustomToast.showSuccess(
                        requireContext(),
                        "Landlord mode unlocked",
                        "Your account is approved. You can now switch to Landlord mode from Profile."
                );
                if (navigator != null) navigator.navigateBack();
            }
        });

        if (savedInstanceState == null) {
            viewModel.loadExistingStatus();
        }
    }

    private void launchPicker(boolean isFront) {
        pickingFront = isFront;
        pickImageLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void updateFrontPreview() {
        if (frontUri != null) {
            binding.ivNidFrontPreview.setVisibility(View.VISIBLE);
            binding.tvNidFrontPlaceholder.setVisibility(View.GONE);
            ImageLoader.loadLocalUri(binding.ivNidFrontPreview, frontUri);
            binding.tvNidFrontStatus.setText("Added");
            binding.tvNidFrontStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
            binding.btnPickFront.setText("Replace");
        }
    }

    private void updateBackPreview() {
        if (backUri != null) {
            binding.ivNidBackPreview.setVisibility(View.VISIBLE);
            binding.tvNidBackPlaceholder.setVisibility(View.GONE);
            ImageLoader.loadLocalUri(binding.ivNidBackPreview, backUri);
            binding.tvNidBackStatus.setText("Added");
            binding.tvNidBackStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
            binding.btnPickBack.setText("Replace");
        }
    }

    private void bindExistingRequest(@Nullable LandlordUpgradeRequestDto req) {
        if (req == null || req.getStatus() == null) {
            binding.cardExistingStatus.setVisibility(View.GONE);
            binding.layoutKycForm.setVisibility(View.VISIBLE);
            binding.footerSubmit.setVisibility(View.VISIBLE);
            return;
        }

        binding.cardExistingStatus.setVisibility(View.VISIBLE);
        String status = req.getStatus().toUpperCase();
        if ("PENDING".equals(status)) {
            binding.tvExistingStatusPill.setText("Pending review");
            binding.tvExistingStatusPill.setBackgroundResource(R.drawable.bg_pill_amber);
            binding.tvExistingStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_dark));
            binding.tvExistingStatusDetail.setText(
                    "Submitted on " + DateTimeUtils.formatDateShort(req.getCreatedAt())
                            + ". Our team will review your ID shortly."
            );
            binding.layoutKycForm.setVisibility(View.GONE);
            binding.footerSubmit.setVisibility(View.GONE);
        } else if ("APPROVED".equals(status)) {
            binding.tvExistingStatusPill.setText("Approved");
            binding.tvExistingStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
            binding.tvExistingStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
            binding.tvExistingStatusDetail.setText(
                    req.getReviewNote() != null && !req.getReviewNote().isEmpty()
                            ? req.getReviewNote()
                            : getString(isTenantMode() ? R.string.tenant_verification_approved : R.string.become_landlord_approved)
            );
            binding.layoutKycForm.setVisibility(View.GONE);
            binding.footerSubmit.setVisibility(View.GONE);
        } else {
            binding.tvExistingStatusPill.setText("Rejected");
            binding.tvExistingStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
            binding.tvExistingStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_dark));
            String note = req.getReviewNote() != null && !req.getReviewNote().isEmpty()
                    ? req.getReviewNote()
                    : "Your previous submission was not approved. Please upload clear NID photos and try again.";
            binding.tvExistingStatusDetail.setText(note);
            binding.layoutKycForm.setVisibility(View.VISIBLE);
            binding.footerSubmit.setVisibility(View.VISIBLE);
        }
    }

    private void submit() {
        if (binding.btnSubmit.isLoading()) return;
        binding.alertBanner.hide();

        if (frontUri == null || backUri == null) {
            binding.alertBanner.showError("Please add photos of both the front and back of your National ID.");
            return;
        }
        String reason = binding.etReason.getText() != null ? binding.etReason.getText().toString().trim() : "";
        if (reason.length() > 1000) {
            binding.alertBanner.showError("Reason must be 1000 characters or fewer.");
            return;
        }
        viewModel.submitUpgradeRequest(requireContext(), frontUri, backUri, reason);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
