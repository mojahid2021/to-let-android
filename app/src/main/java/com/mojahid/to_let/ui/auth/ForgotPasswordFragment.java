package com.mojahid.to_let.ui.auth;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentForgotPasswordBinding;
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private ForgotPasswordViewModel viewModel;
    private AuthNavigator navigator;

    public static ForgotPasswordFragment newInstance() {
        return new ForgotPasswordFragment();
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
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ForgotPasswordViewModel.class);

        binding.fieldPhone.setImeOptions(EditorInfo.IME_ACTION_DONE);
        binding.fieldPhone.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSendCode();
                return true;
            }
            return false;
        });

        binding.fieldOtpCode.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldNewPassword.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldConfirmNewPassword.setImeOptions(EditorInfo.IME_ACTION_DONE);
        binding.fieldConfirmNewPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptResetPassword();
                return true;
            }
            return false;
        });

        PageHeaderView.bindBack(
                binding.pageHeader,
                getString(R.string.forgot_step1_title),
                "Account recovery",
                v -> {
                    if (Boolean.TRUE.equals(viewModel.getCodeSentStep().getValue())) {
                        viewModel.backToPhoneStep();
                    } else if (navigator != null) {
                        navigator.navigateBack();
                    }
                }
        );
        binding.btnSendCode.setOnClickListener(v -> attemptSendCode());
        binding.btnResetPassword.setOnClickListener(v -> attemptResetPassword());
        binding.tvResendResetCode.setOnClickListener(v -> viewModel.resendResetCode());
        binding.tvChangePhone.setOnClickListener(v -> viewModel.backToPhoneStep());

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.btnSendCode.setLoading(loading);
            binding.btnResetPassword.setLoading(loading);
        });

        viewModel.getCodeSentStep().observe(getViewLifecycleOwner(), isStep2 -> {
            boolean step2 = Boolean.TRUE.equals(isStep2);
            binding.layoutStepRequest.setVisibility(step2 ? View.GONE : View.VISIBLE);
            binding.layoutStepReset.setVisibility(step2 ? View.VISIBLE : View.GONE);

            if (step2) {
                binding.tvForgotTitle.setText(R.string.reset_step2_title);
                String phone = viewModel.getTargetPhone().getValue();
                setResetSubtitleWithBoldPhone(phone != null ? phone : "");
            } else {
                binding.tvForgotTitle.setText(R.string.forgot_step1_title);
                binding.tvForgotSubtitle.setText(R.string.forgot_step1_subtitle);
            }
        });

        viewModel.getCooldownSeconds().observe(getViewLifecycleOwner(), seconds -> {
            int sec = seconds != null ? seconds : 0;
            if (sec > 0) {
                binding.tvResendResetCode.setEnabled(false);
                binding.tvResendResetCode.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
                binding.tvResendResetCode.setText(getString(R.string.resend_code_button) + " (" + sec + "s)");
            } else {
                binding.tvResendResetCode.setEnabled(true);
                binding.tvResendResetCode.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
                binding.tvResendResetCode.setText(R.string.resend_code_button);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });

        viewModel.getSuccessMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showInfo(msg);
                CustomToast.showInfo(
                        requireContext(),
                        getString(R.string.toast_reset_code_sent_title),
                        msg
                );
            }
        });

        viewModel.getResetSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_password_updated_title),
                        msg
                );
                if (navigator != null) {
                    navigator.navigateToLogin(msg);
                }
            }
        });
    }

    private void setResetSubtitleWithBoldPhone(@NonNull String phone) {
        String masked = InputValidator.maskPhone(phone);
        String full = getString(R.string.reset_step2_subtitle, masked);
        int start = full.indexOf(masked);
        if (start >= 0) {
            SpannableStringBuilder sb = new SpannableStringBuilder(full);
            int end = start + masked.length();
            sb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(
                    new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_primary)),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            binding.tvForgotSubtitle.setText(sb);
        } else {
            binding.tvForgotSubtitle.setText(full);
        }
    }

    private void attemptSendCode() {
        if (binding.btnSendCode.isLoading()) return;
        binding.alertBanner.hide();

        String normalizedPhone = InputValidator.normalizePhone(binding.fieldPhone.getText());
        String phoneErr = InputValidator.validatePhone(normalizedPhone);
        binding.fieldPhone.setErrorMessage(phoneErr);
        if (phoneErr != null) return;

        viewModel.requestResetCode(normalizedPhone);
    }

    private void attemptResetPassword() {
        if (binding.btnResetPassword.isLoading()) return;
        binding.alertBanner.hide();

        String otp = binding.fieldOtpCode.getTrimmedText();
        String newPass = binding.fieldNewPassword.getText();
        String confirmPass = binding.fieldConfirmNewPassword.getText();

        String otpErr = InputValidator.validateOtp(otp);
        String passErr = InputValidator.validatePassword(newPass, 100);
        String confirmErr = InputValidator.validateConfirmPassword(newPass, confirmPass);

        binding.fieldOtpCode.setErrorMessage(otpErr);
        binding.fieldNewPassword.setErrorMessage(passErr);
        binding.fieldConfirmNewPassword.setErrorMessage(confirmErr);

        if (otpErr != null || passErr != null || confirmErr != null) {
            return;
        }

        viewModel.resetPassword(otp, newPass);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
