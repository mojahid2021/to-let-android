package com.mojahid.to_let.ui.dashboard;

import android.widget.TextView;
import com.mojahid.to_let.ui.common.UiKit;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.databinding.FragmentSectionBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.bills.BillsFragment;
import com.mojahid.to_let.ui.deposits.DepositsFragment;
import com.mojahid.to_let.ui.maintenance.MaintenanceFragment;
import com.mojahid.to_let.ui.landlord.LandlordApplicationsFragment;
import com.mojahid.to_let.ui.landlord.LandlordBuildingsFragment;
import com.mojahid.to_let.ui.landlord.LandlordVisitsFragment;
import com.mojahid.to_let.ui.messages.MessagesFragment;
import com.mojahid.to_let.ui.tenant.applications.TenantApplicationsFragment;
import com.mojahid.to_let.ui.tenant.visits.TenantVisitsFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * A dashboard sub-page (website /dashboard/tours, /applications, /listings, /bills, inquiries). Shows the
 * tenant and landlord lists as tabs, and only the tabs the user's permissions allow.
 */
public class SectionFragment extends Fragment {

    public static final int SECTION_TOURS = 1;
    public static final int SECTION_APPLICATIONS = 2;
    public static final int SECTION_PROPERTIES = 3;
    public static final int SECTION_INQUIRIES = 4;
    public static final int SECTION_BILLS = 5;
    public static final int SECTION_DEPOSITS = 6;
    public static final int SECTION_MAINTENANCE = 7;

    private static final String ARG_SECTION = "arg_section";

    private FragmentSectionBinding binding;
    private final List<Page> pages = new ArrayList<>();
    private final List<TextView> tabViews = new ArrayList<>();

    public static SectionFragment newInstance(int section) {
        SectionFragment fragment = new SectionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_SECTION, section);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentSectionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int section = requireArguments().getInt(ARG_SECTION, SECTION_TOURS);
        ToLetApplication app = (ToLetApplication) requireActivity().getApplication();
        SessionManager sessionManager = app.getSessionManager();

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(titleFor(section)),
                getString(R.string.dashboard_title)
        );

        bindSectionPages(section, sessionManager);
        app.getSessionEventBus().getSessionVersion().observe(getViewLifecycleOwner(), version -> {
            if (binding != null && version != null && version > 0) {
                bindSectionPages(section, sessionManager);
            }
        });
    }

    private void bindSectionPages(int section, @NonNull SessionManager sessionManager) {
        List<Page> previous = new ArrayList<>(pages);
        buildPages(section, sessionManager);
        if (samePages(previous, pages) && !tabViews.isEmpty()) {
            return;
        }
        tabViews.clear();
        binding.sectionTabs.removeAllViews();
        if (pages.size() > 1) {
            binding.sectionTabs.setVisibility(View.VISIBLE);
            for (int i = 0; i < pages.size(); i++) {
                final int position = i;
                TextView tab = UiKit.createChip(requireContext(), getString(pages.get(i).labelRes),
                        v -> selectPage(position));
                tabViews.add(tab);
                binding.sectionTabs.addView(tab);
            }
        } else {
            binding.sectionTabs.setVisibility(View.GONE);
        }
        if (!pages.isEmpty()) {
            selectPage(0);
        }
    }

    private static boolean samePages(@NonNull List<Page> a, @NonNull List<Page> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i).labelRes != b.get(i).labelRes) return false;
        }
        return true;
    }

    private void selectPage(int position) {
        if (!tabViews.isEmpty()) {
            UiKit.markSelected(tabViews.get(position), tabViews.toArray(new TextView[0]));
        }
        showPage(position);
    }

    private void buildPages(int section, SessionManager sessionManager) {
        pages.clear();
        switch (section) {
            case SECTION_TOURS:
                if (sessionManager.hasAnyPermission(PermissionConstants.TOUR_MY_REQUESTS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_my_tours, TenantVisitsFragment::newInstance));
                }
                if (sessionManager.hasAnyPermission(PermissionConstants.TOUR_LANDLORD_INBOX_VIEW)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, LandlordVisitsFragment::newInstance));
                }
                break;
            case SECTION_APPLICATIONS:
                if (sessionManager.hasAnyPermission(PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_my_applications, TenantApplicationsFragment::newInstance));
                }
                if (sessionManager.hasAnyPermission(PermissionConstants.BOOKING_LANDLORD_INBOX_VIEW)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, LandlordApplicationsFragment::newInstance));
                }
                break;
            case SECTION_PROPERTIES:
                if (sessionManager.hasAnyPermission(
                        PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                        PermissionConstants.PROPERTY_CREATE)) {
                    pages.add(new Page(R.string.section_title_properties, LandlordBuildingsFragment::newInstance));
                }
                break;
            case SECTION_INQUIRIES:
                if (sessionManager.hasAnyPermission(
                        PermissionConstants.INQUIRY_MY_THREADS_VIEW,
                        PermissionConstants.INQUIRY_THREAD_CREATE)) {
                    pages.add(new Page(R.string.section_title_inquiries, MessagesFragment::newInstance));
                }
                break;
            case SECTION_DEPOSITS:
                if (sessionManager.hasPermission(PermissionConstants.DEPOSIT_MY_VIEW)) {
                    pages.add(new Page(R.string.deposits_tab_mine, DepositsFragment::newMine));
                }
                if (sessionManager.hasAnyPermission(PermissionConstants.DEPOSIT_VIEW, PermissionConstants.DEPOSIT_CREATE)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, DepositsFragment::newInstance));
                }
                break;
            case SECTION_MAINTENANCE:
                if (sessionManager.hasAnyPermission(PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW,
                        PermissionConstants.MAINTENANCE_REQUEST_CREATE)) {
                    pages.add(new Page(R.string.maintenance_tab_mine, MaintenanceFragment::newMine));
                }
                if (sessionManager.hasPermission(PermissionConstants.MAINTENANCE_PROPERTY_REQUESTS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, MaintenanceFragment::newInstance));
                }
                break;
            default:
                if (sessionManager.hasPermission(PermissionConstants.BILL_MY_BILLS_VIEW)) {
                    pages.add(new Page(R.string.bills_section_mine, BillsFragment::newMine));
                }
                if (sessionManager.hasAnyPermission(
                        PermissionConstants.BILL_BILL_VIEW,
                        PermissionConstants.BILL_SUMMARY_VIEW,
                        PermissionConstants.BILL_RENTAL_VIEW,
                        PermissionConstants.BILL_RENT_GENERATE,
                        PermissionConstants.BILL_BILL_CREATE)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, BillsFragment::newInstance));
                }
                break;
        }
    }

    private void showPage(int index) {
        if (binding == null || index < 0 || index >= pages.size()) return;
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.section_content, pages.get(index).factory.create())
                .commit();
    }

    @StringRes
    private static int titleFor(int section) {
        switch (section) {
            case SECTION_APPLICATIONS:
                return R.string.section_title_applications;
            case SECTION_PROPERTIES:
                return R.string.section_title_properties;
            case SECTION_INQUIRIES:
                return R.string.section_title_inquiries;
            case SECTION_BILLS:
                return R.string.section_title_bills;
            case SECTION_DEPOSITS:
                return R.string.deposits_title;
            case SECTION_MAINTENANCE:
                return R.string.maintenance_title;
            default:
                return R.string.section_title_tours;
        }
    }

    private interface FragmentFactory {
        Fragment create();
    }

    private static final class Page {
        @StringRes final int labelRes;
        final FragmentFactory factory;

        Page(@StringRes int labelRes, FragmentFactory factory) {
            this.labelRes = labelRes;
            this.factory = factory;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
