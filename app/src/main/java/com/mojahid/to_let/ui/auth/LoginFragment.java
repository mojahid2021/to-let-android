package com.mojahid.to_let.ui.auth;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentLoginBinding;
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class LoginFragment extends Fragment {

    private static final String ARG_INFO_MESSAGE = "arg_info_message";

    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;
    private AuthNavigator navigator;

    public static LoginFragment newInstance(@Nullable String infoMessage) {
        LoginFragment fragment = new LoginFragment();
        Bundle args = new Bundle();
        args.putString(ARG_INFO_MESSAGE, infoMessage);
        fragment.setArguments(args);
        return fragment;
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
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        if (getArguments() != null) {
            String info = getArguments().getString(ARG_INFO_MESSAGE);
            if (info != null && !info.trim().isEmpty()) {
                binding.alertBanner.showSuccess(info);
            }
        }

        binding.fieldEmail.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldPassword.setImeOptions(EditorInfo.IME_ACTION_DONE);
        binding.fieldPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        PageHeaderView.bindBack(
                binding.pageHeader,
                getString(R.string.app_name),
                getString(R.string.login_button),
                v -> {
                    if (navigator != null) navigator.navigateBack();
                }
        );
        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.tvForgotPassword.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateToForgotPassword();
        });
        binding.tvGoToRegister.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateToRegister();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.btnLogin.setLoading(loading);
            binding.tvForgotPassword.setEnabled(!loading);
            binding.tvGoToRegister.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });

        viewModel.getLoginSuccess().observe(getViewLifecycleOwner(), event -> {
            if (event.getContentIfNotHandled() != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_welcome_back_title),
                        getString(R.string.toast_welcome_back_message)
                );
                if (navigator != null) {
                    navigator.navigateToProfile();
                }
            }
        });

        viewModel.getVerificationRequired().observe(getViewLifecycleOwner(), event -> {
            LoginViewModel.VerificationNavData data = event.getContentIfNotHandled();
            if (data != null) {
                if (data.message != null && !data.message.isEmpty()) {
                    CustomToast.showInfo(
                            requireContext(),
                            getString(R.string.toast_verification_needed_title),
                            data.message
                    );
                }
                if (navigator != null) {
                    navigator.navigateToVerifyOtp(data.phone, data.message, true);
                }
            }
        });
    }

    private void attemptLogin() {
        if (binding.btnLogin.isLoading()) return;
        binding.alertBanner.hide();

        String email = binding.fieldEmail.getTrimmedText();
        String password = binding.fieldPassword.getText();

        String emailErr = InputValidator.validateEmail(email);
        String passwordErr = password.isEmpty() ? "Password is required" : null;

        binding.fieldEmail.setErrorMessage(emailErr);
        binding.fieldPassword.setErrorMessage(passwordErr);

        if (emailErr != null || passwordErr != null) {
            return;
        }

        viewModel.login(email, password);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
