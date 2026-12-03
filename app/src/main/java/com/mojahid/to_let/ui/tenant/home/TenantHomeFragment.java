package com.mojahid.to_let.ui.tenant.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentTenantHomeBinding;
import com.mojahid.to_let.databinding.ItemHomeCategoryChipBinding;
import com.mojahid.to_let.databinding.ItemHomeNeighborhoodBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.neighborhoods.NeighborhoodData;
import com.mojahid.to_let.ui.tenant.search.SearchFiltersBottomSheet;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Modern public home: minimal header, live search & filter sheet, category pills, listings, neighborhoods, and landlord CTA. */
public class TenantHomeFragment extends Fragment implements FeaturedPropertyAdapter.Listener {

    private static final long SEARCH_DEBOUNCE_MS = 350L;

    private static final String[] CATEGORIES = {
            TenantHomeViewModel.CATEGORY_ALL,
            TenantHomeViewModel.CATEGORY_APARTMENT,
            TenantHomeViewModel.CATEGORY_HOUSE,
            TenantHomeViewModel.CATEGORY_PENTHOUSE,
            TenantHomeViewModel.CATEGORY_STUDIO
    };
    private static final int[] CATEGORY_LABELS = {
            R.string.home_cat_all,
            R.string.home_cat_apartment,
            R.string.home_cat_house,
            R.string.home_cat_penthouse,
            R.string.home_cat_studio
    };
    private static final int[] CATEGORY_ICONS = {
            R.drawable.ic_cat_all,
            R.drawable.ic_cat_apartment,
            R.drawable.ic_cat_house,
            R.drawable.ic_cat_villa,
            R.drawable.ic_home_key
    };
    private static final int[] STEP_TITLES = {
            R.string.home_step_1_title,
            R.string.home_step_2_title,
            R.string.home_step_3_title
    };
    private static final int[] STEP_BODIES = {
            R.string.home_step_1_body,
            R.string.home_step_2_body,
            R.string.home_step_3_body
    };

    public static TenantHomeFragment newInstance() {
        return new TenantHomeFragment();
    }

    private FragmentTenantHomeBinding binding;
    private TenantHomeViewModel viewModel;
    private FeaturedPropertyAdapter adapter;
    private AppNavigator navigator;
    private final ItemHomeCategoryChipBinding[] categoryChips = new ItemHomeCategoryChipBinding[CATEGORIES.length];
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable pendingSearchRunnable;
    private boolean suppressSearchWatcher = false;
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
        binding.rvFeaturedProperties.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFeaturedProperties.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary, R.color.cta_mint);
        binding.swipeRefresh.setOnRefreshListener(viewModel::loadHome);

        setupSearchAndFilters();

        binding.btnSeeAll.setOnClickListener(v -> navigator.openSearchResults(
                viewModel.getSearchQuery(),
                selectedPropertyType(),
                null,
                viewModel.getMaxRent(),
                viewModel.getBedrooms()
        ));

        binding.btnHomeRetry.setOnClickListener(v -> viewModel.loadHome());
        binding.btnAllNeighborhoods.setOnClickListener(v -> navigator.openNeighborhoods());

        UiKit.attachPressScale(binding.btnLandlordCta);
        binding.btnLandlordCta.setOnClickListener(v -> navigator.openListYourHome());

        bindHeader();
        bindCategories();
        bindNeighborhoods();
        bindSteps();
        observeViewModel();
        viewModel.loadHome();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindHeader();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setupSearchAndFilters() {
        String existingQuery = viewModel.getSearchQuery();
        if (existingQuery != null && !existingQuery.isEmpty()) {
            suppressSearchWatcher = true;
            binding.etHomeSearch.setText(existingQuery);
            binding.etHomeSearch.setSelection(existingQuery.length());
            suppressSearchWatcher = false;
            binding.btnClearSearch.setVisibility(View.VISIBLE);
        }

        binding.etHomeSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressSearchWatcher || binding == null) return;
                String text = s != null ? s.toString() : "";
                binding.btnClearSearch.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
                cancelPendingSearch();
                pendingSearchRunnable = () -> viewModel.setSearchQuery(text);
                searchHandler.postDelayed(pendingSearchRunnable, SEARCH_DEBOUNCE_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                cancelPendingSearch();
                viewModel.setSearchQuery(v.getText() != null ? v.getText().toString() : null);
                hideKeyboard(v);
                v.clearFocus();
                return true;
            }
            return false;
        });

        binding.btnClearSearch.setOnClickListener(v -> {
            cancelPendingSearch();
            suppressSearchWatcher = true;
            binding.etHomeSearch.setText("");
            suppressSearchWatcher = false;
            binding.btnClearSearch.setVisibility(View.GONE);
            viewModel.setSearchQuery(null);
            hideKeyboard(binding.etHomeSearch);
            binding.etHomeSearch.clearFocus();
        });

        UiKit.attachPressScale(binding.btnSearchFilter);
        binding.btnSearchFilter.setOnClickListener(v -> openFilterSheet());
    }

    private void openFilterSheet() {
        hideKeyboard(binding.etHomeSearch);
        SearchFiltersBottomSheet sheet = SearchFiltersBottomSheet.newInstance(
                selectedPropertyType(),
                viewModel.getMaxRent(),
                viewModel.getBedrooms()
        );
        sheet.setOnApplyListener((propertyType, maxRent, bedrooms) ->
                viewModel.applyFilters(propertyType, maxRent, bedrooms));
        sheet.show(getChildFragmentManager(), "home_search_filters");
    }

    private void cancelPendingSearch() {
        if (pendingSearchRunnable != null) {
            searchHandler.removeCallbacks(pendingSearchRunnable);
            pendingSearchRunnable = null;
        }
    }

    private void hideKeyboard(@NonNull View view) {
        Context ctx = getContext();
        if (ctx == null) return;
        InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void bindHeader() {
        if (binding == null) return;
        UserDto user = viewModel.getCurrentUser();
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                PageHeaderView.greetingTitle(requireContext(), user),
                PageHeaderView.todaySubtitle(requireContext())
        );
    }

    private void bindCategories() {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        binding.chipGroupCategories.removeAllViews();
        for (int i = 0; i < CATEGORIES.length; i++) {
            final String category = CATEGORIES[i];
            ItemHomeCategoryChipBinding chipBinding = ItemHomeCategoryChipBinding.inflate(
                    inflater, binding.chipGroupCategories, false);
            chipBinding.ivCatIcon.setImageResource(CATEGORY_ICONS[i]);
            chipBinding.tvCatLabel.setText(CATEGORY_LABELS[i]);
            UiKit.attachPressScale(chipBinding.chipRoot);
            chipBinding.chipRoot.setOnClickListener(v -> viewModel.selectCategory(category));
            binding.chipGroupCategories.addView(chipBinding.getRoot());
            categoryChips[i] = chipBinding;
        }
    }

    private void updateCategoryChips(@Nullable String selected) {
        Context ctx = requireContext();
        int fgSelected = ContextCompat.getColor(ctx, R.color.home_chip_selected_fg);
        int fgNormalText = ContextCompat.getColor(ctx, R.color.text_primary);
        int fgNormalIcon = ContextCompat.getColor(ctx, R.color.text_secondary);

        for (int i = 0; i < CATEGORIES.length; i++) {
            ItemHomeCategoryChipBinding chip = categoryChips[i];
            if (chip == null) continue;
            boolean isSelected = CATEGORIES[i].equals(selected);
            chip.chipRoot.setBackgroundResource(isSelected
                    ? R.drawable.bg_home_cat_pill_selected
                    : R.drawable.bg_home_cat_pill_normal);
            chip.tvCatLabel.setTextColor(isSelected ? fgSelected : fgNormalText);
            chip.ivCatIcon.setImageTintList(ColorStateList.valueOf(isSelected ? fgSelected : fgNormalIcon));
        }
    }

    private void renderActiveFilterPills() {
        if (binding == null) return;
        binding.viewFilterActiveDot.setVisibility(viewModel.hasSheetFilters() ? View.VISIBLE : View.GONE);

        boolean hasActive = viewModel.hasActiveSearchOrFilters();
        binding.scrollActiveFilters.setVisibility(hasActive ? View.VISIBLE : View.GONE);
        binding.containerActiveFilters.removeAllViews();
        if (!hasActive) return;

        Context ctx = requireContext();
        String query = viewModel.getSearchQuery();
        if (query != null) {
            binding.containerActiveFilters.addView(createRemovableFilterPill(ctx, query, () -> {
                cancelPendingSearch();
                suppressSearchWatcher = true;
                binding.etHomeSearch.setText("");
                suppressSearchWatcher = false;
                binding.btnClearSearch.setVisibility(View.GONE);
                viewModel.setSearchQuery(null);
            }));
        }

        Double maxRent = viewModel.getMaxRent();
        if (maxRent != null) {
            String label = getString(R.string.home_filter_rent_cap, DateTimeUtils.formatCurrencyBdt(maxRent));
            binding.containerActiveFilters.addView(
                    createRemovableFilterPill(ctx, label, viewModel::clearMaxRent));
        }

        Integer bedrooms = viewModel.getBedrooms();
        if (bedrooms != null) {
            String label = getString(R.string.home_filter_beds_min, bedrooms);
            binding.containerActiveFilters.addView(
                    createRemovableFilterPill(ctx, label, viewModel::clearBedrooms));
        }

        TextView clearAll = new TextView(ctx);
        clearAll.setText(R.string.home_filter_clear_all);
        clearAll.setTextSize(12.5f);
        clearAll.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        clearAll.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        clearAll.setBackgroundResource(R.drawable.bg_link_ripple);
        clearAll.setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 6), UiKit.dp(ctx, 8), UiKit.dp(ctx, 6));
        clearAll.setOnClickListener(v -> resetAllSearchAndFilters());
        binding.containerActiveFilters.addView(clearAll);
    }

    @NonNull
    private TextView createRemovableFilterPill(
            @NonNull Context ctx,
            @NonNull String label,
            @NonNull Runnable onRemove
    ) {
        TextView pill = new TextView(ctx);
        pill.setText(String.format(Locale.getDefault(), "%s  ×", label));
        pill.setTextSize(12f);
        pill.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        pill.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        pill.setBackgroundResource(R.drawable.bg_home_live_pill);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 6), UiKit.dp(ctx, 12), UiKit.dp(ctx, 6));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(UiKit.dp(ctx, 8));
        pill.setLayoutParams(params);
        UiKit.attachPressScale(pill);
        pill.setOnClickListener(v -> onRemove.run());
        return pill;
    }

    private void resetAllSearchAndFilters() {
        cancelPendingSearch();
        suppressSearchWatcher = true;
        binding.etHomeSearch.setText("");
        suppressSearchWatcher = false;
        binding.btnClearSearch.setVisibility(View.GONE);
        hideKeyboard(binding.etHomeSearch);
        binding.etHomeSearch.clearFocus();
        viewModel.clearSearchAndFilters();
    }

    private void bindNeighborhoods() {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        binding.containerNeighborhoods.removeAllViews();
        for (NeighborhoodData.Area area : NeighborhoodData.ALL) {
            ItemHomeNeighborhoodBinding card = ItemHomeNeighborhoodBinding.inflate(
                    inflater, binding.containerNeighborhoods, false);
            card.getRoot().setClipToOutline(true);
            UiKit.attachPressScale(card.getRoot());

            card.tvNeighborhoodName.setText(area.nameRes);
            card.tvNeighborhoodTagline.setText(area.taglineRes);
            Glide.with(this)
                    .load(area.imageUrl)
                    .placeholder(R.drawable.bg_photo_placeholder)
                    .error(R.drawable.bg_photo_placeholder)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade(180))
                    .into(card.ivNeighborhoodPhoto);

            card.getRoot().setOnClickListener(v -> navigator.openNeighborhood(area.slug));
            binding.containerNeighborhoods.addView(card.getRoot());
        }
    }

    private void bindSteps() {
        Context ctx = requireContext();
        binding.containerSteps.removeAllViews();
        for (int i = 0; i < STEP_TITLES.length; i++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = UiKit.dp(ctx, 16);
            row.setLayoutParams(rowParams);

            TextView badge = new TextView(ctx);
            badge.setText(String.format(Locale.US, "%02d", i + 1));
            badge.setGravity(Gravity.CENTER);
            badge.setBackgroundResource(R.drawable.bg_home_step_badge);
            badge.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
            badge.setTextSize(12f);
            badge.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            row.addView(badge, new LinearLayout.LayoutParams(UiKit.dp(ctx, 32), UiKit.dp(ctx, 32)));

            LinearLayout textCol = new LinearLayout(ctx);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            textParams.setMarginStart(UiKit.dp(ctx, 12));
            row.addView(textCol, textParams);

            TextView heading = new TextView(ctx);
            heading.setText(STEP_TITLES[i]);
            heading.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            heading.setTextSize(14f);
            heading.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            textCol.addView(heading);

            TextView body = new TextView(ctx);
            body.setText(STEP_BODIES[i]);
            body.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            body.setTextSize(12.5f);
            body.setLineSpacing(0f, 1.38f);
            body.setPadding(0, UiKit.dp(ctx, 3), 0, 0);
            body.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo));
            textCol.addView(body);

            binding.containerSteps.addView(row);
        }
    }

    private void observeViewModel() {
        LifecycleOwner owner = getViewLifecycleOwner();
        viewModel.getSelectedCategory().observe(owner, category -> {
            updateCategoryChips(category);
            renderContentStates();
        });
        viewModel.getFiltersRevision().observe(owner, rev -> renderActiveFilterPills());
        viewModel.getListings().observe(owner, items -> {
            adapter.submitList(items != null ? items : Collections.emptyList());
            renderContentStates();
        });
        viewModel.getTotal().observe(owner, this::renderCounts);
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
    }

    private void renderCounts(@Nullable Integer total) {
        if (binding == null) return;
        if (total != null && total > 0) {
            binding.tvListingsCount.setText(String.valueOf(total));
            binding.tvListingsCount.setVisibility(View.VISIBLE);
            binding.tvSeeAll.setText(getString(R.string.home_see_all_count, total));
        } else {
            binding.tvListingsCount.setVisibility(View.GONE);
            binding.tvSeeAll.setText(R.string.home_see_all_plain);
        }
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

        String category = viewModel.getSelectedCategory().getValue();
        boolean allHomes = TenantHomeViewModel.CATEGORY_ALL.equals(category);
        boolean hasSearchOrSheetFilters = viewModel.hasActiveSearchOrFilters();

        if (hasSearchOrSheetFilters) {
            binding.tvHomeEmptyTitle.setText(R.string.home_empty_search_title);
            binding.tvHomeEmptyBody.setText(R.string.home_empty_search_body);
        } else if (allHomes) {
            binding.tvHomeEmptyTitle.setText(R.string.home_empty_all_title);
            binding.tvHomeEmptyBody.setText(R.string.home_empty_all_body);
        } else {
            binding.tvHomeEmptyTitle.setText(getString(
                    R.string.home_empty_type_title,
                    category != null ? category.toLowerCase(Locale.US) : ""
            ));
            binding.tvHomeEmptyBody.setText(R.string.home_empty_type_body);
        }

        Context ctx = requireContext();
        binding.slotHomeEmptyActions.removeAllViews();
        if (hasSearchOrSheetFilters) {
            Button clear = UiKit.createButton(ctx, getString(R.string.home_clear_search_filters),
                    UiKit.ButtonStyle.PRIMARY, v -> resetAllSearchAndFilters());
            binding.slotHomeEmptyActions.addView(clear);
        } else if (!allHomes) {
            Button showAll = UiKit.createButton(ctx, getString(R.string.home_show_all),
                    UiKit.ButtonStyle.PRIMARY, v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_ALL));
            binding.slotHomeEmptyActions.addView(showAll);
        }

        Button list = UiKit.createButton(ctx, getString(R.string.home_list_your_home),
                UiKit.ButtonStyle.OUTLINE, v -> navigator.openListYourHome());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (hasSearchOrSheetFilters || !allHomes) {
            params.topMargin = UiKit.dp(ctx, 10);
        }
        list.setLayoutParams(params);
        binding.slotHomeEmptyActions.addView(list);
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

    @Nullable
    private String selectedPropertyType() {
        String category = viewModel.getSelectedCategory().getValue();
        return TenantHomeViewModel.CATEGORY_ALL.equals(category) ? null : category;
    }

    @Override
    public void onPropertyClicked(@NonNull PropertyDto property) {
        navigator.openBuildingDetail(property.getId());
    }

    @Override
    public void onBookmarkToggled(@NonNull PropertyDto property, int position) {
        viewModel.toggleSavedProperty(property.getId());
        adapter.notifyItemChanged(position);
    }

    @Override
    public boolean isSaved(@NonNull String propertyId) {
        return viewModel.isPropertySaved(propertyId);
    }

    @Override
    public void onDestroyView() {
        cancelPendingSearch();
        if (skeletonPulse != null) {
            skeletonPulse.cancel();
            skeletonPulse = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
