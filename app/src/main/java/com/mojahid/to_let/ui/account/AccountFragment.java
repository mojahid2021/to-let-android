package com.mojahid.to_let.ui.account;

import android.view.Gravity;
import android.widget.Button;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentAccountBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.info.InfoPage;
import com.mojahid.to_let.ui.shell.MainShellFragment;

/** Account tab: signed-in details, account settings, then the website's explore and company links. */
public class AccountFragment extends Fragment {

    private static final String SUPPORT_EMAIL = "hello@tolet.example";

    private FragmentAccountBinding binding;
    private AccountViewModel viewModel;
    private SessionManager sessionManager;

    public static AccountFragment newInstance() {
        return new AccountFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentAccountBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        viewModel.getLoggedOut().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), msg);
                render();
            }
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showError(requireContext(), msg);
            }
        });
        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Sign-in can finish on a pushed screen; re-read the session when this tab comes back.
        if (binding != null) {
            render();
        }
    }

    private AppNavigator navigator() {
        return (AppNavigator) requireActivity();
    }

    private void render() {
        if (binding == null || sessionManager == null) return;
        UserDto currentUser = sessionManager.hasToken() ? sessionManager.getUser() : null;
        String subtitle = currentUser != null && !currentUser.getFullName().isEmpty()
                ? currentUser.getFullName()
                : getString(R.string.header_account_guest);
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                getString(R.string.account_title),
                subtitle
        );
        LinearLayout container = binding.accountContainer;
        container.removeAllViews();

        if (sessionManager.hasToken()) {
            container.addView(buildUserCard(sessionManager.getUser()));
            addSectionLabel(container, R.string.account_section_yours);
            addRow(container, R.drawable.ic_dashboard, R.string.account_row_dashboard,
                    v -> navigator().switchShellTab(MainShellFragment.TAB_DASHBOARD));
            addRow(container, R.drawable.ic_person_outline, R.string.account_row_settings,
                    v -> navigator().openEditProfile());
            if (sessionManager.hasAnyPermission(PermissionConstants.AUTH_PASSWORD_UPDATE)) {
                addRow(container, R.drawable.ic_lock, R.string.account_row_password,
                        v -> navigator().openChangePassword());
            }
            if (sessionManager.hasAnyPermission(
                    PermissionConstants.USER_UPGRADE_REQUEST_CREATE,
                    PermissionConstants.USER_UPGRADE_REQUEST_VIEW)) {
                addRow(container, R.drawable.ic_shield_check, R.string.account_row_upgrade,
                        v -> navigator().openBecomeLandlord());
            }
            addRow(container, R.drawable.ic_logout, R.string.account_row_logout,
                    v -> viewModel.logout());
        } else {
            container.addView(buildSignInBlock());
        }

        addSectionLabel(container, R.string.account_section_explore);
        addRow(container, R.drawable.ic_search, R.string.account_row_explore,
                v -> navigator().switchShellTab(MainShellFragment.TAB_EXPLORE));
        addRow(container, R.drawable.ic_location_pin_outline, R.string.account_row_neighborhoods,
                v -> navigator().openNeighborhoods());
        addRow(container, R.drawable.ic_info_circle, R.string.account_row_how,
                v -> navigator().openInfoPage(InfoPage.HOW_IT_WORKS));
        addRow(container, R.drawable.ic_bookmark, R.string.account_row_saved,
                v -> navigator().switchShellTab(MainShellFragment.TAB_SAVED));
        addRow(container, R.drawable.ic_home_key, R.string.account_row_list_home,
                v -> navigator().openListYourHome());

        addSectionLabel(container, R.string.account_section_company);
        addRow(container, R.drawable.ic_info_circle, R.string.account_row_faq,
                v -> navigator().openInfoPage(InfoPage.FAQ));
        addRow(container, R.drawable.ic_brand_home, R.string.account_row_about,
                v -> navigator().openInfoPage(InfoPage.ABOUT));
        addRow(container, R.drawable.ic_sms, R.string.account_row_contact,
                v -> navigator().openContact());
        addRow(container, R.drawable.ic_document, R.string.account_row_terms,
                v -> navigator().openInfoPage(InfoPage.TERMS));
        addRow(container, R.drawable.ic_shield_check, R.string.account_row_privacy,
                v -> navigator().openInfoPage(InfoPage.PRIVACY));
        addRow(container, R.drawable.ic_email, R.string.account_row_email, v -> openSupportEmail());
    }

    private View buildUserCard(@Nullable UserDto user) {
        Context ctx = requireContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_tile);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int pad = UiKit.dp(ctx, 16);
        card.setPadding(pad, pad, pad, pad);

        TextView initials = new TextView(ctx);
        initials.setText(user != null ? user.getInitials() : "");
        initials.setBackgroundResource(R.drawable.bg_icon_disc);
        initials.setGravity(android.view.Gravity.CENTER);
        TextViewCompat.setTextAppearance(initials, R.style.ToLetSignSmall);
        int disc = UiKit.dp(ctx, 52);
        card.addView(initials, new LinearLayout.LayoutParams(disc, disc));

        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(UiKit.dp(ctx, 14));
        card.addView(text, textParams);

        TextView name = new TextView(ctx);
        name.setText(user != null ? user.getFullName() : "");
        TextViewCompat.setTextAppearance(name, R.style.ToLetTextSectionLabel);
        text.addView(name);

        TextView detail = new TextView(ctx);
        String phone = user != null && user.getPhone() != null ? user.getPhone() : "";
        detail.setText(phone);
        TextViewCompat.setTextAppearance(detail, R.style.ToLetTextCaption);
        text.addView(detail);

        return card;
    }

    private View buildSignInBlock() {
        Context ctx = requireContext();
        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackgroundResource(R.drawable.bg_tile);
        int pad = UiKit.dp(ctx, 18);
        block.setPadding(pad, pad, pad, pad);

        ImageView logo = new ImageView(ctx);
        logo.setImageResource(R.drawable.to_let_logo);
        logo.setAdjustViewBounds(true);
        logo.setScaleType(ImageView.ScaleType.FIT_START);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 48));
        logoParams.bottomMargin = UiKit.dp(ctx, 10);
        block.addView(logo, logoParams);

        TextView body = new TextView(ctx);
        body.setText(R.string.account_signed_out_body);
        TextViewCompat.setTextAppearance(body, R.style.ToLetTextBody);
        block.addView(body);

        Button login = UiKit.createButton(ctx, getString(R.string.account_btn_login),
                UiKit.ButtonStyle.PRIMARY, v -> navigator().navigateToLogin(null));
        LinearLayout.LayoutParams loginParams = (LinearLayout.LayoutParams) login.getLayoutParams();
        loginParams.topMargin = UiKit.dp(ctx, 16);
        block.addView(login);

        Button register = UiKit.createButton(ctx, getString(R.string.account_btn_register),
                UiKit.ButtonStyle.OUTLINE, v -> navigator().navigateToRegister());
        LinearLayout.LayoutParams registerParams = (LinearLayout.LayoutParams) register.getLayoutParams();
        registerParams.topMargin = UiKit.dp(ctx, 10);
        block.addView(register);

        return block;
    }

    private void addSectionLabel(@NonNull LinearLayout container, @StringRes int titleRes) {
        Context ctx = requireContext();
        TextView label = new TextView(ctx);
        label.setText(titleRes);
        TextViewCompat.setTextAppearance(label, R.style.ToLetTextOverline);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 24);
        params.bottomMargin = UiKit.dp(ctx, 8);
        container.addView(label, params);
    }

    private void addRow(
            @NonNull LinearLayout container,
            @DrawableRes int icon,
            @StringRes int titleRes,
            @NonNull View.OnClickListener onClick
    ) {
        Context ctx = requireContext();
        View row = UiKit.createRow(ctx, icon, getString(titleRes), null, onClick);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 8);
        container.addView(row, params);
    }

    private void openSupportEmail() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT_EMAIL));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            CustomToast.showError(requireContext(), SUPPORT_EMAIL);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
