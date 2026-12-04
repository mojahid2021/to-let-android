package com.mojahid.to_let.ui.dashboard;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentDashboardBinding;
import com.mojahid.to_let.databinding.ViewDashboardHeroBinding;
import com.mojahid.to_let.databinding.ViewDashboardKpiTileBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Locale;

/**
 * Role- and permission-aware Dashboard powered by live API context:
 * landlord analytics, bills summary / my-bills, tours, applications, inquiries,
 * properties, notifications, deposits, and maintenance.
 */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;
    private SessionManager sessionManager;
    @Nullable
    private DashboardViewModel.DashboardSnapshot latestSnapshot;
    private int lastSessionVersion = 0;

    public static DashboardFragment newInstance() {
        return new DashboardFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ToLetApplication app = (ToLetApplication) requireActivity().getApplication();
        sessionManager = app.getSessionManager();
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary, R.color.cta_mint);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.refresh());

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (binding != null && !Boolean.TRUE.equals(loading)) {
                binding.swipeRefresh.setRefreshing(false);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (binding == null) return;
            if (msg != null && !msg.trim().isEmpty()) {
                binding.alertBanner.setVisibility(View.VISIBLE);
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getSnapshot().observe(getViewLifecycleOwner(), snap -> {
            latestSnapshot = snap;
            render();
        });

        app.getSessionEventBus().getSessionVersion().observe(getViewLifecycleOwner(), version -> {
            if (binding != null && version != null && version != lastSessionVersion) {
                lastSessionVersion = version;
                render();
                viewModel.reloadPermissionGatedData();
            }
        });

        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            render();
            viewModel.refresh();
        }
    }

    private AppNavigator navigator() {
        return (AppNavigator) requireActivity();
    }

    private void render() {
        if (binding == null || sessionManager == null) return;
        UserDto user = sessionManager.hasToken() ? sessionManager.getUser() : null;
        String subtitle = user != null
                ? PageHeaderView.greetingTitle(requireContext(), user)
                + " · " + getString(R.string.header_dashboard_subtitle)
                : getString(R.string.header_dashboard_subtitle);

        if (getParentFragment() instanceof MainShellFragment) {
            PageHeaderView.bindTab(
                    binding.pageHeader,
                    this,
                    getString(R.string.dashboard_title),
                    subtitle
            );
        } else {
            PageHeaderView.bindBack(
                    binding.pageHeader,
                    this,
                    getString(R.string.dashboard_title),
                    subtitle
            );
        }

        LinearLayout container = binding.dashboardContainer;
        container.removeAllViews();

        if (!sessionManager.hasToken()) {
            binding.swipeRefresh.setEnabled(false);
            container.addView(buildSignInBlock());
            return;
        }
        binding.swipeRefresh.setEnabled(true);

        DashboardViewModel.DashboardSnapshot snap = latestSnapshot;

        boolean canLandlordDashboard = sessionManager.hasPermission(PermissionConstants.DASHBOARD_LANDLORD_VIEW);
        boolean canTours = sessionManager.hasAnyPermission(
                PermissionConstants.TOUR_MY_REQUESTS_VIEW,
                PermissionConstants.TOUR_LANDLORD_INBOX_VIEW,
                PermissionConstants.TOUR_REQUEST_CREATE);
        boolean canApplications = sessionManager.hasAnyPermission(
                PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW,
                PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW,
                PermissionConstants.BOOKING_APPLICATION_CREATE);
        boolean canProperties = sessionManager.hasAnyPermission(
                PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                PermissionConstants.PROPERTY_CREATE);
        boolean canBills = sessionManager.hasAnyPermission(
                PermissionConstants.BILL_MY_BILLS_VIEW,
                PermissionConstants.BILL_BILL_VIEW,
                PermissionConstants.BILL_SUMMARY_VIEW,
                PermissionConstants.BILL_RENTAL_VIEW,
                PermissionConstants.BILL_RENT_GENERATE,
                PermissionConstants.BILL_BILL_CREATE);
        boolean canInquiries = sessionManager.hasAnyPermission(
                PermissionConstants.INQUIRY_MY_THREADS_VIEW,
                PermissionConstants.INQUIRY_THREAD_CREATE);
        boolean canDeposits = sessionManager.hasAnyPermission(
                PermissionConstants.DEPOSIT_MY_VIEW,
                PermissionConstants.DEPOSIT_VIEW,
                PermissionConstants.DEPOSIT_CREATE);
        boolean canMaintenance = sessionManager.hasAnyPermission(
                PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW,
                PermissionConstants.MAINTENANCE_PROPERTY_REQUESTS_VIEW,
                PermissionConstants.MAINTENANCE_REQUEST_CREATE);
        boolean canNotifications = sessionManager.hasPermission(PermissionConstants.NOTIFICATION_MY_NOTIFICATIONS_VIEW);
        boolean canSavedSearches = sessionManager.hasPermission(PermissionConstants.SEARCH_SAVED_SEARCH_VIEW);
        boolean canReviews = sessionManager.hasPermission(PermissionConstants.REVIEW_RECEIVED_VIEW);
        boolean canUpgrade = sessionManager.hasAnyPermission(
                PermissionConstants.USER_UPGRADE_REQUEST_CREATE,
                PermissionConstants.USER_UPGRADE_REQUEST_VIEW);
        boolean canSettings = sessionManager.hasAnyPermission(
                PermissionConstants.USER_PROFILE_VIEW,
                PermissionConstants.USER_PROFILE_UPDATE,
                PermissionConstants.AUTH_PASSWORD_UPDATE);

        // 1. Role-Adaptive API Pulse Hero Card
        container.addView(buildHeroCard(snap, canLandlordDashboard, canNotifications));

        // 2. Attention Chips Strip (only rendered when there are live actionable counts)
        View attentionStrip = buildAttentionStrip(snap, canBills, canTours, canApplications,
                canInquiries, canNotifications, canMaintenance);
        if (attentionStrip != null) {
            container.addView(attentionStrip, topMargin(requireContext(), 12));
        }

        // 3. Overview 2-Column Live KPI Grid
        addSectionLabel(container, R.string.dashboard_section_overview, 18);
        LinearLayout pairRow = null;
        int index = 0;

        if (canTours) {
            pairRow = addKpiTile(container, pairRow, index++, buildToursTile(snap));
        }
        if (canApplications) {
            pairRow = addKpiTile(container, pairRow, index++, buildApplicationsTile(snap));
        }
        if (canBills) {
            pairRow = addKpiTile(container, pairRow, index++, buildBillsTile(snap));
        }
        if (canInquiries) {
            pairRow = addKpiTile(container, pairRow, index++, buildInquiriesTile(snap));
        }
        if (canProperties) {
            pairRow = addKpiTile(container, pairRow, index++, buildPropertiesTile(snap));
        }

        int savedCount = sessionManager.getSavedPropertyIds().size();
        addKpiTile(container, pairRow, index, new TileSpec(
                R.drawable.ic_bookmark,
                getString(R.string.dashboard_tile_saved),
                String.valueOf(savedCount),
                getString(R.string.dashboard_sub_saved),
                null,
                R.drawable.bg_pill_mint,
                R.color.status_success_dark,
                v -> navigator().switchShellTab(MainShellFragment.TAB_SAVED)
        ));

        // 4. Workspace & Services (non-duplicated secondary modules with live subtitles)
        addSectionLabel(container, R.string.dashboard_section_title, 22);

        if (canLandlordDashboard) {
            String analyticsSub = getString(R.string.dashboard_row_landlord_default);
            if (snap != null && snap.landlordSummary != null) {
                LandlordDashboardDto d = snap.landlordSummary;
                analyticsSub = getString(R.string.dashboard_row_landlord_sub,
                        String.format(Locale.US, "%.0f", d.getOccupancyRate()),
                        d.getVacantFlats());
            }
            addRow(container, R.drawable.ic_dashboard, getString(R.string.landlord_dashboard_title),
                    analyticsSub, v -> navigator().openLandlordSummary(), false);
        }

        if (canDeposits) {
            String depSub = getString(R.string.dashboard_row_deposits_default);
            if (snap != null && snap.depositsCount != null && snap.depositsCount > 0) {
                depSub = getString(R.string.dashboard_row_deposits_sub,
                        snap.depositsCount,
                        DateTimeUtils.formatCurrencyBdt(snap.depositBalanceTotal));
            }
            addRow(container, R.drawable.ic_key, getString(R.string.deposits_title),
                    depSub, v -> navigator().openDeposits(), canLandlordDashboard);
        }

        if (canMaintenance) {
            String maintSub = getString(R.string.dashboard_row_maintenance_default);
            if (snap != null && snap.openMaintenanceCount > 0) {
                maintSub = getString(R.string.dashboard_row_maintenance_open, snap.openMaintenanceCount);
            }
            addRow(container, R.drawable.ic_settings, getString(R.string.maintenance_title),
                    maintSub, v -> navigator().openMaintenance(), canLandlordDashboard || canDeposits);
        }

        boolean needsTopMargin = canLandlordDashboard || canDeposits || canMaintenance;

        if (canNotifications) {
            String notifSub = (snap != null && snap.unreadNotificationsCount != null && snap.unreadNotificationsCount > 0)
                    ? getString(R.string.dashboard_row_notifications_unread, snap.unreadNotificationsCount)
                    : getString(R.string.dashboard_row_notifications_default);
            addRow(container, R.drawable.ic_bell, getString(R.string.notifications_title),
                    notifSub, v -> navigator().openNotifications(), needsTopMargin);
            needsTopMargin = true;
        }

        addRow(container, R.drawable.ic_info_circle, getString(R.string.announcements_title),
                getString(R.string.dashboard_row_announcements_sub),
                v -> navigator().openAnnouncements(), needsTopMargin);

        if (canSavedSearches) {
            addRow(container, R.drawable.ic_search, getString(R.string.saved_searches_title),
                    getString(R.string.dashboard_row_saved_searches_sub),
                    v -> navigator().openSavedSearches(), true);
        }

        if (canReviews) {
            addRow(container, R.drawable.ic_check_circle, getString(R.string.reviews_received_title),
                    getString(R.string.dashboard_row_reviews_sub),
                    v -> navigator().openReviewsReceived(), true);
        }

        if (canSettings) {
            addRow(container, R.drawable.ic_person_outline, getString(R.string.account_row_settings),
                    getString(R.string.dashboard_row_settings_sub),
                    v -> navigator().openEditProfile(), true);
        }

        // 5. Role-aware Bottom CTA Card
        if (canProperties || canUpgrade) {
            container.addView(buildRoleActionCard(canProperties), topMargin(requireContext(), 22));
        }
    }

    @NonNull
    private View buildHeroCard(
            @Nullable DashboardViewModel.DashboardSnapshot snap,
            boolean canLandlordDashboard,
            boolean canNotifications
    ) {
        Context ctx = requireContext();
        ViewDashboardHeroBinding hb = ViewDashboardHeroBinding.inflate(LayoutInflater.from(ctx));
        UiKit.attachPressScale(hb.btnHeroAction);
        UiKit.attachPressScale(hb.btnHeroCallout);

        if (canLandlordDashboard) {
            hb.tvHeroBadge.setText(R.string.dashboard_hero_portfolio_badge);
            hb.tvHeroAction.setText(R.string.dashboard_hero_analytics_cta);
            hb.btnHeroAction.setOnClickListener(v -> navigator().openLandlordSummary());

            LandlordDashboardDto d = snap != null ? snap.landlordSummary : null;
            if (d != null) {
                LandlordDashboardDto.MonthAmount income = d.getIncomeThisMonth();
                String currency = d.getCurrency();
                if (income != null) {
                    hb.tvHeroMetricLabel.setText(income.getMonth() != null && !income.getMonth().isEmpty()
                            ? getString(R.string.dashboard_hero_income_label, income.getMonth())
                            : getString(R.string.dashboard_hero_income_default));
                    hb.tvHeroMetricValue.setText(DateTimeUtils.formatCurrency(income.getAmount(), currency));
                } else {
                    hb.tvHeroMetricLabel.setText(R.string.dashboard_hero_income_default);
                    hb.tvHeroMetricValue.setText(DateTimeUtils.formatCurrency(0, currency));
                }

                if (d.getTotalFlats() > 0) {
                    hb.tvHeroMetricSub.setText(getString(
                            R.string.dashboard_hero_occupancy_sub,
                            d.getRentedFlats(),
                            d.getTotalFlats(),
                            String.format(Locale.US, "%.0f", d.getOccupancyRate()),
                            d.getVacantFlats()
                    ));
                    hb.progressHero.setVisibility(View.VISIBLE);
                    hb.progressHero.setProgress(Math.max(0, Math.min(100, (int) Math.round(d.getOccupancyRate()))));
                } else {
                    hb.tvHeroMetricSub.setText(R.string.dashboard_hero_portfolio_empty);
                    hb.progressHero.setVisibility(View.GONE);
                }

                hb.tvStat1Label.setText(R.string.dashboard_hero_stat_arrears);
                LandlordDashboardDto.Arrears arrears = d.getArrears();
                if (arrears != null && arrears.getCount() > 0) {
                    hb.tvStat1Value.setText(getString(
                            R.string.dashboard_hero_stat_arrears_val,
                            arrears.getCount(),
                            DateTimeUtils.formatCurrency(arrears.getAmount(), currency)
                    ));
                } else {
                    hb.tvStat1Value.setText(R.string.dashboard_hero_stat_arrears_none);
                }

                hb.tvStat2Label.setText(R.string.dashboard_hero_stat_leases);
                hb.tvStat2Value.setText(getString(
                        R.string.dashboard_hero_stat_leases_val,
                        d.getLeasesEndingIn60Days()
                ));

                int pendingInbox = (snap.landlordPendingToursCount != null ? snap.landlordPendingToursCount : 0)
                        + (snap.landlordPendingAppsCount != null ? snap.landlordPendingAppsCount : 0);
                hb.tvStat3Label.setText(R.string.dashboard_hero_stat_inbox);
                hb.tvStat3Value.setText(getString(R.string.dashboard_hero_stat_pending_val, pendingInbox));

                int overdue = arrears != null ? arrears.getCount() : 0;
                if (d.getVacantFlats() > 0 && overdue > 0) {
                    hb.btnHeroCallout.setVisibility(View.VISIBLE);
                    hb.tvHeroCallout.setText(getString(
                            R.string.dashboard_callout_vacant_arrears, d.getVacantFlats(), overdue));
                    hb.btnHeroCallout.setOnClickListener(v -> navigator().openLandlordSummary());
                } else if (d.getVacantFlats() > 0) {
                    hb.btnHeroCallout.setVisibility(View.VISIBLE);
                    hb.tvHeroCallout.setText(getString(
                            R.string.dashboard_callout_vacant_only, d.getVacantFlats()));
                    hb.btnHeroCallout.setOnClickListener(v -> navigator().openMyProperties());
                } else {
                    hb.btnHeroCallout.setVisibility(View.GONE);
                }
            } else {
                hb.tvHeroMetricLabel.setText(R.string.dashboard_hero_income_default);
                hb.tvHeroMetricValue.setText(R.string.dashboard_figure_empty);
                hb.tvHeroMetricSub.setText(R.string.dashboard_row_landlord_default);
                hb.progressHero.setVisibility(View.GONE);
                hb.tvStat1Label.setText(R.string.dashboard_hero_stat_arrears);
                hb.tvStat1Value.setText(R.string.dashboard_figure_empty);
                hb.tvStat2Label.setText(R.string.dashboard_hero_stat_leases);
                hb.tvStat2Value.setText(R.string.dashboard_figure_empty);
                hb.tvStat3Label.setText(R.string.dashboard_hero_stat_inbox);
                hb.tvStat3Value.setText(R.string.dashboard_figure_empty);
                hb.btnHeroCallout.setVisibility(View.GONE);
            }
            return hb.getRoot();
        }

        // Tenant / General Authenticated Hero Card
        hb.tvHeroBadge.setText(R.string.dashboard_hero_tenant_badge);
        int unreadAlerts = (snap != null && snap.unreadNotificationsCount != null) ? snap.unreadNotificationsCount : 0;
        if (canNotifications && unreadAlerts > 0) {
            hb.tvHeroAction.setText(getString(R.string.dashboard_hero_alerts_cta, unreadAlerts));
            hb.btnHeroAction.setOnClickListener(v -> navigator().openNotifications());
        } else {
            hb.tvHeroAction.setText(R.string.dashboard_hero_explore_cta);
            hb.btnHeroAction.setOnClickListener(v -> navigator().switchShellTab(MainShellFragment.TAB_EXPLORE));
        }

        hb.tvHeroMetricLabel.setText(R.string.dashboard_hero_balance_label);
        if (snap != null && snap.myBillsCount != null) {
            hb.tvHeroMetricValue.setText(snap.myBillsBalanceDue > 0
                    ? DateTimeUtils.formatCurrencyBdt(snap.myBillsBalanceDue)
                    : getString(R.string.dashboard_hero_caught_up));
        } else if (snap != null && snap.upcomingToursCount > 0) {
            hb.tvHeroMetricValue.setText(getString(R.string.dashboard_hero_tours_val, snap.upcomingToursCount));
        } else {
            hb.tvHeroMetricValue.setText(getString(R.string.dashboard_hero_caught_up));
        }

        if (snap != null && snap.myApplicationsCount != null) {
            hb.tvHeroMetricSub.setText(getString(
                    R.string.dashboard_hero_tenant_sub_counts,
                    snap.activeRentalsCount,
                    snap.pendingApplicationsCount
            ));
        } else {
            hb.tvHeroMetricSub.setText(R.string.dashboard_hero_tenant_sub_simple);
        }
        hb.progressHero.setVisibility(View.GONE);

        hb.tvStat1Label.setText(R.string.dashboard_hero_stat_tours);
        hb.tvStat1Value.setText(snap != null && snap.myToursCount != null
                ? getString(R.string.dashboard_hero_tours_val, snap.upcomingToursCount)
                : getString(R.string.dashboard_figure_empty));

        hb.tvStat2Label.setText(R.string.dashboard_hero_stat_apps);
        hb.tvStat2Value.setText(snap != null && snap.myApplicationsCount != null
                ? getString(R.string.dashboard_hero_active_val, snap.activeRentalsCount)
                : getString(R.string.dashboard_figure_empty));

        hb.tvStat3Label.setText(R.string.dashboard_hero_stat_unread);
        hb.tvStat3Value.setText(snap != null && snap.inquiryThreadsCount != null
                ? getString(R.string.dashboard_hero_unread_val, snap.unreadInquiriesCount)
                : getString(R.string.dashboard_figure_empty));

        if (snap != null && snap.nextUpcomingTour != null) {
            TourDto next = snap.nextUpcomingTour;
            String flatTitle = next.getFlat() != null && next.getFlat().getFlatNumber() != null
                    ? "Flat " + next.getFlat().getFlatNumber()
                    : getString(R.string.dashboard_tile_tours);
            hb.btnHeroCallout.setVisibility(View.VISIBLE);
            hb.tvHeroCallout.setText(getString(
                    R.string.dashboard_callout_next_tour,
                    flatTitle,
                    DateTimeUtils.formatDateTimeShort(next.getScheduledAt())
            ));
            hb.btnHeroCallout.setOnClickListener(v -> navigator().openTourRequests());
        } else {
            hb.btnHeroCallout.setVisibility(View.GONE);
        }

        return hb.getRoot();
    }

    @Nullable
    private View buildAttentionStrip(
            @Nullable DashboardViewModel.DashboardSnapshot snap,
            boolean canBills,
            boolean canTours,
            boolean canApplications,
            boolean canInquiries,
            boolean canNotifications,
            boolean canMaintenance
    ) {
        if (snap == null) return null;
        Context ctx = requireContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        int overdue = snap.overdueBillsCount;
        if (snap.landlordSummary != null && snap.landlordSummary.getArrears() != null) {
            overdue = Math.max(overdue, snap.landlordSummary.getArrears().getCount());
        }
        if (canBills && overdue > 0) {
            addAttentionChip(row, R.drawable.ic_warning_circle,
                    getString(R.string.dashboard_chip_overdue_bills, overdue),
                    R.drawable.bg_pill_red, R.color.status_error_dark,
                    v -> navigator().openBills());
        } else if (canBills && snap.unpaidBillsCount > 0) {
            addAttentionChip(row, R.drawable.ic_document_check,
                    getString(R.string.dashboard_chip_unpaid_bills, snap.unpaidBillsCount),
                    R.drawable.bg_pill_amber, R.color.status_warning_dark,
                    v -> navigator().openBills());
        }

        int pendingInbox = (snap.landlordPendingToursCount != null ? snap.landlordPendingToursCount : 0)
                + (snap.landlordPendingAppsCount != null ? snap.landlordPendingAppsCount : 0);
        if ((canTours || canApplications) && pendingInbox > 0) {
            addAttentionChip(row, R.drawable.ic_calendar_outline,
                    getString(R.string.dashboard_chip_pending_inbox, pendingInbox),
                    R.drawable.bg_pill_amber, R.color.status_warning_dark,
                    v -> {
                        if (snap.landlordPendingAppsCount != null && snap.landlordPendingAppsCount > 0) {
                            navigator().openApplications();
                        } else {
                            navigator().openTourRequests();
                        }
                    });
        }

        if (canInquiries && snap.unreadInquiriesCount > 0) {
            addAttentionChip(row, R.drawable.ic_messages,
                    getString(R.string.dashboard_chip_unread_msgs, snap.unreadInquiriesCount),
                    R.drawable.bg_pill_mint, R.color.status_success_dark,
                    v -> navigator().openInquiries());
        }

        if (canNotifications && snap.unreadNotificationsCount != null && snap.unreadNotificationsCount > 0) {
            addAttentionChip(row, R.drawable.ic_bell,
                    getString(R.string.dashboard_chip_unread_alerts, snap.unreadNotificationsCount),
                    R.drawable.bg_pill_blue, R.color.status_info,
                    v -> navigator().openNotifications());
        }

        if (canMaintenance && snap.openMaintenanceCount > 0) {
            addAttentionChip(row, R.drawable.ic_settings,
                    getString(R.string.dashboard_chip_open_repairs, snap.openMaintenanceCount),
                    R.drawable.bg_pill_amber, R.color.status_warning_dark,
                    v -> navigator().openMaintenance());
        }

        if (row.getChildCount() == 0) {
            return null;
        }

        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(row);
        return scroll;
    }

    private void addAttentionChip(
            @NonNull LinearLayout row,
            @DrawableRes int iconRes,
            @NonNull String label,
            @DrawableRes int bgRes,
            @ColorRes int colorRes,
            @NonNull View.OnClickListener onClick
    ) {
        Context ctx = requireContext();
        LinearLayout chip = new LinearLayout(ctx);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(bgRes);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setPadding(UiKit.dp(ctx, 11), UiKit.dp(ctx, 7), UiKit.dp(ctx, 12), UiKit.dp(ctx, 7));
        chip.setOnClickListener(onClick);
        UiKit.attachPressScale(chip);

        int tintColor = ContextCompat.getColor(ctx, colorRes);
        ImageView icon = new ImageView(ctx);
        icon.setImageResource(iconRes);
        icon.setColorFilter(tintColor);
        icon.setContentDescription(null);
        chip.addView(icon, new LinearLayout.LayoutParams(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14)));

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(tintColor);
        tv.setTextSize(12f);
        tv.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvLp.setMarginStart(UiKit.dp(ctx, 6));
        chip.addView(tv, tvLp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (row.getChildCount() > 0) {
            lp.setMarginStart(UiKit.dp(ctx, 8));
        }
        row.addView(chip, lp);
    }

    @NonNull
    private TileSpec buildToursTile(@Nullable DashboardViewModel.DashboardSnapshot snap) {
        String figure = getString(R.string.dashboard_figure_empty);
        String sub = getString(R.string.dashboard_sub_tours_default);
        String badge = null;
        int badgeBg = R.drawable.bg_pill_mint;
        int badgeColor = R.color.status_success_dark;

        if (snap != null) {
            if (snap.landlordPendingToursCount != null && snap.landlordPendingToursCount > 0) {
                figure = String.valueOf(snap.myToursCount != null
                        ? snap.myToursCount : snap.landlordPendingToursCount);
                sub = getString(R.string.dashboard_sub_tours_pending, snap.landlordPendingToursCount);
                badge = getString(R.string.dashboard_badge_new, snap.landlordPendingToursCount);
                badgeBg = R.drawable.bg_pill_amber;
                badgeColor = R.color.status_warning_dark;
            } else if (snap.myToursCount != null) {
                figure = String.valueOf(snap.myToursCount);
                if (snap.upcomingToursCount > 0) {
                    sub = getString(R.string.dashboard_sub_tours_upcoming, snap.upcomingToursCount);
                    badge = String.valueOf(snap.upcomingToursCount);
                }
            }
        }

        return new TileSpec(
                R.drawable.ic_calendar_outline,
                getString(R.string.dashboard_tile_tours),
                figure,
                sub,
                badge,
                badgeBg,
                badgeColor,
                v -> navigator().openTourRequests()
        );
    }

    @NonNull
    private TileSpec buildApplicationsTile(@Nullable DashboardViewModel.DashboardSnapshot snap) {
        String figure = getString(R.string.dashboard_figure_empty);
        String sub = getString(R.string.dashboard_sub_apps_default);
        String badge = null;
        int badgeBg = R.drawable.bg_pill_amber;
        int badgeColor = R.color.status_warning_dark;

        if (snap != null) {
            if (snap.landlordPendingAppsCount != null && snap.landlordPendingAppsCount > 0) {
                figure = String.valueOf(snap.myApplicationsCount != null
                        ? snap.myApplicationsCount : snap.landlordPendingAppsCount);
                sub = getString(R.string.dashboard_sub_apps_pending, snap.landlordPendingAppsCount);
                badge = getString(R.string.dashboard_badge_new, snap.landlordPendingAppsCount);
            } else if (snap.myApplicationsCount != null) {
                figure = String.valueOf(snap.myApplicationsCount);
                if (snap.activeRentalsCount > 0 || snap.pendingApplicationsCount > 0) {
                    sub = getString(R.string.dashboard_sub_apps_active,
                            snap.activeRentalsCount, snap.pendingApplicationsCount);
                    if (snap.pendingApplicationsCount > 0) {
                        badge = String.valueOf(snap.pendingApplicationsCount);
                    }
                }
            }
        }

        return new TileSpec(
                R.drawable.ic_document,
                getString(R.string.dashboard_tile_applications),
                figure,
                sub,
                badge,
                badgeBg,
                badgeColor,
                v -> navigator().openApplications()
        );
    }

    @NonNull
    private TileSpec buildBillsTile(@Nullable DashboardViewModel.DashboardSnapshot snap) {
        String figure = getString(R.string.dashboard_tile_open);
        String sub = getString(R.string.dashboard_sub_bills_paid);
        String badge = null;
        int badgeBg = R.drawable.bg_pill_mint;
        int badgeColor = R.color.status_success_dark;

        if (snap != null) {
            if (snap.billsSummary != null && snap.billsSummary.getTotals() != null) {
                BillsSummaryDto.Totals t = snap.billsSummary.getTotals();
                String month = snap.billsSummary.getBillingMonth() != null
                        ? snap.billsSummary.getBillingMonth() : "";
                figure = DateTimeUtils.formatCurrencyBdt(
                        t.getOutstanding() > 0 ? t.getOutstanding() : t.getCollected());
                sub = t.getOutstanding() > 0
                        ? getString(R.string.dashboard_sub_bills_collected,
                                DateTimeUtils.formatCurrencyBdt(t.getCollected()))
                        : getString(R.string.dashboard_sub_bills_collected, month);
                if (t.getOverdueCount() > 0) {
                    badge = getString(R.string.dashboard_badge_due, t.getOverdueCount());
                    badgeBg = R.drawable.bg_pill_red;
                    badgeColor = R.color.status_error_dark;
                }
            } else if (snap.myBillsCount != null) {
                figure = DateTimeUtils.formatCurrencyBdt(snap.myBillsBalanceDue);
                if (snap.overdueBillsCount > 0) {
                    sub = getString(R.string.dashboard_sub_bills_unpaid,
                            snap.unpaidBillsCount, snap.overdueBillsCount);
                    badge = getString(R.string.dashboard_badge_due, snap.overdueBillsCount);
                    badgeBg = R.drawable.bg_pill_red;
                    badgeColor = R.color.status_error_dark;
                } else if (snap.unpaidBillsCount > 0) {
                    sub = getString(R.string.dashboard_sub_bills_unpaid_simple, snap.unpaidBillsCount);
                    badge = getString(R.string.dashboard_badge_due, snap.unpaidBillsCount);
                    badgeBg = R.drawable.bg_pill_amber;
                    badgeColor = R.color.status_warning_dark;
                } else {
                    sub = getString(R.string.dashboard_sub_bills_paid);
                }
            }
        }

        return new TileSpec(
                R.drawable.ic_document_check,
                getString(R.string.dashboard_tile_bills),
                figure,
                sub,
                badge,
                badgeBg,
                badgeColor,
                v -> navigator().openBills()
        );
    }

    @NonNull
    private TileSpec buildInquiriesTile(@Nullable DashboardViewModel.DashboardSnapshot snap) {
        String figure = getString(R.string.dashboard_figure_empty);
        String sub = getString(R.string.dashboard_sub_inquiries_default);
        String badge = null;

        if (snap != null && snap.inquiryThreadsCount != null) {
            figure = String.valueOf(snap.inquiryThreadsCount);
            if (snap.unreadInquiriesCount > 0) {
                sub = getString(R.string.dashboard_sub_inquiries_unread, snap.unreadInquiriesCount);
                badge = getString(R.string.dashboard_badge_new, snap.unreadInquiriesCount);
            }
        }

        return new TileSpec(
                R.drawable.ic_messages,
                getString(R.string.dashboard_tile_inquiries),
                figure,
                sub,
                badge,
                R.drawable.bg_pill_mint,
                R.color.status_success_dark,
                v -> navigator().openInquiries()
        );
    }

    @NonNull
    private TileSpec buildPropertiesTile(@Nullable DashboardViewModel.DashboardSnapshot snap) {
        String figure = getString(R.string.dashboard_figure_empty);
        String sub = getString(R.string.dashboard_sub_properties_default);
        String badge = null;

        if (snap != null && snap.myPropertiesCount != null) {
            figure = String.valueOf(snap.myPropertiesCount);
            if (snap.totalFlatsCount > 0) {
                sub = getString(R.string.dashboard_sub_properties_flats,
                        snap.freeFlatsCount, snap.totalFlatsCount);
                if (snap.freeFlatsCount > 0) {
                    badge = getString(R.string.dashboard_badge_free, snap.freeFlatsCount);
                }
            }
        }

        return new TileSpec(
                R.drawable.ic_buildings,
                getString(R.string.dashboard_tile_properties),
                figure,
                sub,
                badge,
                R.drawable.bg_pill_mint,
                R.color.status_success_dark,
                v -> navigator().openMyProperties()
        );
    }

    private LinearLayout addKpiTile(
            @NonNull LinearLayout container,
            @Nullable LinearLayout pairRow,
            int index,
            @NonNull TileSpec spec
    ) {
        Context ctx = requireContext();
        LinearLayout row = pairRow;
        if (index % 2 == 0 || row == null) {
            row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            container.addView(row, topMargin(ctx, index == 0 ? 0 : 10));
        }

        ViewDashboardKpiTileBinding tb = ViewDashboardKpiTileBinding.inflate(LayoutInflater.from(ctx));
        tb.ivTileIcon.setImageResource(spec.iconRes);
        tb.tvTileFigure.setText(spec.figure);
        tb.tvTileLabel.setText(spec.label);
        tb.tvTileSub.setText(spec.subtitle);

        if (spec.badgeText != null && !spec.badgeText.isEmpty()) {
            tb.tvTileBadge.setVisibility(View.VISIBLE);
            tb.tvTileBadge.setText(spec.badgeText);
            tb.tvTileBadge.setBackgroundResource(spec.badgeBgRes);
            tb.tvTileBadge.setTextColor(ContextCompat.getColor(ctx, spec.badgeTextColorRes));
        } else {
            tb.tvTileBadge.setVisibility(View.GONE);
        }

        tb.getRoot().setOnClickListener(spec.onClick);
        UiKit.attachPressScale(tb.getRoot());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (index % 2 == 1) {
            params.setMarginStart(UiKit.dp(ctx, 10));
        }
        row.addView(tb.getRoot(), params);
        return row;
    }

    private View buildRoleActionCard(boolean canManageProperties) {
        Context ctx = requireContext();
        boolean canCreate = sessionManager.hasPermission(PermissionConstants.PROPERTY_CREATE);

        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackgroundResource(R.drawable.bg_dashboard_card_outlined);
        int pad = UiKit.dp(ctx, 16);
        block.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText(canManageProperties
                ? R.string.dashboard_landlord_add_title
                : R.string.dashboard_landlord_title);
        TextViewCompat.setTextAppearance(title, R.style.ToLetTextSectionLabel);
        title.setTextSize(16f);
        block.addView(title);

        TextView body = new TextView(ctx);
        body.setText(canManageProperties
                ? R.string.dashboard_landlord_body_create
                : R.string.dashboard_landlord_body_upgrade);
        TextViewCompat.setTextAppearance(body, R.style.ToLetTextCaption);
        body.setTextSize(13f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = UiKit.dp(ctx, 6);
        block.addView(body, bodyParams);

        String btnLabel;
        if (canManageProperties) {
            btnLabel = getString(canCreate
                    ? R.string.dashboard_landlord_btn_create
                    : R.string.dashboard_landlord_btn_manage);
        } else {
            btnLabel = getString(R.string.dashboard_landlord_btn_upgrade);
        }
        Button action = UiKit.createButton(ctx, btnLabel, UiKit.ButtonStyle.PRIMARY, v -> {
            if (canManageProperties) {
                if (canCreate) {
                    navigator().openBuildingEditor(null);
                } else {
                    navigator().openMyProperties();
                }
            } else {
                navigator().openBecomeLandlord();
            }
        });
        LinearLayout.LayoutParams buttonParams = (LinearLayout.LayoutParams) action.getLayoutParams();
        buttonParams.topMargin = UiKit.dp(ctx, 14);
        block.addView(action);
        return block;
    }

    private View buildSignInBlock() {
        Context ctx = requireContext();
        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackgroundResource(R.drawable.bg_dashboard_card_outlined);
        int pad = UiKit.dp(ctx, 20);
        block.setPadding(pad, pad, pad, pad);

        ImageView logo = new ImageView(ctx);
        logo.setImageResource(R.drawable.to_let_logo);
        logo.setAdjustViewBounds(true);
        logo.setScaleType(ImageView.ScaleType.FIT_START);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 48));
        logoParams.bottomMargin = UiKit.dp(ctx, 12);
        block.addView(logo, logoParams);

        TextView heading = new TextView(ctx);
        heading.setText(R.string.dashboard_signed_out_title);
        TextViewCompat.setTextAppearance(heading, R.style.ToLetTextHeading);
        heading.setTextSize(19f);
        block.addView(heading);

        TextView body = new TextView(ctx);
        body.setText(R.string.dashboard_signed_out_body);
        TextViewCompat.setTextAppearance(body, R.style.ToLetTextBody);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = UiKit.dp(ctx, 6);
        block.addView(body, bodyParams);

        Button login = UiKit.createButton(ctx, getString(R.string.dashboard_btn_login),
                UiKit.ButtonStyle.PRIMARY, v -> navigator().navigateToLogin(null));
        LinearLayout.LayoutParams loginParams = (LinearLayout.LayoutParams) login.getLayoutParams();
        loginParams.topMargin = UiKit.dp(ctx, 16);
        block.addView(login);

        Button browse = UiKit.createButton(ctx, getString(R.string.dashboard_browse),
                UiKit.ButtonStyle.OUTLINE, v -> navigator().switchShellTab(MainShellFragment.TAB_EXPLORE));
        LinearLayout.LayoutParams browseParams = (LinearLayout.LayoutParams) browse.getLayoutParams();
        browseParams.topMargin = UiKit.dp(ctx, 10);
        block.addView(browse);
        return block;
    }

    private void addSectionLabel(@NonNull LinearLayout container, @StringRes int titleRes, int topDp) {
        Context ctx = requireContext();
        TextView label = new TextView(ctx);
        label.setText(titleRes);
        TextViewCompat.setTextAppearance(label, R.style.ToLetTextOverline);
        LinearLayout.LayoutParams params = topMargin(ctx, topDp);
        params.bottomMargin = UiKit.dp(ctx, 10);
        container.addView(label, params);
    }

    private void addRow(
            @NonNull LinearLayout container,
            @DrawableRes int icon,
            @NonNull String title,
            @Nullable String subtitle,
            @NonNull View.OnClickListener onClick,
            boolean withTopMargin
    ) {
        Context ctx = requireContext();
        View row = UiKit.createRow(ctx, icon, title, subtitle, onClick);
        row.setBackgroundResource(R.drawable.bg_dashboard_card_outlined);
        container.addView(row, topMargin(ctx, withTopMargin ? 8 : 0));
    }

    private static LinearLayout.LayoutParams topMargin(@NonNull Context ctx, int dp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, dp);
        return params;
    }

    private static final class TileSpec {
        @DrawableRes final int iconRes;
        @NonNull final String label;
        @NonNull final String figure;
        @NonNull final String subtitle;
        @Nullable final String badgeText;
        @DrawableRes final int badgeBgRes;
        @ColorRes final int badgeTextColorRes;
        @NonNull final View.OnClickListener onClick;

        TileSpec(
                @DrawableRes int iconRes,
                @NonNull String label,
                @NonNull String figure,
                @NonNull String subtitle,
                @Nullable String badgeText,
                @DrawableRes int badgeBgRes,
                @ColorRes int badgeTextColorRes,
                @NonNull View.OnClickListener onClick
        ) {
            this.iconRes = iconRes;
            this.label = label;
            this.figure = figure;
            this.subtitle = subtitle;
            this.badgeText = badgeText;
            this.badgeBgRes = badgeBgRes;
            this.badgeTextColorRes = badgeTextColorRes;
            this.onClick = onClick;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
