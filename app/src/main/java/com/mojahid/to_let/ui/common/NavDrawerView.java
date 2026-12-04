package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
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
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mojahid.to_let.BuildConfig;
import com.mojahid.to_let.R;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.ViewNavDrawerBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.info.InfoPage;
import com.mojahid.to_let.ui.shell.MainShellFragment;

/** Redesigned side navigation drawer matching To-Let's warm canvas & floating card language. */
public class NavDrawerView extends LinearLayout {

    public interface DrawerHost {
        void closeDrawer();
    }

    private final ViewNavDrawerBinding binding;
    private final Typeface fontRegular;
    private final Typeface fontBold;

    public NavDrawerView(@NonNull Context context) {
        this(context, null);
    }

    public NavDrawerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public NavDrawerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(VERTICAL);
        binding = ViewNavDrawerBinding.inflate(LayoutInflater.from(context), this, true);
        fontRegular = ResourcesCompat.getFont(context, R.font.archivo);
        fontBold = ResourcesCompat.getFont(context, R.font.archivo_bold);
        UiKit.attachPressScale(binding.btnDrawerClose);
        UiKit.attachPressScale(binding.cardDrawerProfile);
        binding.tvDrawerVersion.setText(context.getString(R.string.drawer_version, BuildConfig.VERSION_NAME));
    }

    public void bind(
            @NonNull SessionManager session,
            int activeTab,
            @NonNull AppNavigator navigator,
            @NonNull DrawerHost host
    ) {
        binding.btnDrawerClose.setOnClickListener(v -> host.closeDrawer());

        boolean signedIn = session.hasToken();
        UserDto user = signedIn ? session.getUser() : null;

        if (signedIn && user != null) {
            binding.drawerAvatarGuestBg.setVisibility(View.GONE);
            binding.tvDrawerAvatarInitials.setVisibility(View.VISIBLE);
            binding.tvDrawerAvatarInitials.setText(user.getInitials());

            String fullName = user.getFullName();
            binding.tvDrawerUserName.setText(!fullName.isEmpty() ? fullName : getContext().getString(R.string.account_title));

            String sub = user.getPhone() != null && !user.getPhone().isEmpty()
                    ? user.getPhone()
                    : (user.getEmail() != null ? user.getEmail() : getContext().getString(R.string.account_title));
            binding.tvDrawerUserSub.setText(sub);

            boolean isLandlord = session.hasAnyPermission(
                    PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                    PermissionConstants.PROPERTY_CREATE,
                    PermissionConstants.DASHBOARD_LANDLORD_VIEW
            );
            binding.tvDrawerRoleBadge.setVisibility(View.VISIBLE);
            binding.tvDrawerRoleBadge.setText(isLandlord
                    ? R.string.drawer_role_landlord
                    : R.string.drawer_role_tenant);

            binding.cardDrawerProfile.setOnClickListener(v -> {
                host.closeDrawer();
                navigator.switchShellTab(MainShellFragment.TAB_ACCOUNT);
            });

            boolean canEditProfile = session.hasAnyPermission(
                    PermissionConstants.USER_PROFILE_UPDATE,
                    PermissionConstants.USER_PROFILE_VIEW
            );
            binding.drawerFooterAccount.setVisibility(canEditProfile ? View.VISIBLE : View.GONE);
            binding.drawerFooterAccount.setSelected(false);
            binding.drawerFooterAccount.setOnClickListener(v -> {
                host.closeDrawer();
                navigator.openEditProfile();
            });
            binding.btnDrawerSignin.setVisibility(View.GONE);
        } else {
            binding.drawerAvatarGuestBg.setVisibility(View.VISIBLE);
            binding.tvDrawerAvatarInitials.setVisibility(View.GONE);
            binding.tvDrawerUserName.setText(R.string.drawer_guest_title);
            binding.tvDrawerUserSub.setText(R.string.drawer_guest_subtitle);
            binding.tvDrawerRoleBadge.setVisibility(View.GONE);

            binding.cardDrawerProfile.setOnClickListener(v -> {
                host.closeDrawer();
                navigator.navigateToLogin(null);
            });

            binding.drawerFooterAccount.setVisibility(View.GONE);
            binding.btnDrawerSignin.setVisibility(View.VISIBLE);
            binding.btnDrawerSignin.setOnClickListener(v -> {
                host.closeDrawer();
                navigator.navigateToLogin(null);
            });
        }

        LinearLayout container = binding.drawerItemsContainer;
        container.removeAllViews();

        // Browse Section
        addSectionHeader(container, R.string.drawer_section_browse);
        LinearLayout browseCard = createGroupCard();
        addNavRow(browseCard, R.drawable.ic_home_filled, R.string.tab_home,
                activeTab == MainShellFragment.TAB_HOME, null, () -> {
                    host.closeDrawer();
                    navigator.switchShellTab(MainShellFragment.TAB_HOME);
                });
        addNavRow(browseCard, R.drawable.ic_search_filled, R.string.account_row_explore,
                activeTab == MainShellFragment.TAB_EXPLORE, null, () -> {
                    host.closeDrawer();
                    navigator.switchShellTab(MainShellFragment.TAB_EXPLORE);
                });
        int savedCount = session.getSavedPropertyIds().size();
        addNavRow(browseCard, R.drawable.ic_heart_filled, R.string.account_row_saved,
                activeTab == MainShellFragment.TAB_SAVED,
                savedCount > 0 ? String.valueOf(savedCount) : null, () -> {
                    host.closeDrawer();
                    navigator.switchShellTab(MainShellFragment.TAB_SAVED);
                });
        addNavRow(browseCard, R.drawable.ic_map, R.string.tab_maps,
                activeTab == MainShellFragment.TAB_MAPS, null, () -> {
                    host.closeDrawer();
                    navigator.switchShellTab(MainShellFragment.TAB_MAPS);
                });
        addNavRow(browseCard, R.drawable.ic_location_pin_outline, R.string.account_row_neighborhoods,
                false, null, () -> {
                    host.closeDrawer();
                    navigator.openNeighborhoods();
                });
        container.addView(browseCard);

        // Activity Section (Signed-in users)
        if (signedIn) {
            boolean canTours = session.hasAnyPermission(
                    PermissionConstants.TOUR_MY_REQUESTS_VIEW,
                    PermissionConstants.TOUR_LANDLORD_INBOX_VIEW,
                    PermissionConstants.TOUR_REQUEST_CREATE);
            boolean canApplications = session.hasAnyPermission(
                    PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW,
                    PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW,
                    PermissionConstants.BOOKING_APPLICATION_CREATE);
            boolean canProperties = session.hasAnyPermission(
                    PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                    PermissionConstants.PROPERTY_CREATE);
            boolean canInquiries = session.hasAnyPermission(
                    PermissionConstants.INQUIRY_MY_THREADS_VIEW,
                    PermissionConstants.INQUIRY_THREAD_CREATE);
            boolean canBills = session.hasAnyPermission(
                    PermissionConstants.BILL_BILL_VIEW,
                    PermissionConstants.BILL_SUMMARY_VIEW,
                    PermissionConstants.BILL_RENTAL_VIEW,
                    PermissionConstants.BILL_RENT_GENERATE,
                    PermissionConstants.BILL_BILL_CREATE,
                    PermissionConstants.BILL_MY_BILLS_VIEW);

            boolean canDeposits = session.hasAnyPermission(
                    PermissionConstants.DEPOSIT_VIEW,
                    PermissionConstants.DEPOSIT_MY_VIEW,
                    PermissionConstants.DEPOSIT_CREATE);
            boolean canMaintenance = session.hasAnyPermission(
                    PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW,
                    PermissionConstants.MAINTENANCE_PROPERTY_REQUESTS_VIEW,
                    PermissionConstants.MAINTENANCE_REQUEST_CREATE);

            addSectionHeader(container, R.string.drawer_section_activity);
            LinearLayout activityCard = createGroupCard();
            addNavRow(activityCard, R.drawable.ic_dashboard, R.string.dashboard_title,
                    false, null, () -> {
                        host.closeDrawer();
                        navigator.openDashboard();
                    });
            if (canTours) {
                addNavRow(activityCard, R.drawable.ic_calendar_outline, R.string.dashboard_tile_tours,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openTourRequests();
                        });
            }
            if (canApplications) {
                addNavRow(activityCard, R.drawable.ic_document, R.string.dashboard_tile_applications,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openApplications();
                        });
            }
            if (canProperties) {
                addNavRow(activityCard, R.drawable.ic_buildings, R.string.dashboard_tile_properties,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openMyProperties();
                        });
            }
            if (canInquiries) {
                addNavRow(activityCard, R.drawable.ic_messages, R.string.dashboard_tile_inquiries,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openInquiries();
                        });
            }
            if (canBills) {
                addNavRow(activityCard, R.drawable.ic_document_check, R.string.dashboard_tile_bills,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openBills();
                        });
            }
            if (canDeposits) {
                addNavRow(activityCard, R.drawable.ic_document, R.string.deposits_title,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openDeposits();
                        });
            }
            if (canMaintenance) {
                addNavRow(activityCard, R.drawable.ic_buildings, R.string.maintenance_title,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openMaintenance();
                        });
            }
            if (session.hasPermission(PermissionConstants.DASHBOARD_LANDLORD_VIEW)) {
                addNavRow(activityCard, R.drawable.ic_dashboard, R.string.landlord_dashboard_title,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openLandlordSummary();
                        });
            }
            if (session.hasPermission(PermissionConstants.NOTIFICATION_MY_NOTIFICATIONS_VIEW)) {
                addNavRow(activityCard, R.drawable.ic_bell, R.string.notifications_title,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openNotifications();
                        });
            }
            if (session.hasPermission(PermissionConstants.SEARCH_SAVED_SEARCH_VIEW)) {
                addNavRow(activityCard, R.drawable.ic_search_filled, R.string.nav_saved_searches,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openSavedSearches();
                        });
            }
            if (session.hasPermission(PermissionConstants.REVIEW_RECEIVED_VIEW)) {
                addNavRow(activityCard, R.drawable.ic_document_check, R.string.nav_reviews_received,
                        false, null, () -> {
                            host.closeDrawer();
                            navigator.openReviewsReceived();
                        });
            }
            container.addView(activityCard);
        }

        // More / Services Section
        addSectionHeader(container, R.string.drawer_section_more);
        LinearLayout moreCard = createGroupCard();
        addNavRow(moreCard, R.drawable.ic_bell, R.string.announcements_title,
                false, null, () -> {
                    host.closeDrawer();
                    navigator.openAnnouncements();
                });
        addNavRow(moreCard, R.drawable.ic_info_circle, R.string.account_row_how,
                false, null, () -> {
                    host.closeDrawer();
                    navigator.openInfoPage(InfoPage.HOW_IT_WORKS);
                });
        addNavRow(moreCard, R.drawable.ic_shield_check, R.string.account_row_faq,
                false, null, () -> {
                    host.closeDrawer();
                    navigator.openInfoPage(InfoPage.FAQ);
                });
        addNavRow(moreCard, R.drawable.ic_email, R.string.account_row_contact,
                false, null, () -> {
                    host.closeDrawer();
                    navigator.openContact();
                });
        container.addView(moreCard);
    }

    private void addSectionHeader(@NonNull LinearLayout container, @StringRes int titleRes) {
        Context ctx = getContext();
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = Math.round(14 * d);
        lp.bottomMargin = Math.round(6 * d);
        lp.setMarginStart(Math.round(6 * d));
        tv.setLayoutParams(lp);
        tv.setText(titleRes);
        tv.setTextSize(11);
        tv.setAllCaps(true);
        tv.setLetterSpacing(0.08f);
        tv.setTypeface(fontBold);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        container.addView(tv);
    }

    @NonNull
    private LinearLayout createGroupCard() {
        Context ctx = getContext();
        float d = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(ctx);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        card.setOrientation(VERTICAL);
        card.setBackgroundResource(R.drawable.bg_drawer_card);
        int pad = Math.round(6 * d);
        card.setPadding(pad, pad, pad, pad);
        return card;
    }

    private void addNavRow(
            @NonNull LinearLayout groupCard,
            @DrawableRes int iconRes,
            @StringRes int labelRes,
            boolean selected,
            @Nullable String badgeText,
            @NonNull Runnable onClick
    ) {
        Context ctx = getContext();
        float d = getResources().getDisplayMetrics().density;

        LinearLayout row = new LinearLayout(ctx);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(44 * d)
        ));
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Math.round(10 * d), 0, Math.round(10 * d), 0);
        row.setBackgroundResource(R.drawable.bg_drawer_item);
        row.setSelected(selected);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());

        ImageView icon = new ImageView(ctx);
        icon.setLayoutParams(new LinearLayout.LayoutParams(Math.round(19 * d), Math.round(19 * d)));
        icon.setImageResource(iconRes);
        icon.setColorFilter(ContextCompat.getColor(ctx, selected ? R.color.text_primary : R.color.text_secondary));
        row.addView(icon);

        TextView label = new TextView(ctx);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelLp.setMarginStart(Math.round(12 * d));
        label.setLayoutParams(labelLp);
        label.setText(labelRes);
        label.setTextSize(13.5f);
        label.setMaxLines(1);
        label.setTypeface(selected ? fontBold : fontRegular);
        label.setTextColor(ContextCompat.getColor(ctx, selected ? R.color.text_primary : R.color.text_secondary));
        row.addView(label);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView badge = new TextView(ctx);
            badge.setText(badgeText);
            badge.setTextSize(11);
            badge.setTypeface(fontBold);
            badge.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
            badge.setBackgroundResource(R.drawable.bg_pill_blue);
            badge.setPadding(Math.round(8 * d), Math.round(2 * d), Math.round(8 * d), Math.round(2 * d));
            row.addView(badge);
        }

        groupCard.addView(row);
    }
}
