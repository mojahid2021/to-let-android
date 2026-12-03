package com.mojahid.to_let.ui.shell;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.databinding.FragmentMainShellBinding;
import com.mojahid.to_let.ui.home.ProfileFragment;
import com.mojahid.to_let.ui.landlord.LandlordApplicationsFragment;
import com.mojahid.to_let.ui.landlord.LandlordBuildingsFragment;
import com.mojahid.to_let.ui.landlord.LandlordHomeFragment;
import com.mojahid.to_let.ui.landlord.LandlordVisitsFragment;
import com.mojahid.to_let.ui.messages.MessagesFragment;
import com.mojahid.to_let.ui.tenant.applications.TenantApplicationsFragment;
import com.mojahid.to_let.ui.tenant.home.TenantHomeFragment;
import com.mojahid.to_let.ui.tenant.visits.TenantVisitsFragment;

public class MainShellFragment extends Fragment {

    private static final String STATE_TAB_INDEX = "state_tab_index";
    private static final String STATE_LANDLORD_MODE = "state_landlord_mode";

    private FragmentMainShellBinding binding;
    private SessionManager sessionManager;
    private int currentTabIndex = 0;
    private boolean landlordMode = false;

    public static MainShellFragment newInstance() {
        return new MainShellFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentMainShellBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();

        if (savedInstanceState != null) {
            currentTabIndex = savedInstanceState.getInt(STATE_TAB_INDEX, 0);
            landlordMode = savedInstanceState.getBoolean(STATE_LANDLORD_MODE, false)
                    && sessionManager.isLandlordCapable();
        } else {
            landlordMode = sessionManager.isLandlordMode();
            currentTabIndex = 0;
        }

        binding.tab0.setOnClickListener(v -> selectTab(0));
        binding.tab1.setOnClickListener(v -> selectTab(1));
        binding.tab2.setOnClickListener(v -> selectTab(2));
        binding.tab3.setOnClickListener(v -> selectTab(3));
        binding.tab4.setOnClickListener(v -> selectTab(4));

        configureTabsForMode();
        updateTabSelectionUi();
        if (getChildFragmentManager().findFragmentById(R.id.shell_content_container) == null) {
            showTabFragment(currentTabIndex);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB_INDEX, currentTabIndex);
        outState.putBoolean(STATE_LANDLORD_MODE, landlordMode);
    }

    public void selectTab(int tabIndex) {
        if (tabIndex < 0 || tabIndex > 4) return;
        if (currentTabIndex == tabIndex
                && getChildFragmentManager().findFragmentById(R.id.shell_content_container) != null) {
            return;
        }
        currentTabIndex = tabIndex;
        updateTabSelectionUi();
        showTabFragment(tabIndex);
    }

    public void setLandlordMode(boolean enabled) {
        boolean target = enabled && sessionManager.isLandlordCapable();
        sessionManager.setLandlordMode(target);
        if (landlordMode == target) return;
        landlordMode = target;
        currentTabIndex = 0;
        configureTabsForMode();
        updateTabSelectionUi();
        showTabFragment(0);
    }

    public void syncWorkspaceModeFromSession() {
        if (sessionManager == null || binding == null) return;
        boolean desired = sessionManager.isLandlordMode();
        if (desired != landlordMode) {
            landlordMode = desired;
            currentTabIndex = 0;
            configureTabsForMode();
            updateTabSelectionUi();
            showTabFragment(0);
        }
    }

    private void configureTabsForMode() {
        if (landlordMode) {
            setTabMeta(binding.tab0, binding.tab0Icon, R.drawable.ic_home_tab, R.string.tab_home);
            setTabMeta(binding.tab1, binding.tab1Icon, R.drawable.ic_buildings, R.string.tab_buildings);
            setTabMeta(binding.tab2, binding.tab2Icon, R.drawable.ic_document, R.string.tab_apps);
            setTabMeta(binding.tab3, binding.tab3Icon, R.drawable.ic_calendar_outline, R.string.tab_visits);
            setTabMeta(binding.tab4, binding.tab4Icon, R.drawable.ic_person_outline, R.string.tab_profile);
        } else {
            setTabMeta(binding.tab0, binding.tab0Icon, R.drawable.ic_home_tab, R.string.tab_home);
            setTabMeta(binding.tab1, binding.tab1Icon, R.drawable.ic_calendar_outline, R.string.tab_visits);
            setTabMeta(binding.tab2, binding.tab2Icon, R.drawable.ic_document, R.string.tab_applied);
            setTabMeta(binding.tab3, binding.tab3Icon, R.drawable.ic_messages, R.string.tab_messages);
            setTabMeta(binding.tab4, binding.tab4Icon, R.drawable.ic_person_outline, R.string.tab_profile);
        }
    }

    private void setTabMeta(
            @NonNull FrameLayout button,
            @NonNull ImageView icon,
            @DrawableRes int iconRes,
            @StringRes int labelRes
    ) {
        icon.setImageResource(iconRes);
        button.setContentDescription(getString(labelRes));
    }

    private void updateTabSelectionUi() {
        boolean homeActive = currentTabIndex == 0;
        binding.tab0Icon.setImageResource(homeActive ? R.drawable.ic_home_filled : R.drawable.ic_home_tab);
        applyTabState(binding.tab0, binding.tab0Icon, homeActive);
        applyTabState(binding.tab1, binding.tab1Icon, currentTabIndex == 1);
        applyTabState(binding.tab2, binding.tab2Icon, currentTabIndex == 2);
        applyTabState(binding.tab3, binding.tab3Icon, currentTabIndex == 3);
        applyTabState(binding.tab4, binding.tab4Icon, currentTabIndex == 4);
    }

    private void applyTabState(
            @NonNull FrameLayout pill,
            @NonNull ImageView icon,
            boolean active
    ) {
        pill.setBackgroundResource(
                active ? R.drawable.bg_floating_nav_active : R.drawable.bg_floating_nav_inactive
        );
        int iconTint = ContextCompat.getColor(
                requireContext(), active ? R.color.white : R.color.text_primary
        );
        icon.setColorFilter(iconTint);
    }

    private void showTabFragment(int index) {
        Fragment fragment;
        if (landlordMode) {
            switch (index) {
                case 1:
                    fragment = LandlordBuildingsFragment.newInstance();
                    break;
                case 2:
                    fragment = LandlordApplicationsFragment.newInstance();
                    break;
                case 3:
                    fragment = LandlordVisitsFragment.newInstance();
                    break;
                case 4:
                    fragment = ProfileFragment.newInstance();
                    break;
                default:
                    fragment = LandlordHomeFragment.newInstance();
                    break;
            }
        } else {
            switch (index) {
                case 1:
                    fragment = TenantVisitsFragment.newInstance();
                    break;
                case 2:
                    fragment = TenantApplicationsFragment.newInstance();
                    break;
                case 3:
                    fragment = MessagesFragment.newInstance();
                    break;
                case 4:
                    fragment = ProfileFragment.newInstance();
                    break;
                default:
                    fragment = TenantHomeFragment.newInstance();
                    break;
            }
        }

        getChildFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.shell_content_container, fragment)
                .commit();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
