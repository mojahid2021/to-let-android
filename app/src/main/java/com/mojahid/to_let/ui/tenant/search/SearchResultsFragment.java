package com.mojahid.to_let.ui.tenant.search;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;
import com.mojahid.to_let.ui.engagement.EngagementDialogs;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentSearchResultsBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class SearchResultsFragment extends Fragment {

    private static final String ARG_CITY = "arg_city";
    private static final String ARG_TYPE = "arg_type";
    private static final String ARG_MIN_RENT = "arg_min_rent";
    private static final String ARG_MAX_RENT = "arg_max_rent";
    private static final String ARG_BEDROOMS = "arg_bedrooms";
    private static final String ARG_FOCUS_SEARCH = "arg_focus_search";
    private static final String ARG_EXTRAS = "arg_extras";
    private static final long SEARCH_DEBOUNCE_MS = 350L;

    private FragmentSearchResultsBinding binding;
    private SearchResultsViewModel viewModel;
    private SessionManager sessionManager;
    private AppNavigator navigator;
    private SearchPropertyAdapter adapter;
    private GridLayoutManager gridLayoutManager;
    private boolean isMapMode = false;
    private boolean isGridLayout = true;
    private boolean suppressSearchWatcher = false;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable pendingSearchRunnable;
    @Nullable
    private PropertyDto selectedMapProperty;

    public static SearchResultsFragment newInstance(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        return newInstance(city, propertyType, minRent, maxRent, bedrooms, false);
    }

    public static SearchResultsFragment newInstance(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms,
            @Nullable Map<String, String> extras
    ) {
        SearchResultsFragment fragment = newInstance(city, propertyType, minRent, maxRent, bedrooms, false);
        if (extras != null && !extras.isEmpty()) {
            fragment.requireArguments().putSerializable(ARG_EXTRAS, new HashMap<>(extras));
        }
        return fragment;
    }

    public static SearchResultsFragment newInstance(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms,
            boolean focusSearch
    ) {
        SearchResultsFragment fragment = new SearchResultsFragment();
        Bundle args = new Bundle();
        if (city != null) args.putString(ARG_CITY, city);
        if (propertyType != null) args.putString(ARG_TYPE, propertyType);
        if (minRent != null) args.putDouble(ARG_MIN_RENT, minRent);
        if (maxRent != null) args.putDouble(ARG_MAX_RENT, maxRent);
        if (bedrooms != null) args.putInt(ARG_BEDROOMS, bedrooms);
        if (focusSearch) args.putBoolean(ARG_FOCUS_SEARCH, true);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentSearchResultsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SearchResultsViewModel.class);
        sessionManager = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();

        Bundle args = getArguments();
        if (args != null && viewModel.getResults().getValue() != null && viewModel.getResults().getValue().isEmpty()) {
            viewModel.setInitialFilters(
                    args.getString(ARG_CITY, null),
                    args.getString(ARG_TYPE, null),
                    args.containsKey(ARG_MIN_RENT) ? args.getDouble(ARG_MIN_RENT) : null,
                    args.containsKey(ARG_MAX_RENT) ? args.getDouble(ARG_MAX_RENT) : null,
                    args.containsKey(ARG_BEDROOMS) ? args.getInt(ARG_BEDROOMS) : null
            );
            Serializable savedExtras = args.getSerializable(ARG_EXTRAS);
            if (savedExtras instanceof Map) {
                Map<String, String> restored = new HashMap<>();
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) savedExtras).entrySet()) {
                    restored.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
                viewModel.setExtras(restored);
            }
        }

        setupMap();
        setupRecycler();
        setupListeners();
        observeViewModel();

        setSearchQueryText(viewModel.getCity());
        renderActiveFilterChips();
        renderResultSummary();
        viewModel.searchFirstPage();

        if (args != null && args.getBoolean(ARG_FOCUS_SEARCH, false)) {
            args.remove(ARG_FOCUS_SEARCH);
            binding.etSearch.postDelayed(this::focusSearchBox, 120L);
        }
    }

    private void focusSearchBox() {
        if (!isAdded() || binding == null) return;
        binding.etSearch.requestFocus();
        binding.etSearch.performClick();
        Context ctx = getContext();
        if (ctx != null) {
            InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    private void setupMap() {
        binding.mapView.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapView.setMultiTouchControls(true);
        binding.mapView.getController().setZoom(13.0);
        binding.mapView.getController().setCenter(new GeoPoint(23.8103, 90.4125));
    }

    private void setupRecycler() {
        adapter = new SearchPropertyAdapter(property -> {
            if (navigator != null && property.getId() != null) {
                navigator.openBuildingDetail(property.getId());
            }
        });
        gridLayoutManager = new GridLayoutManager(requireContext(), isGridLayout ? 2 : 1);
        binding.rvSearchResults.setLayoutManager(gridLayoutManager);
        binding.rvSearchResults.setAdapter(adapter);
        binding.rvSearchResults.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && gridLayoutManager.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    viewModel.loadNextPageIfAvailable();
                }
            }
        });
    }

    private void setupListeners() {
        bindHeader();
        UiKit.attachPressScale(binding.btnFilter);

        binding.btnMapBack.setOnClickListener(v -> {
            if (getParentFragment() instanceof MainShellFragment) {
                setMapMode(false);
            } else if (navigator != null) {
                navigator.navigateBack();
            }
        });
        binding.btnMapSearch.setOnClickListener(v -> openFilterSheet());

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.searchFirstPage());

        setupSearchInput();

        binding.btnFilter.setOnClickListener(v -> {
            clearSearchFocus();
            openFilterSheet();
        });

        boolean canSaveSearch = sessionManager.hasToken()
                && sessionManager.hasPermission(PermissionConstants.SEARCH_SAVED_SEARCH_CREATE);
        binding.btnSaveSearch.setVisibility(canSaveSearch ? View.VISIBLE : View.GONE);
        binding.btnSaveSearch.setOnClickListener(v -> {
            SavedSearchDto.Criteria criteria = new SavedSearchDto.Criteria();
            criteria.city = viewModel.getCity();
            criteria.propertyType = viewModel.getPropertyType();
            criteria.minRent = viewModel.getMinRent();
            criteria.maxRent = viewModel.getMaxRent();
            criteria.bedrooms = viewModel.getBedrooms();
            criteria.setExtras(viewModel.getExtras());
            EngagementDialogs.showSaveSearch(requireContext(), criteria);
        });

        binding.btnToggleLayout.setOnClickListener(v -> toggleGridListLayout());
        binding.btnModeMap.setOnClickListener(v -> setMapMode(true));
        binding.btnOverlayList.setOnClickListener(v -> setMapMode(false));
        binding.btnOverlayMap.setOnClickListener(v -> setMapMode(true));

        binding.cardMapPreview.setOnClickListener(v -> {
            if (selectedMapProperty != null && navigator != null && selectedMapProperty.getId() != null) {
                navigator.openBuildingDetail(selectedMapProperty.getId());
            }
        });
        binding.btnMapFavorite.setOnClickListener(v -> {
            if (selectedMapProperty != null && selectedMapProperty.getId() != null) {
                boolean saved = sessionManager.toggleSavedProperty(selectedMapProperty.getId());
                ((ToLetApplication) requireActivity().getApplication()).getEngagementRepository()
                        .syncFavorite(selectedMapProperty.getId(), saved);
                updateMapFavoriteIcon(selectedMapProperty.getId());
            }
        });

        binding.btnClearFilters.setOnClickListener(v -> {
            viewModel.clearAllFilters();
            setSearchQueryText(null);
            if (!(getParentFragment() instanceof MainShellFragment)) {
                bindHeader();
            }
            renderActiveFilterChips();
            renderResultSummary();
            viewModel.searchFirstPage();
        });

        binding.btnTryDhaka.setOnClickListener(v -> retryWithCity("Dhaka"));
        binding.btnTryChattogram.setOnClickListener(v -> retryWithCity("Chattogram"));
    }

    private void setupSearchInput() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressSearchWatcher || binding == null) return;
                String text = s != null ? s.toString() : "";
                binding.btnClearSearch.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
                cancelPendingSearch();
                pendingSearchRunnable = () -> applySearchQuery(text);
                searchHandler.postDelayed(pendingSearchRunnable, SEARCH_DEBOUNCE_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitCurrentSearch();
                return true;
            }
            return false;
        });

        binding.btnSearchSubmit.setOnClickListener(v -> submitCurrentSearch());

        binding.btnClearSearch.setOnClickListener(v -> {
            setSearchQueryText(null);
            clearSearchFocus();
            applySearchQuery("");
        });
    }

    private void submitCurrentSearch() {
        if (!isAdded() || binding == null) return;
        cancelPendingSearch();
        String text = binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "";
        clearSearchFocus();
        applySearchQuery(text);
    }

    private void applySearchQuery(@NonNull String query) {
        if (!isAdded() || binding == null) return;
        String normalized = query.trim().isEmpty() ? null : query.trim();
        if (!Objects.equals(normalized, viewModel.getCity())) {
            viewModel.setCity(normalized);
            if (!(getParentFragment() instanceof MainShellFragment)) {
                bindHeader();
            }
            renderResultSummary();
            viewModel.searchFirstPage();
        }
    }

    private void setSearchQueryText(@Nullable String query) {
        cancelPendingSearch();
        if (binding == null) return;
        String text = query != null ? query : "";
        suppressSearchWatcher = true;
        binding.etSearch.setText(text);
        if (!text.isEmpty()) {
            binding.etSearch.setSelection(text.length());
        }
        suppressSearchWatcher = false;
        binding.btnClearSearch.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void clearSearchFocus() {
        if (binding == null) return;
        Context ctx = getContext();
        if (ctx != null) {
            InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(binding.etSearch.getWindowToken(), 0);
            }
        }
        binding.etSearch.clearFocus();
    }

    private void cancelPendingSearch() {
        if (pendingSearchRunnable != null) {
            searchHandler.removeCallbacks(pendingSearchRunnable);
            pendingSearchRunnable = null;
        }
    }

    private void toggleGridListLayout() {
        isGridLayout = !isGridLayout;
        gridLayoutManager.setSpanCount(isGridLayout ? 2 : 1);
        binding.btnToggleLayout.setImageResource(
                isGridLayout ? R.drawable.ic_dashboard_outline : R.drawable.ic_list_view
        );
    }

    private void bindHeader() {
        if (binding == null) return;
        boolean inShellTab = getParentFragment() instanceof MainShellFragment;
        if (inShellTab) {
            PageHeaderView.bindTab(
                    binding.pageHeader,
                    this,
                    getString(R.string.tab_explore),
                    getString(R.string.header_explore_subtitle)
            );
        } else {
            String city = viewModel.getCity();
            String title = (city != null && !city.isEmpty()) ? city : getString(R.string.tab_explore);
            PageHeaderView.bindBack(
                    binding.pageHeader,
                    this,
                    title,
                    getString(R.string.header_explore_subtitle)
            );
        }
    }

    private void retryWithCity(@NonNull String city) {
        viewModel.clearAllFilters();
        viewModel.setCity(city);
        setSearchQueryText(city);
        if (!(getParentFragment() instanceof MainShellFragment)) {
            bindHeader();
        }
        renderActiveFilterChips();
        renderResultSummary();
        viewModel.searchFirstPage();
    }

    private void openFilterSheet() {
        clearSearchFocus();
        SearchFiltersBottomSheet sheet = SearchFiltersBottomSheet.newInstance(
                viewModel.getPropertyType(),
                viewModel.getMaxRent(),
                viewModel.getBedrooms(),
                viewModel.getExtras()
        );
        sheet.setOnApplyListener((propertyType, maxRent, bedrooms, extras) -> {
            viewModel.setExtras(extras);
            String queryText = binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : null;
            viewModel.setCity(queryText);
            viewModel.setFilters(propertyType, maxRent, bedrooms);
            if (!(getParentFragment() instanceof MainShellFragment)) {
                bindHeader();
            }
            renderActiveFilterChips();
            renderResultSummary();
            viewModel.searchFirstPage();
        });
        sheet.show(getChildFragmentManager(), "search_filters");
    }

    private void setMapMode(boolean mapMode) {
        isMapMode = mapMode;
        updateVisibilityForResults(viewModel.getResults().getValue());
    }

    private void renderResultSummary() {
        if (binding == null) return;
        String target = viewModel.getCity();
        if (target == null || target.isEmpty()) {
            if (viewModel.getPropertyType() != null) {
                target = formatType(viewModel.getPropertyType());
            } else {
                target = getString(R.string.search_results_all);
            }
        }
        String full = getString(R.string.search_results_for, target);
        int start = full.indexOf(target);
        if (start >= 0) {
            SpannableStringBuilder sb = new SpannableStringBuilder(full);
            int highlightColor = ContextCompat.getColor(requireContext(), R.color.brand_primary);
            sb.setSpan(new ForegroundColorSpan(highlightColor), start, start + target.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new StyleSpan(Typeface.BOLD), start, start + target.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            binding.tvResultSummary.setText(sb);
        } else {
            binding.tvResultSummary.setText(full);
        }
    }

    private void renderActiveFilterChips() {
        boolean hasFilter = viewModel.getMaxRent() != null
                || viewModel.getBedrooms() != null
                || viewModel.getPropertyType() != null;
        binding.viewFilterActiveDot.setVisibility(hasFilter ? View.VISIBLE : View.GONE);
        binding.layoutActiveChips.removeAllViews();
        boolean hasAny = false;

        if (viewModel.getMaxRent() != null) {
            hasAny = true;
            addRemovableChip(
                    String.format(Locale.US, "Up to ৳ %,d ×", Math.round(viewModel.getMaxRent())),
                    v -> {
                        viewModel.setFilters(viewModel.getPropertyType(), null, viewModel.getBedrooms());
                        renderActiveFilterChips();
                        renderResultSummary();
                        viewModel.searchFirstPage();
                    }
            );
        }
        if (viewModel.getBedrooms() != null) {
            hasAny = true;
            int beds = viewModel.getBedrooms();
            addRemovableChip(
                    beds >= 3 ? "3+ bedrooms ×" : (beds + (beds == 1 ? " bedroom ×" : " bedrooms ×")),
                    v -> {
                        viewModel.setFilters(viewModel.getPropertyType(), viewModel.getMaxRent(), null);
                        renderActiveFilterChips();
                        renderResultSummary();
                        viewModel.searchFirstPage();
                    }
            );
        }
        if (viewModel.getPropertyType() != null) {
            hasAny = true;
            addRemovableChip(
                    formatType(viewModel.getPropertyType()) + " ×",
                    v -> {
                        viewModel.setFilters(null, viewModel.getMaxRent(), viewModel.getBedrooms());
                        renderActiveFilterChips();
                        renderResultSummary();
                        viewModel.searchFirstPage();
                    }
            );
        }

        binding.scrollActiveFilters.setVisibility(hasAny ? View.VISIBLE : View.GONE);
    }

    private void addRemovableChip(@NonNull String label, @NonNull View.OnClickListener onClick) {
        TextView chip = new TextView(requireContext());
        chip.setText(label);
        chip.setTextSize(12.5f);
        chip.setTypeface(chip.getTypeface(), Typeface.BOLD);
        chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_on_primary));
        chip.setBackgroundResource(R.drawable.bg_chip_selected);
        int hPad = dp(13);
        int vPad = dp(7);
        chip.setPadding(hPad, vPad, hPad, vPad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);
        chip.setOnClickListener(onClick);
        binding.layoutActiveChips.addView(chip);
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            if (!loading) {
                binding.swipeRefresh.setRefreshing(false);
            }
            binding.progressLoading.setVisibility(
                    loading && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getResults().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            populateMapMarkers(list);
            updateVisibilityForResults(list);
        });
    }

    private void updateVisibilityForResults(@Nullable List<PropertyDto> list) {
        boolean empty = list == null || list.isEmpty();
        boolean loading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        if (empty && !loading) {
            binding.layoutMapMode.setVisibility(View.GONE);
            binding.layoutListContainer.setVisibility(View.VISIBLE);
            binding.swipeRefresh.setVisibility(View.GONE);
            binding.layoutNoResults.setVisibility(View.VISIBLE);
        } else if (isMapMode) {
            binding.layoutListContainer.setVisibility(View.GONE);
            binding.layoutMapMode.setVisibility(View.VISIBLE);
        } else {
            binding.layoutMapMode.setVisibility(View.GONE);
            binding.layoutListContainer.setVisibility(View.VISIBLE);
            binding.layoutNoResults.setVisibility(View.GONE);
            binding.swipeRefresh.setVisibility(View.VISIBLE);
        }
    }

    private void populateMapMarkers(@Nullable List<PropertyDto> list) {
        binding.mapView.getOverlays().clear();
        selectedMapProperty = null;
        binding.cardMapPreview.setVisibility(View.GONE);
        if (list == null || list.isEmpty()) {
            binding.tvMapNoPins.setVisibility(View.GONE);
            binding.mapView.invalidate();
            return;
        }

        GeoPoint firstPoint = null;
        PropertyDto firstPinned = null;
        int pinCount = 0;
        for (PropertyDto prop : list) {
            if (!prop.hasCoordinates()) {
                continue;
            }
            pinCount++;
            GeoPoint point = new GeoPoint(prop.getLatitude(), prop.getLongitude());
            if (firstPoint == null) {
                firstPoint = point;
                firstPinned = prop;
            }
            Marker marker = new Marker(binding.mapView);
            marker.setPosition(point);
            marker.setTitle(prop.getTitle());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setOnMarkerClickListener((m, mapView) -> {
                showMapPreview(prop);
                return true;
            });
            binding.mapView.getOverlays().add(marker);
        }

        binding.tvMapNoPins.setVisibility(pinCount == 0 ? View.VISIBLE : View.GONE);
        if (firstPoint != null) {
            binding.mapView.getController().setCenter(firstPoint);
        }
        if (firstPinned != null) {
            showMapPreview(firstPinned);
        } else {
            showMapPreview(list.get(0));
        }
        binding.mapView.invalidate();
    }

    private void showMapPreview(@NonNull PropertyDto prop) {
        selectedMapProperty = prop;
        binding.cardMapPreview.setVisibility(View.VISIBLE);
        binding.tvMapPreviewTitle.setText(prop.getTitle());

        String location = PropertyCardBinder.formatLocation(prop);
        binding.tvMapPreviewAddress.setText(location);

        String cover = prop.getImages().isEmpty() ? null : prop.getImages().get(0);
        ImageLoader.loadMediaKey(binding.ivMapPreview, cover);

        FlatDto flat = PropertyCardBinder.pickRepresentativeFlat(prop.getFlats());
        if (flat != null) {
            if (flat.getRentAmount() > 0) {
                String currency = flat.getCurrency() != null && !flat.getCurrency().trim().isEmpty()
                        ? flat.getCurrency() : prop.getCurrency();
                binding.layoutMapPreviewPrice.setVisibility(View.VISIBLE);
                binding.tvMapPreviewPrice.setText(DateTimeUtils.formatCurrency(flat.getRentAmount(), currency));
            } else {
                binding.layoutMapPreviewPrice.setVisibility(View.GONE);
            }
            binding.ivMapPreviewSpec.setImageResource(R.drawable.ic_bed);
            int beds = flat.getBedrooms();
            binding.tvMapPreviewSpec.setText(beds <= 0
                    ? getString(R.string.property_studio)
                    : getResources().getQuantityString(R.plurals.property_beds_count, beds, beds));
        } else {
            if (prop.getMinRent() != null && prop.getMinRent() > 0) {
                binding.layoutMapPreviewPrice.setVisibility(View.VISIBLE);
                binding.tvMapPreviewPrice.setText(DateTimeUtils.formatCurrency(prop.getMinRent(), prop.getCurrency()));
            } else {
                binding.layoutMapPreviewPrice.setVisibility(View.GONE);
            }
            binding.ivMapPreviewSpec.setImageResource(R.drawable.ic_cat_apartment);
            int floors = prop.getTotalFloors();
            binding.tvMapPreviewSpec.setText(getResources().getQuantityString(
                    R.plurals.property_floors_count, floors, floors));
        }

        binding.tvMapPreviewType.setText(formatType(prop.getPropertyType()));
        if (prop.getId() != null) {
            updateMapFavoriteIcon(prop.getId());
        }
    }

    private void updateMapFavoriteIcon(@NonNull String propertyId) {
        boolean saved = sessionManager.isPropertySaved(propertyId);
        binding.ivMapFavorite.setImageResource(
                saved ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline
        );
        binding.ivMapFavorite.setColorFilter(
                ContextCompat.getColor(requireContext(), R.color.favorite_heart)
        );
    }

    @NonNull
    private static String formatType(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Apartment";
        String upper = raw.trim().toUpperCase(Locale.US);
        switch (upper) {
            case "HOUSE":
                return "House";
            case "VILLA":
                return "Villa";
            case "PENTHOUSE":
                return "Penthouse";
            case "STUDIO":
                return "Studio";
            case "APARTMENT":
                return "Apartment";
            default:
                String lower = upper.toLowerCase(Locale.US);
                return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            bindHeader();
            binding.mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.mapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        cancelPendingSearch();
        super.onDestroyView();
        if (binding != null) {
            binding.mapView.onDetach();
            binding = null;
        }
    }
}
