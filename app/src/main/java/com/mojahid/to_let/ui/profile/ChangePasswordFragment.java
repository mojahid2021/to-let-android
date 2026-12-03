package com.mojahid.to_let.ui.profile;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentChangePasswordBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class ChangePasswordFragment extends Fragment {

    private FragmentChangePasswordBinding binding;
    private ChangePasswordViewModel viewModel;
    private AppNavigator navigator;

    public static ChangePasswordFragment newInstance() {
        return new ChangePasswordFragment();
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
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ChangePasswordViewModel.class);

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.change_password_title),
                getString(R.string.account_title)
        );
        binding.btnCancel.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });
        binding.btnSavePassword.setOnClickListener(v -> submit());

        viewModel.getSaving().observe(getViewLifecycleOwner(), saving -> {
            boolean busy = Boolean.TRUE.equals(saving);
            binding.btnSavePassword.setLoading(busy);
            binding.btnCancel.setEnabled(!busy);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });
        viewModel.getPasswordChanged().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), getString(R.string.toast_password_changed_title), msg);
                if (navigator != null) navigator.navigateToLogin(msg);
            }
        });
        viewModel.getSessionExpired().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showWarning(requireContext(), getString(R.string.toast_session_expired_title), msg);
                if (navigator != null) navigator.navigateToLogin(msg);
            }
        });
    }

    private void submit() {
        if (binding.btnSavePassword.isLoading()) return;
        binding.alertBanner.hide();

        String currentPass = binding.fieldCurrentPassword.getText();
        String newPass = binding.fieldNewPassword.getText();
        String confirmPass = binding.fieldConfirmPassword.getText();

        String currentErr = currentPass.isEmpty() ? "Current password is required" : null;
        String newErr = InputValidator.validatePassword(newPass, 100);
        String confirmErr = InputValidator.validateConfirmPassword(newPass, confirmPass);

        binding.fieldCurrentPassword.setErrorMessage(currentErr);
        binding.fieldNewPassword.setErrorMessage(newErr);
        binding.fieldConfirmPassword.setErrorMessage(confirmErr);

        if (currentErr != null || newErr != null || confirmErr != null) {
            return;
        }
        viewModel.changePassword(currentPass, newPass);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
