package com.mojahid.to_let.ui.shell;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentMainShellBinding;
import com.mojahid.to_let.ui.account.AccountFragment;
import com.mojahid.to_let.ui.dashboard.DashboardFragment;
import com.mojahid.to_let.ui.saved.SavedHomesFragment;
import com.mojahid.to_let.ui.tenant.home.TenantHomeFragment;
import com.mojahid.to_let.ui.tenant.search.SearchResultsFragment;

/** Five-tab shell that mirrors the website header: Home, Explore, Saved, Dashboard, Account. */
public class MainShellFragment extends Fragment {

    public static final int TAB_HOME = 0;
    public static final int TAB_EXPLORE = 1;
    public static final int TAB_SAVED = 2;
    public static final int TAB_DASHBOARD = 3;
    public static final int TAB_ACCOUNT = 4;

    private static final String STATE_TAB_INDEX = "state_tab_index";

    private FragmentMainShellBinding binding;
    private int currentTab = TAB_HOME;
    private View[] navItems;
    private TextView[] navLabels;
    private Typeface fontRegular;
    private Typeface fontBold;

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
        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt(STATE_TAB_INDEX, TAB_HOME);
        }

        fontRegular = ResourcesCompat.getFont(requireContext(), R.font.archivo);
        fontBold = ResourcesCompat.getFont(requireContext(), R.font.archivo_bold);

        navItems = new View[]{binding.navHome, binding.navExplore, binding.navSaved, binding.navDashboard, binding.navAccount};
        navLabels = new TextView[]{binding.tvNavHome, binding.tvNavExplore, binding.tvNavSaved, binding.tvNavDashboard, binding.tvNavAccount};
        for (int i = 0; i < navItems.length; i++) {
            final int tab = i;
            navItems[i].setOnClickListener(v -> selectTab(tab));
        }
        markNav(currentTab);

        if (getChildFragmentManager().findFragmentById(R.id.shell_content_container) == null) {
            showTab(currentTab);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB_INDEX, currentTab);
    }

    public void selectTab(int tab) {
        if (binding == null || tab < TAB_HOME || tab > TAB_ACCOUNT) return;
        boolean shown = getChildFragmentManager().findFragmentById(R.id.shell_content_container) != null;
        if (tab == currentTab && shown) return;

        currentTab = tab;
        markNav(tab);
        showTab(tab, false);
    }

    public void openExploreWithSearchFocus() {
        if (binding == null) return;
        currentTab = TAB_EXPLORE;
        markNav(TAB_EXPLORE);
        showTab(TAB_EXPLORE, true);
    }

    /** Highlights the active tab. */
    private void markNav(int tab) {
        if (navItems == null) return;
        for (int i = 0; i < navItems.length; i++) {
            boolean selected = (i == tab);
            navItems[i].setSelected(selected);
            if (navLabels != null && navLabels[i] != null) {
                navLabels[i].setTypeface(selected ? fontBold : fontRegular);
            }
        }
    }

    /** Current tab index, so a screen can tell whether it is the visible tab. */
    public int getCurrentTab() {
        return currentTab;
    }

    private void showTab(int tab) {
        showTab(tab, false);
    }

    private void showTab(int tab, boolean focusExploreSearch) {
        Fragment fragment;
        if (tab == TAB_EXPLORE) {
            fragment = SearchResultsFragment.newInstance(null, null, null, null, null, focusExploreSearch);
        } else if (tab == TAB_SAVED) {
            fragment = SavedHomesFragment.newInstance();
        } else if (tab == TAB_DASHBOARD) {
            fragment = DashboardFragment.newInstance();
        } else if (tab == TAB_ACCOUNT) {
            fragment = AccountFragment.newInstance();
        } else {
            fragment = TenantHomeFragment.newInstance();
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
