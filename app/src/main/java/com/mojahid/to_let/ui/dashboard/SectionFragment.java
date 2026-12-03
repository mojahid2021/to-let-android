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
        SessionManager sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(titleFor(section)),
                getString(R.string.dashboard_title)
        );

        buildPages(section, sessionManager);
        if (pages.size() > 1) {
            binding.sectionTabs.setVisibility(View.VISIBLE);
            for (int i = 0; i < pages.size(); i++) {
                final int position = i;
                TextView tab = UiKit.createChip(requireContext(), getString(pages.get(i).labelRes),
                        v -> selectPage(position));
                tabViews.add(tab);
                binding.sectionTabs.addView(tab);
            }
        }
        if (!pages.isEmpty()) {
            selectPage(0);
        }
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
                if (sessionManager.hasAnyPermission(PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, LandlordVisitsFragment::newInstance));
                }
                break;
            case SECTION_APPLICATIONS:
                if (sessionManager.hasAnyPermission(PermissionConstants.BOOKING_MY_APPLICATIONS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_my_applications, TenantApplicationsFragment::newInstance));
                }
                if (sessionManager.hasAnyPermission(PermissionConstants.BOOKING_PROPERTY_APPLICATIONS_VIEW)) {
                    pages.add(new Page(R.string.section_tab_for_my_properties, LandlordApplicationsFragment::newInstance));
                }
                break;
            case SECTION_PROPERTIES:
                pages.add(new Page(R.string.section_title_properties, LandlordBuildingsFragment::newInstance));
                break;
            case SECTION_INQUIRIES:
                pages.add(new Page(R.string.section_title_inquiries, MessagesFragment::newInstance));
                break;
            default:
                pages.add(new Page(R.string.section_title_bills, BillsFragment::newInstance));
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
