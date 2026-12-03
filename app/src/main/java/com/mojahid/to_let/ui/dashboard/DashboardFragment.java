package com.mojahid.to_let.ui.dashboard;

import android.widget.Button;
import android.content.Context;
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
import com.mojahid.to_let.databinding.FragmentDashboardBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;

/**
 * Dashboard tab (website /dashboard): overview tiles and section rows. Every tile and row is shown only when
 * the user holds one of the permissions that the website uses for that section.
 */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;
    private SessionManager sessionManager;

    private TextView savedFigure;
    private TextView tourFigure;
    private TextView applicationFigure;
    private TextView propertyFigure;
    private TextView billFigure;
    private TextView inquiryFigure;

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
        sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        viewModel.getTourCount().observe(getViewLifecycleOwner(), n -> setFigure(tourFigure, n));
        viewModel.getApplicationCount().observe(getViewLifecycleOwner(), n -> setFigure(applicationFigure, n));
        viewModel.getPropertyCount().observe(getViewLifecycleOwner(), n -> setFigure(propertyFigure, n));
        viewModel.getInquiryCount().observe(getViewLifecycleOwner(), n -> setFigure(inquiryFigure, n));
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
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                getString(R.string.dashboard_title),
                getString(R.string.header_dashboard_subtitle)
        );
        LinearLayout container = binding.dashboardContainer;
        container.removeAllViews();

        if (!sessionManager.hasToken()) {
            container.addView(buildSignInBlock());
            return;
        }

        boolean canTours = sessionManager.hasAnyPermission(
                PermissionConstants.TOUR_MY_REQUESTS_VIEW,
                PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW,
                PermissionConstants.TOUR_REQUEST_CREATE);
        boolean canApplications = sessionManager.hasAnyPermission(
                PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW,
                PermissionConstants.BOOKING_PROPERTY_APPLICATIONS_VIEW,
                PermissionConstants.BOOKING_APPLICATION_CREATE);
        boolean canProperties = sessionManager.hasAnyPermission(
                PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                PermissionConstants.PROPERTY_CREATE);
        boolean canInquiries = sessionManager.hasAnyPermission(
                PermissionConstants.INQUIRY_MY_THREADS_VIEW,
                PermissionConstants.INQUIRY_THREAD_CREATE);
        boolean canUpgrade = sessionManager.hasAnyPermission(
                PermissionConstants.USER_UPGRADE_REQUEST_CREATE,
                PermissionConstants.USER_UPGRADE_REQUEST_VIEW);
        boolean canSettings = sessionManager.hasAnyPermission(
                PermissionConstants.USER_PROFILE_VIEW,
                PermissionConstants.USER_PROFILE_UPDATE,
                PermissionConstants.AUTH_PASSWORD_UPDATE);
        boolean canBills = sessionManager.hasAnyPermission(
                PermissionConstants.BILL_BILL_VIEW,
                PermissionConstants.BILL_SUMMARY_VIEW,
                PermissionConstants.BILL_RENTAL_VIEW,
                PermissionConstants.BILL_RENT_GENERATE,
                PermissionConstants.BILL_BILL_CREATE);

        // Overview tiles, two per row. Saved homes are always available (kept on this device).
        int savedCount = sessionManager.getSavedPropertyIds().size();
        LinearLayout pairRow = null;
        int index = 0;
        Context ctx = requireContext();

        savedFigure = null;
        tourFigure = null;
        applicationFigure = null;
        propertyFigure = null;
        billFigure = null;
        inquiryFigure = null;

        pairRow = addTile(container, pairRow, index++, R.drawable.ic_bookmark, R.string.dashboard_tile_saved,
                String.valueOf(savedCount), v -> navigator().switchShellTab(MainShellFragment.TAB_SAVED), "saved");
        if (canTours) {
            pairRow = addTile(container, pairRow, index++, R.drawable.ic_calendar_outline,
                    R.string.dashboard_tile_tours, "", v -> navigator().openTourRequests(), "tours");
        }
        if (canApplications) {
            pairRow = addTile(container, pairRow, index++, R.drawable.ic_document,
                    R.string.dashboard_tile_applications, "", v -> navigator().openApplications(), "applications");
        }
        if (canProperties) {
            pairRow = addTile(container, pairRow, index++, R.drawable.ic_buildings,
                    R.string.dashboard_tile_properties, "", v -> navigator().openMyProperties(), "properties");
        }
        if (canBills) {
            pairRow = addTile(container, pairRow, index++, R.drawable.ic_document_check,
                    R.string.dashboard_tile_bills, getString(R.string.dashboard_tile_open),
                    v -> navigator().openBills(), "bills");
        }
        if (canInquiries) {
            pairRow = addTile(container, pairRow, index, R.drawable.ic_messages,
                    R.string.dashboard_tile_inquiries, "", v -> navigator().openInquiries(), "inquiries");
        }
        // Figures for the count tiles come from the view model; show the latest value straight away.
        setFigure(tourFigure, viewModel.getTourCount().getValue());
        setFigure(applicationFigure, viewModel.getApplicationCount().getValue());
        setFigure(propertyFigure, viewModel.getPropertyCount().getValue());
        setFigure(inquiryFigure, viewModel.getInquiryCount().getValue());

        // Call-to-action for landlords, or for tenants who can ask for an upgrade.
        if (canProperties || canUpgrade) {
            container.addView(buildLandlordBlock(canProperties), topMargin(ctx, 24));
        }

        if (canTours || canApplications || canProperties || canBills || canInquiries || canUpgrade || canSettings) {
            addSectionLabel(container, R.string.dashboard_section_title);
        }
        if (canTours) {
            addRow(container, R.drawable.ic_calendar_outline, R.string.dashboard_tile_tours,
                    v -> navigator().openTourRequests());
        }
        if (canApplications) {
            addRow(container, R.drawable.ic_document, R.string.dashboard_tile_applications,
                    v -> navigator().openApplications());
        }
        if (canProperties) {
            addRow(container, R.drawable.ic_buildings, R.string.dashboard_tile_properties,
                    v -> navigator().openMyProperties());
        }
        if (canBills) {
            addRow(container, R.drawable.ic_document_check, R.string.dashboard_tile_bills,
                    v -> navigator().openBills());
        }
        if (canInquiries) {
            addRow(container, R.drawable.ic_messages, R.string.dashboard_tile_inquiries,
                    v -> navigator().openInquiries());
        }
        if (canUpgrade) {
            addRow(container, R.drawable.ic_shield_check, R.string.account_row_upgrade,
                    v -> navigator().openBecomeLandlord());
        }
        if (canSettings) {
            addRow(container, R.drawable.ic_person_outline, R.string.account_row_settings,
                    v -> navigator().openEditProfile());
        }
    }

    /** Adds a tile to the current pair row, starting a new row every second tile. Returns the row in use. */
    private LinearLayout addTile(
            @NonNull LinearLayout container,
            @Nullable LinearLayout pairRow,
            int index,
            @DrawableRes int icon,
            @StringRes int labelRes,
            @NonNull String figure,
            @NonNull View.OnClickListener onClick,
            @NonNull String key
    ) {
        Context ctx = requireContext();
        LinearLayout row = pairRow;
        if (index % 2 == 0 || row == null) {
            row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            container.addView(row, topMargin(ctx, index == 0 ? 0 : 12));
        }

        View tile = UiKit.createTile(ctx, icon, getString(labelRes), figure.isEmpty()
                ? getString(R.string.dashboard_figure_empty) : figure, onClick);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (index % 2 == 1) {
            params.setMarginStart(UiKit.dp(ctx, 12));
        }
        row.addView(tile, params);

        TextView figureView = (TextView) ((LinearLayout) tile).getChildAt(1);
        switch (key) {
            case "saved":
                savedFigure = figureView;
                break;
            case "tours":
                tourFigure = figureView;
                break;
            case "applications":
                applicationFigure = figureView;
                break;
            case "properties":
                propertyFigure = figureView;
                break;
            case "bills":
                billFigure = figureView;
                break;
            default:
                inquiryFigure = figureView;
                break;
        }
        return row;
    }

    private void setFigure(@Nullable TextView view, @Nullable Integer count) {
        if (view == null) return;
        view.setText(count == null ? getString(R.string.dashboard_figure_empty) : String.valueOf(count));
    }

    private View buildLandlordBlock(boolean canCreateListings) {
        Context ctx = requireContext();
        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackgroundResource(R.drawable.bg_sign_board);
        int pad = UiKit.dp(ctx, 18);
        block.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText(R.string.dashboard_landlord_title);
        TextViewCompat.setTextAppearance(title, R.style.ToLetSignSmall);
        block.addView(title);

        TextView body = new TextView(ctx);
        body.setText(canCreateListings
                ? R.string.dashboard_landlord_body_create
                : R.string.dashboard_landlord_body_upgrade);
        TextViewCompat.setTextAppearance(body, R.style.ToLetTextBody);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = UiKit.dp(ctx, 8);
        block.addView(body, bodyParams);

        Button action = UiKit.createButton(ctx,
                getString(canCreateListings ? R.string.dashboard_landlord_btn_create : R.string.dashboard_landlord_btn_upgrade),
                UiKit.ButtonStyle.PRIMARY,
                v -> {
                    if (canCreateListings) {
                        navigator().openMyProperties();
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
        body.setText(R.string.dashboard_signed_out_body);
        TextViewCompat.setTextAppearance(body, R.style.ToLetTextBody);
        block.addView(body);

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

    private void addSectionLabel(@NonNull LinearLayout container, @StringRes int titleRes) {
        Context ctx = requireContext();
        TextView label = new TextView(ctx);
        label.setText(titleRes);
        TextViewCompat.setTextAppearance(label, R.style.ToLetTextOverline);
        LinearLayout.LayoutParams params = topMargin(ctx, 28);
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
        container.addView(row, topMargin(ctx, 8));
    }

    private static LinearLayout.LayoutParams topMargin(@NonNull Context ctx, int dp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, dp);
        return params;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
