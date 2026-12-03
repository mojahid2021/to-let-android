package com.mojahid.to_let.ui.tenant.search;

import com.mojahid.to_let.ui.common.UiKit;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentSearchResultsBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class SearchResultsFragment extends Fragment {

    private static final String ARG_CITY = "arg_city";
    private static final String ARG_TYPE = "arg_type";
    private static final String ARG_MIN_RENT = "arg_min_rent";
    private static final String ARG_MAX_RENT = "arg_max_rent";
    private static final String ARG_BEDROOMS = "arg_bedrooms";

    private FragmentSearchResultsBinding binding;
    private SearchResultsViewModel viewModel;
    private SessionManager sessionManager;
    private AppNavigator navigator;
    private SearchPropertyAdapter adapter;
    private boolean isMapMode = false;
    private boolean suppressCityWatcher = false;
    @Nullable
    private PropertyDto selectedMapProperty;

    public static SearchResultsFragment newInstance(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        SearchResultsFragment fragment = new SearchResultsFragment();
        Bundle args = new Bundle();
        if (city != null) args.putString(ARG_CITY, city);
        if (propertyType != null) args.putString(ARG_TYPE, propertyType);
        if (minRent != null) args.putDouble(ARG_MIN_RENT, minRent);
        if (maxRent != null) args.putDouble(ARG_MAX_RENT, maxRent);
        if (bedrooms != null) args.putInt(ARG_BEDROOMS, bedrooms);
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
        }

        setupMap();
        setupRecycler();
        setupListeners();
        observeViewModel();

        suppressCityWatcher = true;
        binding.etCityQuery.setText(viewModel.getCity() != null ? viewModel.getCity() : "");
        suppressCityWatcher = false;
        binding.btnClearCity.setVisibility(
                binding.etCityQuery.getText().length() > 0 ? View.VISIBLE : View.GONE
        );

        renderActiveFilterChips();
        viewModel.searchFirstPage();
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
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        binding.rvSearchResults.setLayoutManager(lm);
        binding.rvSearchResults.setAdapter(adapter);
        binding.rvSearchResults.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    viewModel.loadNextPageIfAvailable();
                }
            }
        });
    }

    private void setupListeners() {
        bindHeader();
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
        bindCategoryChips();

        binding.etCityQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressCityWatcher) return;
                binding.btnClearCity.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etCityQuery.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.setCity(binding.etCityQuery.getText().toString());
                viewModel.searchFirstPage();
                return true;
            }
            return false;
        });

        binding.btnClearCity.setOnClickListener(v -> {
            binding.etCityQuery.setText("");
            viewModel.setCity(null);
            viewModel.searchFirstPage();
        });

        binding.btnOpenFilters.setOnClickListener(v -> openFilterSheet());

        binding.btnModeList.setOnClickListener(v -> setMapMode(false));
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
                sessionManager.toggleSavedProperty(selectedMapProperty.getId());
                updateMapFavoriteIcon(selectedMapProperty.getId());
            }
        });

        binding.btnClearFilters.setOnClickListener(v -> {
            viewModel.clearAllFilters();
            suppressCityWatcher = true;
            binding.etCityQuery.setText("");
            suppressCityWatcher = false;
            binding.btnClearCity.setVisibility(View.GONE);
            renderActiveFilterChips();
            viewModel.searchFirstPage();
        });

        binding.btnTryDhaka.setOnClickListener(v -> retryWithCity("Dhaka"));
        binding.btnTryChattogram.setOnClickListener(v -> retryWithCity("Chattogram"));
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
        suppressCityWatcher = true;
        binding.etCityQuery.setText(city);
        suppressCityWatcher = false;
        binding.btnClearCity.setVisibility(View.VISIBLE);
        renderActiveFilterChips();
        viewModel.searchFirstPage();
    }

    private void openFilterSheet() {
        SearchFiltersBottomSheet sheet = SearchFiltersBottomSheet.newInstance(
                viewModel.getPropertyType(),
                viewModel.getMaxRent(),
                viewModel.getBedrooms()
        );
        sheet.setOnApplyListener((propertyType, maxRent, bedrooms) -> {
            viewModel.setCity(binding.etCityQuery.getText().toString());
            viewModel.setFilters(propertyType, maxRent, bedrooms);
            renderActiveFilterChips();
            viewModel.searchFirstPage();
        });
        sheet.show(getChildFragmentManager(), "search_filters");
    }

    private static final String[] CATEGORY_TYPES = {null, "APARTMENT", "HOUSE", "PENTHOUSE", "STUDIO"};
    private static final int[] CATEGORY_LABELS = {
            R.string.home_cat_all, R.string.home_cat_apartment, R.string.home_cat_house,
            R.string.home_cat_penthouse, R.string.home_cat_studio};
    private final List<TextView> categoryChips = new ArrayList<>();

    private void bindCategoryChips() {
        for (int i = 0; i < CATEGORY_TYPES.length; i++) {
            String type = CATEGORY_TYPES[i];
            TextView chip = UiKit.createChip(requireContext(), getString(CATEGORY_LABELS[i]),
                    v -> onCategoryPicked(type));
            binding.chipGroupCategories.addView(chip);
            categoryChips.add(chip);
        }
        syncCategoryChips();
    }

    private void onCategoryPicked(@Nullable String type) {
        if (Objects.equals(type, viewModel.getPropertyType())) return;
        viewModel.setFilters(type, viewModel.getMaxRent(), viewModel.getBedrooms());
        renderActiveFilterChips();
        viewModel.searchFirstPage();
    }

    /** Shows the category that matches the current type; the filter sheet and chips can change it too. */
    private void syncCategoryChips() {
        String current = viewModel.getPropertyType();
        for (int i = 0; i < categoryChips.size(); i++) {
            UiKit.setChipSelected(categoryChips.get(i), Objects.equals(CATEGORY_TYPES[i], current));
        }
    }

    private void setMapMode(boolean mapMode) {
        isMapMode = mapMode;
        binding.btnModeList.setBackgroundResource(mapMode ? 0 : R.drawable.bg_chip_selected);
        binding.btnModeList.setTextColor(ContextCompat.getColor(
                requireContext(),
                mapMode ? R.color.text_secondary : R.color.navy_primary
        ));
        binding.btnModeMap.setBackgroundResource(mapMode ? R.drawable.bg_chip_selected : 0);
        binding.btnModeMap.setTextColor(ContextCompat.getColor(
                requireContext(),
                mapMode ? R.color.navy_primary : R.color.text_secondary
        ));
        updateVisibilityForResults(viewModel.getResults().getValue());
    }

    private void renderActiveFilterChips() {
        syncCategoryChips();
        binding.layoutActiveChips.removeAllViews();
        boolean hasAny = false;

        if (viewModel.getMaxRent() != null) {
            hasAny = true;
            addRemovableChip(
                    String.format(Locale.US, "Up to ৳ %,d ×", Math.round(viewModel.getMaxRent())),
                    v -> {
                        viewModel.setFilters(viewModel.getPropertyType(), null, viewModel.getBedrooms());
                        renderActiveFilterChips();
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
                        viewModel.searchFirstPage();
                    }
            );
        }
        if (viewModel.getPropertyType() != null) {
            hasAny = true;
            addRemovableChip(
                    ("HOUSE".equalsIgnoreCase(viewModel.getPropertyType()) ? "House" : "Apartment") + " ×",
                    v -> {
                        viewModel.setFilters(null, viewModel.getMaxRent(), viewModel.getBedrooms());
                        renderActiveFilterChips();
                        viewModel.searchFirstPage();
                    }
            );
        }

        binding.scrollActiveFilters.setVisibility(hasAny ? View.VISIBLE : View.GONE);
    }

    private void addRemovableChip(@NonNull String label, @NonNull View.OnClickListener onClick) {
        TextView chip = new TextView(requireContext());
        chip.setText(label);
        chip.setTextSize(13f);
        chip.setTypeface(chip.getTypeface(), android.graphics.Typeface.BOLD);
        chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
        chip.setBackgroundResource(R.drawable.bg_chip_selected);
        int hPad = dp(14);
        int vPad = dp(8);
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

        viewModel.getTotalCount().observe(getViewLifecycleOwner(), total -> {
            int count = total != null ? total : 0;
            binding.tvResultCount.setText(String.format(
                    Locale.getDefault(),
                    "%d %s match your search",
                    count,
                    count == 1 ? "building" : "buildings"
            ));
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

        String addr = prop.getAddress() != null ? prop.getAddress().trim() : "";
        String city = prop.getCity() != null ? prop.getCity().trim() : "";
        binding.tvMapPreviewAddress.setText(city.isEmpty() ? addr : (addr.isEmpty() ? city : addr + ", " + city));

        String cover = prop.getImages().isEmpty() ? null : prop.getImages().get(0);
        ImageLoader.loadMediaKey(binding.ivMapPreview, cover);

        FlatDto flat = pickRepresentativeFlat(prop.getFlats());
        if (flat != null) {
            if (flat.getRentAmount() > 0) {
                binding.layoutMapPreviewPrice.setVisibility(View.VISIBLE);
                binding.tvMapPreviewPrice.setText(DateTimeUtils.formatCurrencyBdt(flat.getRentAmount()));
            } else {
                binding.layoutMapPreviewPrice.setVisibility(View.GONE);
            }
            binding.ivMapPreviewSpec.setImageResource(R.drawable.ic_bed);
            int beds = flat.getBedrooms();
            binding.tvMapPreviewSpec.setText(beds <= 0
                    ? "Studio"
                    : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds"));
        } else {
            binding.layoutMapPreviewPrice.setVisibility(View.GONE);
            binding.ivMapPreviewSpec.setImageResource(R.drawable.ic_cat_apartment);
            int floors = prop.getTotalFloors();
            binding.tvMapPreviewSpec.setText(String.format(
                    Locale.getDefault(),
                    "%d %s",
                    floors,
                    floors == 1 ? "Floor" : "Floors"
            ));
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

    @Nullable
    private static FlatDto pickRepresentativeFlat(@NonNull List<FlatDto> flats) {
        if (flats.isEmpty()) return null;
        FlatDto best = null;
        for (FlatDto flat : flats) {
            if (flat.isAvailable()) {
                if (best == null || (flat.getRentAmount() > 0 && flat.getRentAmount() < best.getRentAmount())) {
                    best = flat;
                }
            }
        }
        return best != null ? best : flats.get(0);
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
        super.onDestroyView();
        if (binding != null) {
            binding.mapView.onDetach();
            binding = null;
        }
    }
}
