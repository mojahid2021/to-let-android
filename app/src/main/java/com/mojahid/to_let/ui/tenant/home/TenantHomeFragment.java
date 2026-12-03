package com.mojahid.to_let.ui.tenant.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentTenantHomeBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Modern public home: header with clickable search launcher to Explore, category filter chips, and property listings grid. */
public class TenantHomeFragment extends Fragment implements FeaturedPropertyAdapter.Listener {

    public static TenantHomeFragment newInstance() {
        return new TenantHomeFragment();
    }

    private FragmentTenantHomeBinding binding;
    private TenantHomeViewModel viewModel;
    private FeaturedPropertyAdapter adapter;
    private AppNavigator navigator;
    @Nullable
    private ObjectAnimator skeletonPulse;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentTenantHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        navigator = (AppNavigator) requireActivity();
        viewModel = new ViewModelProvider(this).get(TenantHomeViewModel.class);

        adapter = new FeaturedPropertyAdapter(this);
        binding.rvFeaturedProperties.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvFeaturedProperties.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary, R.color.cta_mint);
        binding.swipeRefresh.setOnRefreshListener(viewModel::loadHome);

        setupSearchLauncher();

        binding.btnHomeRetry.setOnClickListener(v -> viewModel.loadHome());

        bindHeader();
        observeViewModel();
        viewModel.loadHome();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindHeader();
    }

    private void setupSearchLauncher() {
        binding.pageHeader.enableSearchLauncher(
                getString(R.string.search_place_hint),
                v -> navigator.openExploreSearch()
        );

        List<PageHeaderView.FilterChipItem> chips = Arrays.asList(
                new PageHeaderView.FilterChipItem(
                        TenantHomeViewModel.CATEGORY_ALL,
                        R.string.home_cat_all,
                        R.drawable.ic_cat_all
                ),
                new PageHeaderView.FilterChipItem(
                        TenantHomeViewModel.CATEGORY_APARTMENT,
                        R.string.home_cat_apartment,
                        R.drawable.ic_cat_apartment
                ),
                new PageHeaderView.FilterChipItem(
                        TenantHomeViewModel.CATEGORY_HOUSE,
                        R.string.home_cat_house,
                        R.drawable.ic_cat_house
                ),
                new PageHeaderView.FilterChipItem(
                        TenantHomeViewModel.CATEGORY_PENTHOUSE,
                        R.string.home_cat_penthouse,
                        R.drawable.ic_cat_villa
                ),
                new PageHeaderView.FilterChipItem(
                        TenantHomeViewModel.CATEGORY_STUDIO,
                        R.string.home_cat_studio,
                        R.drawable.ic_home_key
                )
        );

        binding.pageHeader.setFilterChips(
                chips,
                viewModel.getSelectedCategory().getValue(),
                key -> viewModel.selectCategory(key != null ? key : TenantHomeViewModel.CATEGORY_ALL)
        );
    }

    private void bindHeader() {
        if (binding == null) return;
        UserDto user = viewModel.getCurrentUser();
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                "",
                PageHeaderView.greetingTitle(requireContext(), user)
                        + " · "
                        + PageHeaderView.todaySubtitle(requireContext())
        );
        binding.pageHeader.showBrandLogo();
    }

    private void observeViewModel() {
        LifecycleOwner owner = getViewLifecycleOwner();
        viewModel.getListings().observe(owner, items -> {
            adapter.submitList(items != null ? items : Collections.emptyList());
            renderContentStates();
        });
        viewModel.getLoading().observe(owner, isLoading -> {
            boolean active = Boolean.TRUE.equals(isLoading);
            if (!active) {
                binding.swipeRefresh.setRefreshing(false);
            }
            renderContentStates();
        });
        viewModel.getErrorMessage().observe(owner, message -> {
            boolean hasError = message != null && !message.trim().isEmpty();
            binding.tvHomeError.setText(message);
            binding.layoutHomeError.setVisibility(hasError ? View.VISIBLE : View.GONE);
        });
        viewModel.getSelectedCategory().observe(owner, category ->
                binding.pageHeader.setSelectedFilterChip(category)
        );
    }

    private void renderContentStates() {
        if (binding == null) return;
        List<PropertyDto> items = viewModel.getListings().getValue();
        boolean loadingNow = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        boolean hasItems = items != null && !items.isEmpty();

        boolean showSkeleton = loadingNow && !hasItems;
        binding.layoutHomeSkeleton.setVisibility(showSkeleton ? View.VISIBLE : View.GONE);
        updateSkeletonAnimation(showSkeleton);

        binding.rvFeaturedProperties.setVisibility(hasItems ? View.VISIBLE : View.GONE);

        boolean empty = !loadingNow && !hasItems;
        binding.layoutHomeEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) return;

        Context ctx = requireContext();
        binding.slotHomeEmptyActions.removeAllViews();

        String category = viewModel.getSelectedCategory().getValue();
        boolean isCategoryFiltered = category != null && !TenantHomeViewModel.CATEGORY_ALL.equals(category);
        if (isCategoryFiltered) {
            binding.tvHomeEmptyTitle.setText(getString(R.string.home_empty_type_title, categoryLabel(category)));
            binding.tvHomeEmptyBody.setText(R.string.home_empty_type_body);
            Button showAll = UiKit.createButton(ctx, getString(R.string.home_show_all),
                    UiKit.ButtonStyle.PRIMARY, v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_ALL));
            binding.slotHomeEmptyActions.addView(showAll);
        } else {
            binding.tvHomeEmptyTitle.setText(R.string.home_empty_all_title);
            binding.tvHomeEmptyBody.setText(R.string.home_empty_all_body);
            Button list = UiKit.createButton(ctx, getString(R.string.home_list_your_home),
                    UiKit.ButtonStyle.OUTLINE, v -> navigator.openListYourHome());
            binding.slotHomeEmptyActions.addView(list);
        }
    }

    @NonNull
    private String categoryLabel(@NonNull String category) {
        switch (category) {
            case TenantHomeViewModel.CATEGORY_APARTMENT:
                return getString(R.string.home_cat_apartment);
            case TenantHomeViewModel.CATEGORY_HOUSE:
                return getString(R.string.home_cat_house);
            case TenantHomeViewModel.CATEGORY_PENTHOUSE:
                return getString(R.string.home_cat_penthouse);
            case TenantHomeViewModel.CATEGORY_STUDIO:
                return getString(R.string.home_cat_studio);
            default:
                return getString(R.string.home_cat_all);
        }
    }

    private void updateSkeletonAnimation(boolean active) {
        if (binding == null) return;
        if (active) {
            if (skeletonPulse == null) {
                skeletonPulse = ObjectAnimator.ofFloat(binding.layoutHomeSkeleton, View.ALPHA, 1f, 0.45f);
                skeletonPulse.setDuration(750);
                skeletonPulse.setRepeatMode(ValueAnimator.REVERSE);
                skeletonPulse.setRepeatCount(ValueAnimator.INFINITE);
            }
            if (!skeletonPulse.isRunning()) {
                skeletonPulse.start();
            }
        } else {
            if (skeletonPulse != null) {
                skeletonPulse.cancel();
            }
            binding.layoutHomeSkeleton.setAlpha(1f);
        }
    }

    @Override
    public void onPropertyClicked(@NonNull PropertyDto property) {
        navigator.openBuildingDetail(property.getId());
    }

    @Override
    public void onDestroyView() {
        if (skeletonPulse != null) {
            skeletonPulse.cancel();
            skeletonPulse = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
