package com.mojahid.to_let.ui.account;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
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
import com.mojahid.to_let.ui.common.FullBleedStatusBar;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Objects;

/**
 * Authenticated profile tab featuring a full-bleed cerulean hero, completion ring avatar,
 * rounded section cards with tinted inner tiles, and gradient action pill.
 */
public class AccountFragment extends Fragment implements FullBleedStatusBar {

    private FragmentAccountBinding binding;
    private AccountViewModel viewModel;
    private SessionManager sessionManager;
    private AppCompatButton signOutButton;
    @Nullable
    private Typeface fontRegular;
    @Nullable
    private Typeface fontBold;
    @Nullable
    private String lastRenderedSignature;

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
        ToLetApplication app = (ToLetApplication) requireActivity().getApplication();
        sessionManager = app.getSessionManager();
        if (!sessionManager.hasToken()) {
            redirectToHome();
            return;
        }

        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        fontRegular = ResourcesCompat.getFont(requireContext(), R.font.archivo);
        fontBold = ResourcesCompat.getFont(requireContext(), R.font.archivo_bold);

        final int baseTopPadding = binding.layoutProfileHero.getPaddingTop();
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(
                requireActivity().getWindow().getDecorView()
        );
        if (rootInsets != null) {
            int top = rootInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            binding.layoutProfileHero.setPadding(
                    binding.layoutProfileHero.getPaddingLeft(),
                    baseTopPadding + top,
                    binding.layoutProfileHero.getPaddingRight(),
                    binding.layoutProfileHero.getPaddingBottom()
            );
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutProfileHero, (v, insets) -> {
            Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(
                    v.getPaddingLeft(),
                    baseTopPadding + statusBars.top,
                    v.getPaddingRight(),
                    v.getPaddingBottom()
            );
            return insets;
        });

        UiKit.attachPressScale(binding.btnProfileMenu);
        UiKit.attachPressScale(binding.btnProfileSettings);
        UiKit.attachPressScale(binding.btnEditName);

        binding.btnProfileMenu.setOnClickListener(v -> navigator().openDrawerMenu());
        binding.btnProfileSettings.setOnClickListener(v -> navigator().openEditProfile());
        binding.btnEditName.setOnClickListener(v -> navigator().openEditProfile());

        viewModel.getProfile().observe(getViewLifecycleOwner(), user -> {
            if (binding != null && sessionManager.hasToken()) {
                render(user != null ? user : sessionManager.getUser());
            }
        });
        app.getSessionEventBus().getSessionVersion().observe(getViewLifecycleOwner(), version -> {
            if (binding != null && sessionManager.hasToken() && version != null && version > 0) {
                render(sessionManager.getUser());
            }
        });
        viewModel.getLoggingOut().observe(getViewLifecycleOwner(), loggingOut -> {
            if (signOutButton != null) {
                boolean busy = Objects.equals(Boolean.TRUE, loggingOut);
                signOutButton.setEnabled(!busy);
                signOutButton.setAlpha(busy ? 0.6f : 1f);
            }
        });
        viewModel.getLoggedOut().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), msg);
                redirectToHome();
            }
        });
        viewModel.getSessionExpired().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showWarning(
                        requireContext(),
                        getString(R.string.toast_session_expired_title),
                        msg
                );
                navigator().navigateToLogin(msg);
            }
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showError(requireContext(), msg);
            }
        });

        render(sessionManager.getUser());
        viewModel.refreshProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (sessionManager == null) return;
        if (!sessionManager.hasToken()) {
            redirectToHome();
            return;
        }
        if (binding != null) {
            viewModel.refreshProfile();
        }
    }

    private void redirectToHome() {
        if (getActivity() instanceof AppNavigator) {
            navigator().switchShellTab(MainShellFragment.TAB_HOME);
        }
    }

    private AppNavigator navigator() {
        return (AppNavigator) requireActivity();
    }

    private void render(@Nullable UserDto user) {
        if (binding == null || sessionManager == null || !sessionManager.hasToken()) return;

        int savedCount = sessionManager.getSavedPropertyIds().size();
        String signature = buildRenderSignature(user, savedCount);
        if (Objects.equals(lastRenderedSignature, signature)) {
            return;
        }
        lastRenderedSignature = signature;

        bindHeroIdentity(user);

        LinearLayout container = binding.accountContainer;
        container.removeAllViews();

        boolean canEditProfile = sessionManager.hasAnyPermission(
                PermissionConstants.USER_PROFILE_UPDATE,
                PermissionConstants.USER_PROFILE_VIEW
        );
        binding.btnProfileSettings.setVisibility(canEditProfile ? View.VISIBLE : View.GONE);
        binding.btnEditName.setVisibility(canEditProfile ? View.VISIBLE : View.GONE);

        // Section 1: Account Details (direct single cards on canvas, no outer background card)
        addSectionHeader(container, R.string.profile_section_details, false);
        String fullName = user != null ? user.getFullName() : "";
        String phone = user != null && !TextUtils.isEmpty(user.getPhone()) ? user.getPhone() : "";
        String personalSub;
        if (!fullName.isEmpty() && !phone.isEmpty()) {
            personalSub = getString(R.string.profile_member_since_status, fullName, phone);
        } else if (!phone.isEmpty()) {
            personalSub = phone;
        } else if (!fullName.isEmpty()) {
            personalSub = fullName;
        } else {
            personalSub = getString(R.string.profile_row_phone_missing);
        }
        addRowCard(
                container,
                R.drawable.ic_person_outline,
                getString(R.string.profile_personal_details),
                personalSub,
                canEditProfile ? R.drawable.ic_edit : R.drawable.ic_person_outline,
                R.color.text_muted,
                false,
                canEditProfile ? v -> navigator().openEditProfile() : null
        );

        String emailAddress = user != null && !TextUtils.isEmpty(user.getEmail())
                ? user.getEmail()
                : "";
        boolean verified = user != null && user.isVerified();
        String verifiedLabel = getString(verified ? R.string.verified_badge : R.string.unverified_badge);
        String emailSub = !emailAddress.isEmpty()
                ? getString(R.string.profile_member_since_status, emailAddress, verifiedLabel)
                : verifiedLabel;
        addRowCard(
                container,
                R.drawable.ic_email,
                getString(R.string.profile_row_email_verified),
                emailSub,
                verified ? R.drawable.ic_check_circle : R.drawable.ic_warning_circle,
                verified ? R.color.status_success : R.color.status_warning,
                true,
                canEditProfile ? v -> navigator().openEditProfile() : null
        );

        String createdAtFormatted = user != null && !TextUtils.isEmpty(user.getCreatedAt())
                ? DateTimeUtils.formatDateShort(user.getCreatedAt())
                : "";
        if (!createdAtFormatted.isEmpty() && !"-".equals(createdAtFormatted)) {
            boolean active = user.isActive();
            String statusLabel = getString(active ? R.string.profile_status_active : R.string.profile_status_inactive);
            addRowCard(
                    container,
                    R.drawable.ic_calendar_outline,
                    getString(R.string.member_since_title),
                    getString(R.string.profile_member_since_status, createdAtFormatted, statusLabel),
                    R.drawable.ic_shield_check,
                    active ? R.color.status_success : R.color.status_warning,
                    true,
                    null
            );
        }

        if (sessionManager.hasAnyPermission(PermissionConstants.AUTH_PASSWORD_UPDATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_lock,
                    getString(R.string.account_row_password),
                    getString(R.string.profile_row_password_sub),
                    R.drawable.ic_edit,
                    R.color.text_muted,
                    true,
                    v -> navigator().openChangePassword()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.USER_TENANT_VERIFICATION_CREATE,
                PermissionConstants.USER_TENANT_VERIFICATION_VIEW)) {
            addRowCard(
                    container,
                    R.drawable.ic_shield_check,
                    getString(R.string.account_row_tenant_verification),
                    getString(R.string.profile_row_tenant_verification_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openTenantVerification()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.USER_DATA_EXPORT,
                PermissionConstants.USER_ACCOUNT_DELETE)) {
            addRowCard(
                    container,
                    R.drawable.ic_document,
                    getString(R.string.account_row_data),
                    getString(R.string.profile_row_data_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openAccountData()
            );
        }

        boolean canManageProperties = sessionManager.hasAnyPermission(
                PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                PermissionConstants.PROPERTY_CREATE
        );
        boolean canUpgradeLandlord = sessionManager.hasAnyPermission(
                PermissionConstants.USER_UPGRADE_REQUEST_CREATE,
                PermissionConstants.USER_UPGRADE_REQUEST_VIEW
        );
        if (canUpgradeLandlord) {
            addRowCard(
                    container,
                    R.drawable.ic_shield_check,
                    getString(R.string.account_row_upgrade),
                    getString(R.string.profile_row_upgrade_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openBecomeLandlord()
            );
        }

        if (canManageProperties) {
            if (sessionManager.hasPermission(PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW)) {
                addGradientCta(container, R.string.profile_cta_manage_buildings,
                        v -> navigator().openMyProperties());
            } else {
                addGradientCta(container, R.string.dashboard_landlord_btn_create,
                        v -> navigator().openBuildingEditor(null));
            }
        } else if (canUpgradeLandlord) {
            addGradientCta(container, R.string.profile_cta_rent_out,
                    v -> navigator().openBecomeLandlord());
        } else if (canEditProfile) {
            addGradientCta(container, R.string.profile_cta_edit,
                    v -> navigator().openEditProfile());
        }

        // Section 2: My Activity (strictly permission-gated workspace links + public browse links)
        addSectionHeader(container, R.string.profile_section_activity, true);
        addRowCard(
                container,
                R.drawable.ic_dashboard,
                getString(R.string.account_row_dashboard),
                getString(R.string.profile_row_dashboard_sub),
                R.drawable.ic_chevron_right,
                R.color.text_muted,
                false,
                v -> navigator().openDashboard()
        );

        if (sessionManager.hasAnyPermission(
                PermissionConstants.TOUR_MY_REQUESTS_VIEW,
                PermissionConstants.TOUR_LANDLORD_INBOX_VIEW,
                PermissionConstants.TOUR_REQUEST_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_calendar_outline,
                    getString(R.string.dashboard_tile_tours),
                    getString(R.string.dashboard_sub_tours_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openTourRequests()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW,
                PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW,
                PermissionConstants.BOOKING_APPLICATION_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_document,
                    getString(R.string.dashboard_tile_applications),
                    getString(R.string.dashboard_sub_apps_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openApplications()
            );
        }

        if (canManageProperties) {
            addRowCard(
                    container,
                    R.drawable.ic_buildings,
                    getString(R.string.dashboard_tile_properties),
                    getString(R.string.dashboard_sub_properties_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openMyProperties()
            );
        }

        if (sessionManager.hasPermission(PermissionConstants.DASHBOARD_LANDLORD_VIEW)) {
            addRowCard(
                    container,
                    R.drawable.ic_dashboard,
                    getString(R.string.landlord_dashboard_title),
                    getString(R.string.dashboard_row_landlord_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openLandlordSummary()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.BILL_MY_BILLS_VIEW,
                PermissionConstants.BILL_BILL_VIEW,
                PermissionConstants.BILL_SUMMARY_VIEW,
                PermissionConstants.BILL_RENTAL_VIEW,
                PermissionConstants.BILL_RENT_GENERATE,
                PermissionConstants.BILL_BILL_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_document_check,
                    getString(R.string.dashboard_tile_bills),
                    getString(R.string.profile_row_bills_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openBills()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.DEPOSIT_MY_VIEW,
                PermissionConstants.DEPOSIT_VIEW,
                PermissionConstants.DEPOSIT_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_key,
                    getString(R.string.deposits_title),
                    getString(R.string.dashboard_row_deposits_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openDeposits()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW,
                PermissionConstants.MAINTENANCE_PROPERTY_REQUESTS_VIEW,
                PermissionConstants.MAINTENANCE_REQUEST_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_settings,
                    getString(R.string.maintenance_title),
                    getString(R.string.dashboard_row_maintenance_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openMaintenance()
            );
        }

        if (sessionManager.hasAnyPermission(
                PermissionConstants.INQUIRY_MY_THREADS_VIEW,
                PermissionConstants.INQUIRY_THREAD_CREATE)) {
            addRowCard(
                    container,
                    R.drawable.ic_messages,
                    getString(R.string.dashboard_tile_inquiries),
                    getString(R.string.dashboard_sub_inquiries_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openInquiries()
            );
        }

        if (sessionManager.hasPermission(PermissionConstants.NOTIFICATION_MY_NOTIFICATIONS_VIEW)) {
            addRowCard(
                    container,
                    R.drawable.ic_bell,
                    getString(R.string.notifications_title),
                    getString(R.string.dashboard_row_notifications_default),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openNotifications()
            );
        }

        if (sessionManager.hasPermission(PermissionConstants.SEARCH_SAVED_SEARCH_VIEW)) {
            addRowCard(
                    container,
                    R.drawable.ic_search,
                    getString(R.string.saved_searches_title),
                    getString(R.string.dashboard_row_saved_searches_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openSavedSearches()
            );
        }

        if (sessionManager.hasPermission(PermissionConstants.REVIEW_RECEIVED_VIEW)) {
            addRowCard(
                    container,
                    R.drawable.ic_check_circle,
                    getString(R.string.reviews_received_title),
                    getString(R.string.dashboard_row_reviews_sub),
                    R.drawable.ic_chevron_right,
                    R.color.text_muted,
                    true,
                    v -> navigator().openReviewsReceived()
            );
        }

        String savedSub = savedCount > 0
                ? getResources().getQuantityString(R.plurals.profile_saved_count_sub, savedCount, savedCount)
                : getString(R.string.profile_row_saved_empty_sub);
        addRowCard(
                container,
                R.drawable.ic_heart_filled,
                getString(R.string.account_row_saved),
                savedSub,
                R.drawable.ic_chevron_right,
                R.color.text_muted,
                true,
                v -> navigator().switchShellTab(MainShellFragment.TAB_SAVED)
        );
        addRowCard(
                container,
                R.drawable.ic_map,
                getString(R.string.account_row_map),
                getString(R.string.profile_row_map_sub),
                R.drawable.ic_chevron_right,
                R.color.text_muted,
                true,
                v -> navigator().switchShellTab(MainShellFragment.TAB_MAPS)
        );
        addRowCard(
                container,
                R.drawable.ic_search,
                getString(R.string.account_row_explore),
                getString(R.string.profile_row_explore_sub),
                R.drawable.ic_chevron_right,
                R.color.text_muted,
                true,
                v -> navigator().switchShellTab(MainShellFragment.TAB_EXPLORE)
        );

        // Sign out button below cards
        signOutButton = createSignOutButton();
        container.addView(signOutButton);
        boolean busy = Objects.equals(Boolean.TRUE, viewModel.getLoggingOut().getValue());
        signOutButton.setEnabled(!busy);
        signOutButton.setAlpha(busy ? 0.6f : 1f);
    }

    @NonNull
    private String buildRenderSignature(@Nullable UserDto user, int savedCount) {
        String permsKey = String.valueOf(sessionManager.getPermissions());
        if (user == null) {
            return "null|" + savedCount + "|" + permsKey;
        }
        return user.getId()
                + "|" + user.getFullName()
                + "|" + user.getEmail()
                + "|" + user.getPhone()
                + "|" + user.isVerified()
                + "|" + user.isActive()
                + "|" + user.getCreatedAt()
                + "|" + savedCount
                + "|" + permsKey;
    }

    private boolean hasLandlordPermissions() {
        return sessionManager.hasAnyPermission(
                PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                PermissionConstants.PROPERTY_CREATE,
                PermissionConstants.DASHBOARD_LANDLORD_VIEW
        );
    }

    @NonNull
    private AppCompatButton createSignOutButton() {
        Context ctx = requireContext();
        AppCompatButton btn = new AppCompatButton(ctx);
        btn.setText(R.string.logout_button);
        btn.setAllCaps(false);
        btn.setTextSize(14);
        btn.setTextColor(ContextCompat.getColor(ctx, R.color.status_error));
        btn.setBackgroundResource(R.drawable.bg_button_danger);
        btn.setGravity(Gravity.CENTER);
        btn.setStateListAnimator(null);
        if (fontBold != null) btn.setTypeface(fontBold);
        btn.setOnClickListener(v -> viewModel.logout());
        UiKit.attachPressScale(btn);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiKit.dp(ctx, 48)
        );
        params.topMargin = UiKit.dp(ctx, 18);
        btn.setLayoutParams(params);
        return btn;
    }

    private void bindHeroIdentity(@Nullable UserDto user) {
        String initials = user != null ? user.getInitials() : "U";
        binding.tvProfileInitials.setText(initials);

        String fullName = user != null ? user.getFullName() : "";
        binding.tvProfileName.setText(!fullName.isEmpty() ? fullName : getString(R.string.account_title));

        String subtitle;
        if (user != null && !TextUtils.isEmpty(user.getEmail())) {
            subtitle = user.getEmail();
        } else if (user != null && !TextUtils.isEmpty(user.getPhone())) {
            subtitle = user.getPhone();
        } else {
            subtitle = "";
        }
        binding.tvProfileEmail.setText(subtitle);
        binding.tvProfileEmail.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);

        int completion = computeCompletionPercent(user);
        binding.tvCompletionBadge.setText(getString(R.string.profile_completion_format, completion));

        boolean verified = user != null && user.isVerified();
        binding.tvBadgeVerified.setText(verified ? R.string.verified_badge : R.string.unverified_badge);
        binding.tvBadgeVerified.setBackgroundResource(verified ? R.drawable.bg_pill_mint : R.drawable.bg_pill_amber);
        binding.tvBadgeVerified.setTextColor(ContextCompat.getColor(
                requireContext(),
                verified ? R.color.status_success_dark : R.color.status_warning_dark
        ));

        if (hasLandlordPermissions()) {
            binding.tvBadgeRole.setText(R.string.drawer_role_landlord);
        } else {
            binding.tvBadgeRole.setText(R.string.drawer_role_tenant);
        }
    }

    private int computeCompletionPercent(@Nullable UserDto user) {
        if (user == null) return 0;
        int score = 0;
        if (!TextUtils.isEmpty(user.getFirstName())) score += 20;
        if (!TextUtils.isEmpty(user.getLastName())) score += 20;
        if (!TextUtils.isEmpty(user.getEmail())) score += 20;
        if (!TextUtils.isEmpty(user.getPhone())) score += 20;
        if (user.isVerified()) score += 20;
        return score;
    }

    private void addSectionHeader(
            @NonNull LinearLayout container,
            @StringRes int titleRes,
            boolean withTopMargin
    ) {
        Context ctx = requireContext();
        TextView header = new TextView(ctx);
        header.setText(titleRes);
        header.setTextSize(14);
        header.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        if (fontBold != null) header.setTypeface(fontBold);

        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        if (withTopMargin) {
            headerParams.topMargin = UiKit.dp(ctx, 20);
        }
        headerParams.bottomMargin = UiKit.dp(ctx, 10);
        headerParams.setMarginStart(UiKit.dp(ctx, 4));
        container.addView(header, headerParams);
    }

    private void addRowCard(
            @NonNull LinearLayout container,
            @DrawableRes int leadingIconRes,
            @NonNull String title,
            @Nullable String subtitle,
            @DrawableRes int trailingIconRes,
            @ColorRes int trailingTintRes,
            boolean withTopGap,
            @Nullable View.OnClickListener onClick
    ) {
        Context ctx = requireContext();

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_tile);
        int hPad = UiKit.dp(ctx, 14);
        int vPad = UiKit.dp(ctx, 12);
        row.setPadding(hPad, vPad, hPad, vPad);
        if (onClick != null) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(onClick);
            UiKit.attachPressScale(row);
        }

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        if (withTopGap) {
            rowParams.topMargin = UiKit.dp(ctx, 8);
        }

        FrameLayout iconDisc = new FrameLayout(ctx);
        int discSize = UiKit.dp(ctx, 38);
        iconDisc.setLayoutParams(new LinearLayout.LayoutParams(discSize, discSize));
        iconDisc.setBackgroundResource(R.drawable.bg_icon_disc);

        ImageView leading = new ImageView(ctx);
        int iconSize = UiKit.dp(ctx, 18);
        FrameLayout.LayoutParams leadingParams = new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER);
        leading.setLayoutParams(leadingParams);
        leading.setImageResource(leadingIconRes);
        leading.setColorFilter(ContextCompat.getColor(ctx, R.color.brand_primary));
        iconDisc.addView(leading);
        row.addView(iconDisc);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        textParams.setMarginStart(UiKit.dp(ctx, 12));
        textParams.setMarginEnd(UiKit.dp(ctx, 8));
        textCol.setLayoutParams(textParams);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(14);
        titleView.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        if (fontBold != null) titleView.setTypeface(fontBold);
        textCol.addView(titleView);

        if (!TextUtils.isEmpty(subtitle)) {
            TextView subView = new TextView(ctx);
            subView.setText(subtitle);
            subView.setTextSize(12);
            subView.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            subView.setMaxLines(2);
            subView.setEllipsize(TextUtils.TruncateAt.END);
            if (fontRegular != null) subView.setTypeface(fontRegular);
            LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            subParams.topMargin = UiKit.dp(ctx, 2);
            textCol.addView(subView, subParams);
        }
        row.addView(textCol);

        ImageView trailing = new ImageView(ctx);
        int trailingSize = UiKit.dp(ctx, 18);
        trailing.setLayoutParams(new LinearLayout.LayoutParams(trailingSize, trailingSize));
        trailing.setImageResource(trailingIconRes);
        trailing.setColorFilter(ContextCompat.getColor(ctx, trailingTintRes));
        row.addView(trailing);

        container.addView(row, rowParams);
    }

    private void addGradientCta(
            @NonNull LinearLayout container,
            @StringRes int labelRes,
            @NonNull View.OnClickListener onClick
    ) {
        Context ctx = requireContext();
        AppCompatButton cta = new AppCompatButton(ctx);
        cta.setText(labelRes);
        cta.setAllCaps(false);
        cta.setTextSize(14);
        cta.setTextColor(ContextCompat.getColor(ctx, R.color.text_on_brand));
        cta.setBackgroundResource(R.drawable.bg_profile_cta_pill);
        cta.setGravity(Gravity.CENTER);
        cta.setStateListAnimator(null);
        if (fontBold != null) cta.setTypeface(fontBold);
        cta.setOnClickListener(onClick);
        UiKit.attachPressScale(cta);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiKit.dp(ctx, 48)
        );
        params.topMargin = UiKit.dp(ctx, 14);
        container.addView(cta, params);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        lastRenderedSignature = null;
        signOutButton = null;
        binding = null;
    }
}
