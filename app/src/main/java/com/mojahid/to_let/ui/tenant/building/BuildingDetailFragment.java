package com.mojahid.to_let.ui.tenant.building;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager2.widget.ViewPager2;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.FragmentBuildingDetailBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.FullBleedStatusBar;
import com.mojahid.to_let.ui.common.PhotoSlideAdapter;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class BuildingDetailFragment extends Fragment implements FullBleedStatusBar {

    private static final String ARG_PROPERTY_ID = "arg_property_id";

    private FragmentBuildingDetailBinding binding;
    private BuildingDetailViewModel viewModel;
    private AppNavigator navigator;
    private PhotoSlideAdapter photoAdapter;
    private BuildingFlatAdapter flatAdapter;
    private List<FlatDto> allFlats = Collections.emptyList();
    private boolean availableOnly;
    private String propertyId;

    public static BuildingDetailFragment newInstance(@NonNull String propertyId) {
        BuildingDetailFragment fragment = new BuildingDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PROPERTY_ID, propertyId);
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

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            propertyId = getArguments().getString(ARG_PROPERTY_ID, "");
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentBuildingDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BuildingDetailViewModel.class);

        final int baseTopPadding = binding.heroTopBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(binding.heroTopBar, (v, insets) -> {
            Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(
                    v.getPaddingLeft(),
                    baseTopPadding + statusBars.top,
                    v.getPaddingRight(),
                    v.getPaddingBottom()
            );
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.heroTopBar);

        photoAdapter = new PhotoSlideAdapter();
        binding.pagerPhotos.setAdapter(photoAdapter);

        flatAdapter = new BuildingFlatAdapter(flat -> {
            PropertyDto prop = viewModel.getProperty().getValue();
            if (navigator != null && prop != null) {
                navigator.openFlatDetail(prop, flat);
            }
        });
        binding.rvFlats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFlats.setAdapter(flatAdapter);
        binding.btnFilterAll.setOnClickListener(v -> selectFlatFilter(false));
        binding.btnFilterAvailable.setOnClickListener(v -> selectFlatFilter(true));

        setupDetailMap();

        binding.btnBack.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });

        binding.btnBookmark.setOnClickListener(v -> {
            if (propertyId != null && !propertyId.isEmpty()) {
                boolean saved = viewModel.toggleSaved(propertyId);
                applyBookmarkVisual(saved);
            }
        });

        binding.btnShare.setOnClickListener(v -> shareBuilding());

        binding.btnMessageLandlord.setOnClickListener(v -> {
            PropertyDto prop = viewModel.getProperty().getValue();
            if (navigator != null && prop != null && prop.getId() != null) {
                navigator.openChatForProperty(prop.getId(), prop.getTitle());
            }
        });

        binding.btnBookVisit.setOnClickListener(v -> onPrimaryCtaClicked());

        binding.pagerPhotos.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updatePhotoCounter(position);
            }
        });

        observeViewModel();
        if (propertyId != null && !propertyId.isEmpty()) {
            updateBookmarkIcon();
            viewModel.loadBuilding(propertyId);
        }
    }

    private void setupDetailMap() {
        binding.cardDetailMap.setClipToOutline(true);
        binding.detailMapView.setTileSource(TileSourceFactory.MAPNIK);
        binding.detailMapView.setMultiTouchControls(false);
        binding.detailMapView.getController().setZoom(15.0);
    }

    private void updateBookmarkIcon() {
        boolean saved = propertyId != null && viewModel.isSaved(propertyId);
        applyBookmarkVisual(saved);
    }

    private void applyBookmarkVisual(boolean saved) {
        binding.btnBookmark.setImageResource(
                saved ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline
        );
        int tintColor = ContextCompat.getColor(
                requireContext(),
                saved ? R.color.home_heart_saved : R.color.text_primary
        );
        ImageViewCompat.setImageTintList(
                binding.btnBookmark,
                android.content.res.ColorStateList.valueOf(tintColor)
        );
    }

    private void shareBuilding() {
        PropertyDto prop = viewModel.getProperty().getValue();
        if (prop == null) return;
        StringBuilder text = new StringBuilder();
        if (prop.getTitle() != null) {
            text.append(prop.getTitle());
        }
        String addr = prop.getAddress() != null ? prop.getAddress() : "";
        String city = prop.getCity() != null ? prop.getCity() : "";
        String fullAddress = city.isEmpty() ? addr : (addr.isEmpty() ? city : addr + ", " + city);
        if (!fullAddress.isEmpty()) {
            text.append("\n").append(fullAddress);
        }
        CharSequence price = binding.tvStartingPrice.getText();
        if (price != null && price.length() > 0 && binding.layoutStartingPrice.getVisibility() == View.VISIBLE) {
            text.append("\n").append(getString(R.string.detail_starting_from))
                    .append(" ").append(price).append(getString(R.string.home_per_month));
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, prop.getTitle());
        intent.putExtra(Intent.EXTRA_TEXT, text.toString());
        startActivity(Intent.createChooser(intent, getString(R.string.detail_share_chooser)));
    }

    private void updatePhotoCounter(int position) {
        PropertyDto prop = viewModel.getProperty().getValue();
        int count = prop != null ? prop.getImages().size() : 0;
        if (count > 1) {
            binding.tvPhotoCounter.setVisibility(View.VISIBLE);
            binding.tvPhotoCounter.setText(getString(R.string.detail_photo_counter_of, position + 1, count));
        } else {
            binding.tvPhotoCounter.setVisibility(View.GONE);
        }
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.progressLoading.setVisibility(
                    loading && viewModel.getProperty().getValue() == null ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getProperty().observe(getViewLifecycleOwner(), this::bindProperty);
        viewModel.getSortedFlats().observe(getViewLifecycleOwner(), this::bindFlats);
        viewModel.getActiveTour().observe(getViewLifecycleOwner(), tour -> refreshPrimaryCta());
    }

    private void bindProperty(@Nullable PropertyDto prop) {
        if (prop == null) return;

        photoAdapter.setImageKeys(prop.getImages());
        updatePhotoCounter(binding.pagerPhotos.getCurrentItem());

        binding.tvBuildingTitle.setText(prop.getTitle());
        String addr = prop.getAddress() != null ? prop.getAddress() : "";
        String city = prop.getCity() != null ? prop.getCity() : "";
        String fullAddress = city.isEmpty() ? addr : (addr.isEmpty() ? city : addr + ", " + city);
        binding.tvBuildingAddress.setText(fullAddress);

        String landlordName = prop.getLandlord() != null && !prop.getLandlord().getFullName().isEmpty()
                ? prop.getLandlord().getFullName()
                : "Verified host";
        binding.tvLandlordPill.setText(landlordName);
        binding.tvFloorsPill.setText(String.format(Locale.getDefault(), "%d Floors", prop.getTotalFloors()));
        binding.tvTypePill.setText("HOUSE".equalsIgnoreCase(prop.getPropertyType()) ? "House" : "Apartment");

        if (prop.getDescription() != null && !prop.getDescription().trim().isEmpty()) {
            binding.tvDetailsHeading.setVisibility(View.VISIBLE);
            binding.tvDescription.setVisibility(View.VISIBLE);
            binding.tvDescription.setText(prop.getDescription().trim());
        } else {
            binding.tvDetailsHeading.setVisibility(View.GONE);
            binding.tvDescription.setVisibility(View.GONE);
        }

        if (prop.hasCoordinates()) {
            binding.layoutLocationSection.setVisibility(View.VISIBLE);
            GeoPoint point = new GeoPoint(prop.getLatitude(), prop.getLongitude());
            binding.detailMapView.getOverlays().clear();
            Marker marker = new Marker(binding.detailMapView);
            marker.setPosition(point);
            marker.setTitle(prop.getTitle());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            binding.detailMapView.getOverlays().add(marker);
            binding.detailMapView.getController().setCenter(point);
            binding.detailMapView.invalidate();

            if (binding.tvMapPricePill.getText().length() == 0) {
                binding.tvMapPricePill.setText(fullAddress);
                binding.tvMapPriceSuffix.setVisibility(View.GONE);
            }
        } else {
            binding.layoutLocationSection.setVisibility(View.GONE);
        }

        boolean own = viewModel.isOwnBuilding(prop);
        binding.btnMessageLandlord.setVisibility(own ? View.GONE : View.VISIBLE);
        refreshPrimaryCta();
    }

    private void bindFlats(@NonNull List<FlatDto> flats) {
        allFlats = flats;
        renderFlats();
        FlatDto representative = null;
        double minRent = Double.MAX_VALUE;
        for (FlatDto f : flats) {
            if (f.isAvailable() && representative == null) representative = f;
            if (f.getRentAmount() > 0 && f.getRentAmount() < minRent) {
                minRent = f.getRentAmount();
            }
        }
        if (representative == null && !flats.isEmpty()) {
            representative = flats.get(0);
        }

        if (minRent < Double.MAX_VALUE) {
            String formattedRent = DateTimeUtils.formatCurrencyBdt(minRent);
            binding.layoutStartingPrice.setVisibility(View.VISIBLE);
            binding.tvStartingPrice.setText(formattedRent);
            binding.tvMapPricePill.setText(formattedRent);
            binding.tvMapPriceSuffix.setVisibility(View.VISIBLE);
        } else {
            binding.layoutStartingPrice.setVisibility(View.GONE);
        }

        if (representative != null) {
            binding.pillBeds.setVisibility(View.VISIBLE);
            int beds = representative.getBedrooms();
            binding.tvBedsPill.setText(beds == 0
                    ? "Studio"
                    : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds"));

            binding.pillBaths.setVisibility(View.VISIBLE);
            int baths = representative.getBathrooms();
            binding.tvBathsPill.setText(String.format(Locale.getDefault(), "%d %s", baths, baths == 1 ? "Bath" : "Baths"));

            if (representative.getSizeSqFt() != null && representative.getSizeSqFt() > 0) {
                binding.pillSize.setVisibility(View.VISIBLE);
                binding.tvSizePill.setText(String.format(Locale.US, "%,d Sqft", representative.getSizeSqFt()));
            } else {
                binding.pillSize.setVisibility(View.GONE);
            }
        } else {
            binding.pillBeds.setVisibility(View.GONE);
            binding.pillBaths.setVisibility(View.GONE);
            binding.pillSize.setVisibility(View.GONE);
        }
    }

    /** Website "Flats in this building": counts, the All / Available filter, and the apply action. */
    private void renderFlats() {
        if (binding == null) return;
        int total = allFlats.size();
        int available = 0;
        for (FlatDto f : allFlats) {
            if (f.isAvailable()) available++;
        }
        boolean showFilter = available > 0 && available < total;
        if (!showFilter) availableOnly = false;

        binding.tvFlatsHeading.setText(getString(R.string.building_flats_heading, total));
        String availLabel = available > 0
                ? getString(R.string.building_available_count, available)
                : getString(R.string.building_fully_rented);
        binding.tvAvailableCount.setText(availLabel);
        if (total > 0) {
            binding.tvHeaderAvailPill.setVisibility(View.VISIBLE);
            binding.tvHeaderAvailPill.setText(availLabel);
            binding.tvHeaderAvailPill.setBackgroundResource(
                    available > 0 ? R.drawable.bg_pill_mint : R.drawable.bg_pill_grey
            );
            binding.tvHeaderAvailPill.setTextColor(ContextCompat.getColor(
                    requireContext(),
                    available > 0 ? R.color.status_success_dark : R.color.text_secondary
            ));
        } else {
            binding.tvHeaderAvailPill.setVisibility(View.GONE);
        }

        binding.toggleFlatFilter.setVisibility(showFilter ? View.VISIBLE : View.GONE);
        binding.btnFilterAll.setText(getString(R.string.building_filter_all, total));
        binding.btnFilterAvailable.setText(getString(R.string.building_filter_available, available));
        UiKit.markSelected(availableOnly ? binding.btnFilterAvailable : binding.btnFilterAll,
                binding.btnFilterAll, binding.btnFilterAvailable);

        List<FlatDto> visible = new ArrayList<>();
        for (FlatDto f : allFlats) {
            if (!availableOnly || f.isAvailable()) visible.add(f);
        }
        flatAdapter.submitList(visible);
        binding.tvFlatsFilterEmpty.setVisibility(visible.isEmpty() && total > 0 ? View.VISIBLE : View.GONE);
        renderApplyFlats(available);
    }

    /** Apply action pre-selects the first available flat; the apply screen allows 1 to 10 flats. */
    private void renderApplyFlats(int available) {
        PropertyDto prop = viewModel.getProperty().getValue();
        binding.slotApplyFlats.removeAllViews();
        if (prop == null || available == 0 || viewModel.isOwnBuilding(prop) || !viewModel.canApplyForFlats()) {
            return;
        }
        FlatDto firstAvailable = null;
        for (FlatDto f : allFlats) {
            if (f.isAvailable()) {
                firstAvailable = f;
                break;
            }
        }
        final FlatDto initial = firstAvailable;
        binding.slotApplyFlats.addView(UiKit.createButton(requireContext(),
                getString(R.string.building_apply_flats), UiKit.ButtonStyle.PRIMARY,
                v -> navigator.openApplyFlat(prop, initial)));
    }

    private void refreshPrimaryCta() {
        PropertyDto prop = viewModel.getProperty().getValue();
        if (prop == null) return;

        if (viewModel.isOwnBuilding(prop)) {
            binding.btnBookVisit.setVisibility(View.GONE);
            return;
        }
        binding.btnBookVisit.setVisibility(View.VISIBLE);
        TourDto activeTour = viewModel.getActiveTour().getValue();
        if (activeTour != null) {
            binding.btnBookVisit.setText("View scheduled visit");
        } else {
            binding.btnBookVisit.setText(getString(R.string.book_visit_cta));
        }
    }

    private void onPrimaryCtaClicked() {
        if (navigator == null) return;
        TourDto activeTour = viewModel.getActiveTour().getValue();
        if (activeTour != null) {
            navigator.openTourRequests();
            return;
        }
        PropertyDto prop = viewModel.getProperty().getValue();
        if (prop != null) {
            navigator.openBookVisit(prop);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.detailMapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.detailMapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.detailMapView.onDetach();
        }
        super.onDestroyView();
        binding = null;
    }

    private void selectFlatFilter(boolean available) {
        if (available == availableOnly) return;
        availableOnly = available;
        renderFlats();
    }
}
