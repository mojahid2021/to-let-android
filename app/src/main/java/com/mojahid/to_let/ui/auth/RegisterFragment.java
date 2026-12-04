package com.mojahid.to_let.ui.auth;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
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
import com.mojahid.to_let.data.remote.dto.RegisterResponse;
import com.mojahid.to_let.databinding.FragmentRegisterBinding;
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private RegisterViewModel viewModel;
    private AuthNavigator navigator;
    @Nullable
    private String termsUrl;
    @Nullable
    private String privacyUrl;

    public static RegisterFragment newInstance() {
        return new RegisterFragment();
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
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        setupTermsNotice();

        binding.fieldFirstName.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldLastName.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldEmail.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldPhone.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldPassword.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        binding.fieldConfirmPassword.setImeOptions(EditorInfo.IME_ACTION_DONE);
        binding.fieldConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });

        PageHeaderView.bindBack(
                binding.pageHeader,
                getString(R.string.account_btn_register),
                "Step 1 of 2",
                v -> {
                    if (navigator != null) navigator.navigateBack();
                }
        );
        binding.btnRegister.setOnClickListener(v -> attemptRegister());

        observeViewModel();
    }

    private void setupTermsNotice() {
        int linkColor = ContextCompat.getColor(requireContext(), R.color.brand_primary);
        String prefix = getString(R.string.terms_prefix);
        String terms = getString(R.string.terms_link);
        String and = getString(R.string.terms_and);
        String privacy = getString(R.string.privacy_link);
        String suffix = getString(R.string.terms_suffix);

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(prefix);
        int termsStart = sb.length();
        sb.append(terms);
        int termsEnd = sb.length();
        sb.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                if (!openLegalLink(termsUrl)) {
                    CustomToast.showInfo(
                            requireContext(),
                            getString(R.string.toast_terms_info_title),
                            getString(R.string.toast_terms_info_message)
                    );
                }
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(linkColor);
                ds.setUnderlineText(false);
            }
        }, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(linkColor), termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        sb.append(and);
        int privacyStart = sb.length();
        sb.append(privacy);
        int privacyEnd = sb.length();
        sb.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                if (!openLegalLink(privacyUrl)) {
                    CustomToast.showInfo(
                            requireContext(),
                            getString(R.string.toast_privacy_info_title),
                            getString(R.string.toast_privacy_info_message)
                    );
                }
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(linkColor);
                ds.setUnderlineText(false);
            }
        }, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(linkColor), privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(suffix);

        binding.tvTermsNotice.setText(sb);
        binding.tvTermsNotice.setMovementMethod(LinkMovementMethod.getInstance());
        binding.tvTermsNotice.setHighlightColor(Color.TRANSPARENT);
    }

    private boolean openLegalLink(@Nullable String url) {
        if (url == null || url.isEmpty()) return false;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private void observeViewModel() {
        viewModel.getLegal().observe(getViewLifecycleOwner(), legal -> {
            termsUrl = legal.getTermsUrl();
            privacyUrl = legal.getPrivacyUrl();
        });
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading ->
                binding.btnRegister.setLoading(Boolean.TRUE.equals(isLoading))
        );

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });

        viewModel.getRegisterSuccess().observe(getViewLifecycleOwner(), event -> {
            RegisterResponse res = event.getContentIfNotHandled();
            if (res != null) {
                if (res.getMessage() != null && !res.getMessage().isEmpty()) {
                    CustomToast.showSuccess(
                            requireContext(),
                            getString(R.string.toast_code_sent_title),
                            res.getMessage()
                    );
                }
                if (navigator != null) {
                    String normalizedInputPhone = InputValidator.normalizePhone(binding.fieldPhone.getText());
                    String phone = res.getPhone() != null && !res.getPhone().isEmpty()
                            ? res.getPhone()
                            : normalizedInputPhone;
                    navigator.navigateToVerifyOtp(phone, res.getMessage(), true);
                }
            }
        });
    }

    private void attemptRegister() {
        if (binding.btnRegister.isLoading()) return;
        binding.alertBanner.hide();

        String firstName = binding.fieldFirstName.getTrimmedText();
        String lastName = binding.fieldLastName.getTrimmedText();
        String email = binding.fieldEmail.getTrimmedText();
        String normalizedPhone = InputValidator.normalizePhone(binding.fieldPhone.getText());
        String password = binding.fieldPassword.getText();
        String confirmPassword = binding.fieldConfirmPassword.getText();

        String firstErr = InputValidator.validateName(firstName, "First name");
        String lastErr = InputValidator.validateName(lastName, "Last name");
        String emailErr = InputValidator.validateEmail(email);
        String phoneErr = InputValidator.validatePhone(normalizedPhone);
        String passErr = InputValidator.validatePassword(password, 100);
        String confirmErr = InputValidator.validateConfirmPassword(password, confirmPassword);

        binding.fieldFirstName.setErrorMessage(firstErr);
        binding.fieldLastName.setErrorMessage(lastErr);
        binding.fieldEmail.setErrorMessage(emailErr);
        binding.fieldPhone.setErrorMessage(phoneErr);
        binding.fieldPassword.setErrorMessage(passErr);
        binding.fieldConfirmPassword.setErrorMessage(confirmErr);

        if (firstErr != null || lastErr != null || emailErr != null
                || phoneErr != null || passErr != null || confirmErr != null) {
            return;
        }

        viewModel.register(firstName, lastName, email, normalizedPhone, password);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
