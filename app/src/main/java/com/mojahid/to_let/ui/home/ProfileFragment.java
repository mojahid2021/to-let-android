package com.mojahid.to_let.ui.home;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.DialogChangePasswordBinding;
import com.mojahid.to_let.databinding.FragmentProfileBinding;
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.util.InputValidator;

import java.util.List;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private AuthNavigator navigator;

    @Nullable
    private Dialog changePasswordDialog;
    @Nullable
    private DialogChangePasswordBinding dialogBinding;

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AuthNavigator) {
            navigator = (AuthNavigator) context;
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
        binding.btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        binding.btnLogout.setOnClickListener(v -> viewModel.logout());

        observeViewModel();

        if (savedInstanceState == null) {
            viewModel.refreshProfile(false);
        }
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUser);
        viewModel.getPermissions().observe(getViewLifecycleOwner(), this::bindPermissions);

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.tvRefreshProfile.setEnabled(!loading);
            binding.btnLogout.setEnabled(!loading);
            binding.tvLogoutLabel.setText(loading ? "Signing out..." : getString(R.string.logout_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
                CustomToast.showError(requireContext(), msg);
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

        viewModel.getPasswordUpdating().observe(getViewLifecycleOwner(), updating -> {
            if (dialogBinding != null) {
                boolean busy = Boolean.TRUE.equals(updating);
                dialogBinding.btnSavePassword.setLoading(busy);
                dialogBinding.btnCancel.setEnabled(!busy);
            }
        });

        viewModel.getDialogErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (dialogBinding != null && msg != null && !msg.isEmpty()) {
                dialogBinding.alertBanner.showError(msg);
            }
        });

        viewModel.getNavigateToLogin().observe(getViewLifecycleOwner(), event -> {
            ProfileViewModel.LoginNavEvent navEvent = event.getContentIfNotHandled();
            if (navEvent != null) {
                dismissChangePasswordDialog();
                switch (navEvent.reason) {
                    case PASSWORD_CHANGED:
                        CustomToast.showSuccess(
                                requireContext(),
                                getString(R.string.toast_password_changed_title),
                                navEvent.message
                        );
                        break;
                    case SESSION_EXPIRED:
                        CustomToast.showWarning(
                                requireContext(),
                                getString(R.string.toast_session_expired_title),
                                navEvent.message
                        );
                        break;
                    case LOGOUT:
                    default:
                        CustomToast.showInfo(
                                requireContext(),
                                getString(R.string.toast_signed_out_title),
                                navEvent.message
                        );
                        break;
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
        binding.tvPhoneValue.setText(user.getPhone() != null ? user.getPhone() : "-");
        binding.tvRoleBadge.setText(user.getRole() != null ? user.getRole() : "USER");

        String createdAt = user.getCreatedAt();
        if (createdAt != null && createdAt.length() >= 10) {
            binding.tvCreatedAtValue.setText(createdAt.substring(0, 10));
        } else {
            binding.tvCreatedAtValue.setText(createdAt != null ? createdAt : "-");
        }

        if (user.isVerified()) {
            binding.tvVerifiedBadge.setText(R.string.verified_badge);
            binding.badgeVerifiedContainer.setBackgroundResource(R.drawable.bg_pill_badge);
            binding.ivVerifiedIcon.setImageResource(R.drawable.ic_check_circle);
            binding.tvVerifiedBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
        } else {
            binding.tvVerifiedBadge.setText(R.string.unverified_badge);
            binding.badgeVerifiedContainer.setBackgroundResource(R.drawable.bg_pill_error);
            binding.ivVerifiedIcon.setImageResource(R.drawable.ic_error_circle);
            binding.tvVerifiedBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error));
        }
    }

    private void bindPermissions(@Nullable List<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            binding.cardPermissions.setVisibility(View.GONE);
            return;
        }
        binding.cardPermissions.setVisibility(View.VISIBLE);
        binding.tvPermissionsList.setText(TextUtils.join("  •  ", permissions));
    }

    private void showChangePasswordDialog() {
        dismissChangePasswordDialog();
        viewModel.clearDialogError();

        Dialog dialog = new Dialog(requireContext(), R.style.ToLetCustomDialog);
        dialogBinding = DialogChangePasswordBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.92),
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        dialogBinding.btnCancel.setOnClickListener(v -> dismissChangePasswordDialog());
        dialogBinding.btnSavePassword.setOnClickListener(v -> {
            if (dialogBinding == null || dialogBinding.btnSavePassword.isLoading()) return;
            dialogBinding.alertBanner.hide();

            String currentPass = dialogBinding.fieldCurrentPassword.getText();
            String newPass = dialogBinding.fieldNewPassword.getText();
            String confirmPass = dialogBinding.fieldConfirmNewPassword.getText();

            String currentErr = currentPass.isEmpty() ? "Current password is required" : null;
            String newErr = InputValidator.validatePassword(newPass, 100);
            String confirmErr = InputValidator.validateConfirmPassword(newPass, confirmPass);

            dialogBinding.fieldCurrentPassword.setErrorMessage(currentErr);
            dialogBinding.fieldNewPassword.setErrorMessage(newErr);
            dialogBinding.fieldConfirmNewPassword.setErrorMessage(confirmErr);

            if (currentErr != null || newErr != null || confirmErr != null) {
                return;
            }

            viewModel.changePassword(currentPass, newPass);
        });

        dialog.setOnDismissListener(d -> dialogBinding = null);
        changePasswordDialog = dialog;
        dialog.show();
    }

    private void dismissChangePasswordDialog() {
        if (changePasswordDialog != null && changePasswordDialog.isShowing()) {
            changePasswordDialog.dismiss();
        }
        changePasswordDialog = null;
        dialogBinding = null;
    }

    @Override
    public void onDestroyView() {
        dismissChangePasswordDialog();
        super.onDestroyView();
        binding = null;
    }
}
