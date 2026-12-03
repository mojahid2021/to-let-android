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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentVerifyOtpBinding;
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class VerifyOtpFragment extends Fragment {

    private static final String ARG_PHONE = "arg_phone";
    private static final String ARG_INFO_MESSAGE = "arg_info_message";
    private static final String ARG_START_COOLDOWN = "arg_start_cooldown";

    private FragmentVerifyOtpBinding binding;
    private VerifyOtpViewModel viewModel;
    private AuthNavigator navigator;
    private String phone = "";

    public static VerifyOtpFragment newInstance(
            @NonNull String phone,
            @Nullable String infoMessage,
            boolean startCooldown
    ) {
        VerifyOtpFragment fragment = new VerifyOtpFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PHONE, phone);
        args.putString(ARG_INFO_MESSAGE, infoMessage);
        args.putBoolean(ARG_START_COOLDOWN, startCooldown);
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
        binding = FragmentVerifyOtpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(VerifyOtpViewModel.class);

        if (getArguments() != null) {
            phone = getArguments().getString(ARG_PHONE, "");
            String info = getArguments().getString(ARG_INFO_MESSAGE);
            if (info != null && !info.trim().isEmpty()) {
                binding.alertBanner.showInfo(info);
            }
            if (savedInstanceState == null && getArguments().getBoolean(ARG_START_COOLDOWN, false)) {
                viewModel.startCooldown();
            }
        }

        setupSubtitleWithBoldPhone();

        PageHeaderView.bindBack(
                binding.pageHeader,
                getString(R.string.verify_otp_title),
                "Step 2 of 2",
                v -> {
                    if (navigator != null) navigator.navigateBack();
                }
        );
        binding.layoutChangeNumber.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });
        binding.btnVerifyOtp.setOnClickListener(v -> attemptVerify());
        binding.layoutResendAction.setOnClickListener(v -> {
            if (!phone.isEmpty()) {
                viewModel.resendOtp(phone);
            }
        });

        observeViewModel();
    }

    private void setupSubtitleWithBoldPhone() {
        String masked = InputValidator.maskPhone(phone);
        String full = getString(R.string.verify_otp_subtitle, masked);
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
            binding.tvVerifySubtitle.setText(sb);
        } else {
            binding.tvVerifySubtitle.setText(full);
        }
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading ->
                binding.btnVerifyOtp.setLoading(Boolean.TRUE.equals(isLoading))
        );

        viewModel.getResending().observe(getViewLifecycleOwner(), isResending ->
                updateResendUi(viewModel.getCooldownSeconds().getValue(), Boolean.TRUE.equals(isResending))
        );

        viewModel.getCooldownSeconds().observe(getViewLifecycleOwner(), seconds ->
                updateResendUi(seconds, Boolean.TRUE.equals(viewModel.getResending().getValue()))
        );

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
                binding.otpCodeView.setErrorMessage(null);
            }
        });

        viewModel.getSuccessMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showSuccess(msg);
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_code_sent_title),
                        msg
                );
            }
        });

        viewModel.getVerifySuccess().observe(getViewLifecycleOwner(), event -> {
            if (event.getContentIfNotHandled() != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_phone_verified_title),
                        getString(R.string.toast_phone_verified_message)
                );
                if (navigator != null) {
                    navigator.navigateToProfile();
                }
            }
        });
    }

    private void updateResendUi(@Nullable Integer secondsRemaining, boolean isResending) {
        int sec = secondsRemaining != null ? secondsRemaining : 0;
        int muted = ContextCompat.getColor(requireContext(), R.color.text_muted);
        int active = ContextCompat.getColor(requireContext(), R.color.brand_primary);

        if (isResending) {
            binding.tvResendInfo.setText(R.string.resend_code_sending);
            binding.layoutResendAction.setEnabled(false);
            binding.tvResendOtp.setEnabled(false);
            binding.tvResendOtp.setTextColor(muted);
            binding.ivResendIcon.setColorFilter(muted);
            binding.tvResendOtp.setText(R.string.resend_code_button);
        } else if (sec > 0) {
            binding.tvResendInfo.setText(getString(R.string.resend_waiting_info, sec));
            binding.layoutResendAction.setEnabled(false);
            binding.tvResendOtp.setEnabled(false);
            binding.tvResendOtp.setTextColor(muted);
            binding.ivResendIcon.setColorFilter(muted);
            binding.tvResendOtp.setText(R.string.resend_code_button);
        } else {
            binding.tvResendInfo.setText(R.string.resend_ready_info);
            binding.layoutResendAction.setEnabled(true);
            binding.tvResendOtp.setEnabled(true);
            binding.tvResendOtp.setTextColor(active);
            binding.ivResendIcon.setColorFilter(active);
            binding.tvResendOtp.setText(R.string.resend_code_button);
        }
    }

    private void attemptVerify() {
        if (binding.btnVerifyOtp.isLoading()) return;
        binding.alertBanner.hide();

        String code = binding.otpCodeView.getCode();
        String otpError = InputValidator.validateOtp(code);
        binding.otpCodeView.setErrorMessage(otpError);
        if (otpError != null) {
            return;
        }

        viewModel.verifyOtp(phone, code);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
