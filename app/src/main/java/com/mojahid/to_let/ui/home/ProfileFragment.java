package com.mojahid.to_let.ui.home;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentProfileBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.util.InputValidator;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private AppNavigator navigator;

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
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
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        binding.tvRefreshProfile.setOnClickListener(v -> {
            binding.alertBanner.hide();
            viewModel.refreshProfile(true);
        });
        binding.rowPersonalDetails.setOnClickListener(v -> {
            if (navigator != null) navigator.openEditProfile();
        });
        binding.rowChangePassword.setOnClickListener(v -> {
            if (navigator != null) navigator.openChangePassword();
        });
        binding.rowLandlordAction.setOnClickListener(v -> onLandlordRowClicked());
        binding.rowHelp.setOnClickListener(v -> showHelpDialog());
        binding.btnLogout.setOnClickListener(v -> viewModel.logout());

        observeViewModel();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.syncLocalSession();
            viewModel.refreshProfile(false);
        }
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUser);
        viewModel.getPermissions().observe(getViewLifecycleOwner(), perms -> bindLandlordSection(viewModel.getLatestUpgradeRequest().getValue()));
        viewModel.getLatestUpgradeRequest().observe(getViewLifecycleOwner(), this::bindLandlordSection);

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.tvRefreshProfile.setEnabled(!loading);
            binding.btnLogout.setEnabled(!loading);
            binding.tvLogoutLabel.setText(loading ? "Signing out…" : getString(R.string.logout_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });

        viewModel.getProfileRefreshed().observe(getViewLifecycleOwner(), event -> {
            if (Boolean.TRUE.equals(event.getContentIfNotHandled())) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_profile_updated_title),
                        getString(R.string.toast_profile_updated_message)
                );
            }
        });

        viewModel.getNavigateToLogin().observe(getViewLifecycleOwner(), event -> {
            ProfileViewModel.LoginNavEvent navEvent = event.getContentIfNotHandled();
            if (navEvent != null) {
                if (navEvent.reason == ProfileViewModel.LoginNavReason.SESSION_EXPIRED) {
                    CustomToast.showWarning(
                            requireContext(),
                            getString(R.string.toast_session_expired_title),
                            navEvent.message
                    );
                } else {
                    CustomToast.showInfo(
                            requireContext(),
                            getString(R.string.toast_signed_out_title),
                            navEvent.message
                    );
                }
                if (navigator != null) {
                    navigator.navigateToLogin(navEvent.message);
                }
            }
        });
    }

    private void bindUser(@Nullable UserDto user) {
        if (user == null) return;
        binding.tvAvatarInitials.setText(user.getInitials());
        binding.tvFullName.setText(user.getFullName());
        binding.tvEmailValue.setText(user.getEmail() != null ? user.getEmail() : "-");
        binding.tvPhoneValue.setText(user.getPhone() != null ? InputValidator.maskPhone(user.getPhone()) : "-");
    }

    private void bindLandlordSection(@Nullable LandlordUpgradeRequestDto latestUpgrade) {
        if (viewModel.isLandlordCapable()) {
            binding.sectionLandlords.setVisibility(View.VISIBLE);
            boolean inLandlordMode = viewModel.isLandlordMode();
            binding.tvLandlordActionTitle.setText(
                    inLandlordMode ? R.string.profile_switch_tenant : R.string.profile_switch_landlord
            );
            binding.tvLandlordActionSub.setText(
                    inLandlordMode ? R.string.profile_switch_tenant_sub : R.string.profile_switch_landlord_sub
            );
            binding.tvKycStatusPill.setVisibility(View.VISIBLE);
            binding.tvKycStatusPill.setText(inLandlordMode ? "Landlord" : "Tenant");
            binding.tvKycStatusPill.setBackgroundResource(R.drawable.bg_pill_blue);
            binding.tvKycStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
        } else if (viewModel.canViewUpgradeRequests()) {
            binding.sectionLandlords.setVisibility(View.VISIBLE);
            binding.tvLandlordActionTitle.setText(R.string.profile_rent_out_flat);
            binding.tvLandlordActionSub.setText(R.string.profile_rent_out_flat_sub);

            if (latestUpgrade == null || latestUpgrade.getStatus() == null) {
                binding.tvKycStatusPill.setVisibility(View.GONE);
            } else {
                binding.tvKycStatusPill.setVisibility(View.VISIBLE);
                String status = latestUpgrade.getStatus().toUpperCase();
                if ("PENDING".equals(status)) {
                    binding.tvKycStatusPill.setText("Pending");
                    binding.tvKycStatusPill.setBackgroundResource(R.drawable.bg_pill_amber);
                    binding.tvKycStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_dark));
                } else if ("APPROVED".equals(status)) {
                    binding.tvKycStatusPill.setText("Approved");
                    binding.tvKycStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
                    binding.tvKycStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
                } else {
                    binding.tvKycStatusPill.setText("Rejected");
                    binding.tvKycStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
                    binding.tvKycStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_dark));
                }
            }
        } else {
            binding.sectionLandlords.setVisibility(View.GONE);
        }
    }

    private void onLandlordRowClicked() {
        if (navigator == null) return;
        if (viewModel.isLandlordCapable()) {
            navigator.switchWorkspaceMode(!viewModel.isLandlordMode());
        } else if (viewModel.canViewUpgradeRequests()) {
            navigator.openBecomeLandlord();
        }
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("To-Let Help")
                .setMessage(
                        "1. Book a visit to any building before applying for a flat.\n\n"
                                + "2. Once the landlord confirms your visit and the visit time passes, you can submit your rental application.\n\n"
                                + "3. Want to list flats? Submit your NID front and back under Rent out a flat for admin verification.\n\n"
                                + "Need to update your verified phone number? Contact support at support@tolet.app."
                )
                .setPositiveButton("Got it", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
