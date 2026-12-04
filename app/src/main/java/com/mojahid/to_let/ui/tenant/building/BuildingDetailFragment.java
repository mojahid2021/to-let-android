package com.mojahid.to_let.ui.tenant.building;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager2.widget.ViewPager2;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.FragmentBuildingDetailBinding;
import com.mojahid.to_let.ui.engagement.PropertyReviewsSection;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.FullBleedStatusBar;
import com.mojahid.to_let.ui.common.PhotoSlideAdapter;
import com.mojahid.to_let.util.DateTimeUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;

public class BuildingDetailFragment extends Fragment implements FullBleedStatusBar {

    private static final String ARG_PROPERTY_ID = "arg_property_id";

    private FragmentBuildingDetailBinding binding;
    private BuildingDetailViewModel viewModel;
    private AppNavigator navigator;
    private PhotoSlideAdapter photoAdapter;
    private BuildingFlatAdapter flatAdapter;
    private List<FlatDto> allFlats = Collections.emptyList();
    private boolean availableOnly;
    @Nullable
    private Integer selectedFloor;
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
        ((ToLetApplication) requireActivity().getApplication()).getSessionEventBus()
                .getSessionVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (binding != null && version != null && version > 0) {
                        renderFlats();
                    }
                });
        if (propertyId != null && !propertyId.isEmpty()) {
            updateBookmarkIcon();
            viewModel.loadBuilding(propertyId);
            PropertyReviewsSection.attach(this, binding.slotReviews, propertyId);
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
        flatAdapter.setFallbackImages(prop.getImages());
        updatePhotoCounter(binding.pagerPhotos.getCurrentItem());

        binding.tvBuildingTitle.setText(prop.getTitle());
        String addr = prop.getAddress() != null ? prop.getAddress().trim() : "";
        String area = prop.getArea() != null ? prop.getArea().trim() : "";
        String city = prop.getCity() != null ? prop.getCity().trim() : "";
        String district = prop.getDistrict() != null ? prop.getDistrict().trim() : "";
        String division = prop.getDivision() != null ? prop.getDivision().trim() : "";
        String postal = prop.getPostalCode() != null ? prop.getPostalCode().trim() : "";
        String fullAddress = joinNonEmpty(", ", addr, area, city);
        binding.tvBuildingAddress.setText(fullAddress);

        if (prop.getMinRent() != null && prop.getMinRent() > 0 && binding.layoutStartingPrice.getVisibility() != View.VISIBLE) {
            String formattedRent = DateTimeUtils.formatCurrencyBdt(prop.getMinRent());
            binding.layoutStartingPrice.setVisibility(View.VISIBLE);
            binding.tvStartingPrice.setText(formattedRent);
        }

        // Specs chips
        binding.tvTypePill.setText(formatPropertyType(prop.getPropertyType()));
        binding.tvFloorsPill.setText(String.format(
                Locale.getDefault(),
                "%d %s",
                prop.getTotalFloors(),
                prop.getTotalFloors() == 1 ? "Floor" : "Floors"
        ));

        String furnishingLabel = formatEnumLabel(prop.getFurnishing());
        if (!furnishingLabel.isEmpty()) {
            binding.tvFurnishingPill.setVisibility(View.VISIBLE);
            binding.tvFurnishingPill.setText(furnishingLabel);
        } else {
            binding.tvFurnishingPill.setVisibility(View.GONE);
        }

        String occupancyLabel = formatEnumLabel(prop.getOccupancyPreference());
        if (!occupancyLabel.isEmpty()) {
            binding.tvOccupancyPill.setVisibility(View.VISIBLE);
            binding.tvOccupancyPill.setText(occupancyLabel);
        } else {
            binding.tvOccupancyPill.setVisibility(View.GONE);
        }

        // Landlord / Host Card
        String landlordName = prop.getLandlord() != null && !prop.getLandlord().getFullName().isEmpty()
                ? prop.getLandlord().getFullName()
                : "Verified host";
        String initials = prop.getLandlord() != null
                ? prop.getLandlord().getInitials()
                : "V";
        binding.tvLandlordInitials.setText(initials);
        binding.tvLandlordName.setText(getString(R.string.detail_hosted_by, landlordName));
        if (prop.isRequireVerifiedTenant()) {
            binding.tvLandlordSubtitle.setText(String.format(
                    Locale.getDefault(),
                    "%s · %s",
                    getString(R.string.detail_host_role),
                    getString(R.string.detail_verified_tenant_note)
            ));
        } else {
            binding.tvLandlordSubtitle.setText(R.string.detail_host_role);
        }

        boolean own = viewModel.isOwnBuilding(prop);
        binding.btnMessageLandlord.setVisibility(own ? View.GONE : View.VISIBLE);

        // About / Description + optional media links
        if (prop.getDescription() != null && !prop.getDescription().trim().isEmpty()) {
            binding.tvDetailsHeading.setVisibility(View.VISIBLE);
            binding.tvDescription.setVisibility(View.VISIBLE);
            binding.tvDescription.setText(prop.getDescription().trim());
        } else {
            binding.tvDetailsHeading.setVisibility(View.GONE);
            binding.tvDescription.setVisibility(View.GONE);
        }

        boolean hasVideo = prop.getVideoUrl() != null && !prop.getVideoUrl().trim().isEmpty();
        boolean hasTour = prop.getVirtualTourUrl() != null && !prop.getVirtualTourUrl().trim().isEmpty();
        binding.layoutMediaLinks.setVisibility(hasVideo || hasTour ? View.VISIBLE : View.GONE);
        binding.btnWatchVideo.setVisibility(hasVideo ? View.VISIBLE : View.GONE);
        binding.btnVirtualTour.setVisibility(hasTour ? View.VISIBLE : View.GONE);
        if (hasVideo) {
            binding.btnWatchVideo.setOnClickListener(v -> openExternalUrl(prop.getVideoUrl()));
        }
        if (hasTour) {
            binding.btnVirtualTour.setOnClickListener(v -> openExternalUrl(prop.getVirtualTourUrl()));
        }

        // Amenities
        List<String> amenities = prop.getAmenities();
        if (!amenities.isEmpty()) {
            binding.layoutAmenitiesSection.setVisibility(View.VISIBLE);
            populateWrappedChips(binding.slotAmenities, amenities, R.drawable.bg_detail_spec_chip, R.color.text_primary);
        } else {
            binding.layoutAmenitiesSection.setVisibility(View.GONE);
        }

        // Utilities included
        List<String> utilities = prop.getUtilitiesIncluded();
        if (!utilities.isEmpty()) {
            binding.layoutUtilitiesSection.setVisibility(View.VISIBLE);
            populateWrappedChips(binding.slotUtilities, utilities, R.drawable.bg_pill_mint, R.color.status_success_dark);
        } else {
            binding.layoutUtilitiesSection.setVisibility(View.GONE);
        }

        // Policies & rental terms
        bindPoliciesSection(prop, furnishingLabel, occupancyLabel);

        // Location section (address card + optional map)
        String regionLine = joinNonEmpty(" · ", area, city, district, division, postal);
        boolean hasAddress = !addr.isEmpty() || !regionLine.isEmpty();
        if (hasAddress || prop.hasCoordinates()) {
            binding.layoutLocationSection.setVisibility(View.VISIBLE);
            if (hasAddress) {
                binding.cardAddressSummary.setVisibility(View.VISIBLE);
                binding.tvLocationStreet.setText(!addr.isEmpty() ? addr : regionLine);
                if (!addr.isEmpty() && !regionLine.isEmpty()) {
                    binding.tvLocationRegion.setVisibility(View.VISIBLE);
                    binding.tvLocationRegion.setText(regionLine);
                } else {
                    binding.tvLocationRegion.setVisibility(View.GONE);
                }
            } else {
                binding.cardAddressSummary.setVisibility(View.GONE);
            }

            if (prop.hasCoordinates()) {
                binding.cardDetailMap.setVisibility(View.VISIBLE);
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
                binding.cardDetailMap.setVisibility(View.GONE);
            }
        } else {
            binding.layoutLocationSection.setVisibility(View.GONE);
        }

        refreshPrimaryCta();
    }

    private void bindPoliciesSection(
            @NonNull PropertyDto prop,
            @NonNull String furnishingLabel,
            @NonNull String occupancyLabel
    ) {
        binding.slotPolicies.removeAllViews();
        List<String[]> rows = new ArrayList<>();
        if (!furnishingLabel.isEmpty()) {
            rows.add(new String[]{"Furnishing", furnishingLabel});
        }
        if (prop.getPetsAllowed() != null) {
            rows.add(new String[]{"Pets", Boolean.TRUE.equals(prop.getPetsAllowed()) ? "Allowed" : "Not allowed"});
        }
        if (!occupancyLabel.isEmpty()) {
            rows.add(new String[]{"Occupancy preference", occupancyLabel});
        }
        if (prop.getRentDueDay() != null && prop.getRentDueDay() > 0) {
            rows.add(new String[]{"Rent due day", String.format(Locale.getDefault(), "Day %d of month", prop.getRentDueDay())});
        }
        if (prop.getGraceDays() != null && prop.getGraceDays() > 0) {
            rows.add(new String[]{"Grace period", String.format(Locale.getDefault(), "%d days", prop.getGraceDays())});
        }
        if (prop.getLateFeeAmount() != null && prop.getLateFeeAmount() > 0) {
            rows.add(new String[]{"Late fee", DateTimeUtils.formatCurrencyBdt(prop.getLateFeeAmount())});
        }
        if (prop.isRequireVerifiedTenant()) {
            rows.add(new String[]{"Verification", "Verified tenant ID required"});
        }

        if (rows.isEmpty()) {
            binding.layoutPoliciesSection.setVisibility(View.GONE);
            return;
        }
        binding.layoutPoliciesSection.setVisibility(View.VISIBLE);
        Context ctx = requireContext();
        for (int i = 0; i < rows.size(); i++) {
            String[] pair = rows.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int padV = dp(11);
            row.setPadding(0, padV, 0, padV);

            TextView tvKey = new TextView(ctx);
            LinearLayout.LayoutParams keyLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvKey.setLayoutParams(keyLp);
            tvKey.setText(pair[0]);
            tvKey.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tvKey.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            tvKey.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo));

            TextView tvVal = new TextView(ctx);
            tvVal.setText(pair[1]);
            tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tvVal.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            tvVal.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));

            row.addView(tvKey);
            row.addView(tvVal);
            binding.slotPolicies.addView(row);

            if (i < rows.size() - 1) {
                View divider = new View(ctx);
                divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
                divider.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle));
                binding.slotPolicies.addView(divider);
            }
        }
    }

    private void populateWrappedChips(
            @NonNull LinearLayout container,
            @NonNull List<String> rawItems,
            int bgRes,
            int textColorRes
    ) {
        container.removeAllViews();
        Context ctx = requireContext();
        int maxWidth = Math.max(dp(240), getResources().getDisplayMetrics().widthPixels - dp(40));
        int gap = dp(8);
        LinearLayout currentRow = new LinearLayout(ctx);
        currentRow.setOrientation(LinearLayout.HORIZONTAL);
        container.addView(currentRow);
        int currentWidth = 0;

        for (String raw : rawItems) {
            String label = formatEnumLabel(raw);
            if (label.isEmpty()) continue;

            TextView chip = new TextView(ctx);
            chip.setText(label);
            chip.setBackgroundResource(bgRes);
            chip.setTextColor(ContextCompat.getColor(ctx, textColorRes));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chip.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            chip.setPadding(dp(12), dp(7), dp(12), dp(7));
            chip.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            int chipWidth = chip.getMeasuredWidth();

            if (currentWidth > 0 && currentWidth + gap + chipWidth > maxWidth) {
                currentRow = new LinearLayout(ctx);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                rowLp.topMargin = gap;
                currentRow.setLayoutParams(rowLp);
                container.addView(currentRow);
                currentWidth = 0;
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (currentWidth > 0) {
                lp.leftMargin = gap;
                currentWidth += gap;
            }
            chip.setLayoutParams(lp);
            currentRow.addView(chip);
            currentWidth += chipWidth;
        }
    }

    private void openExternalUrl(@Nullable String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    @NonNull
    private static String formatPropertyType(@Nullable String type) {
        if (type == null || type.trim().isEmpty()) return "Apartment";
        if ("HOUSE".equalsIgnoreCase(type)) return "House";
        if ("APARTMENT".equalsIgnoreCase(type)) return "Apartment";
        if ("PENTHOUSE".equalsIgnoreCase(type)) return "Penthouse";
        if ("STUDIO".equalsIgnoreCase(type)) return "Studio";
        return formatEnumLabel(type);
    }

    @NonNull
    private static String formatEnumLabel(@Nullable String value) {
        if (value == null || value.trim().isEmpty()) return "";
        String[] parts = value.trim().replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.getDefault()));
            }
        }
        return sb.toString();
    }

    @NonNull
    private static String joinNonEmpty(@NonNull String separator, @NonNull String... values) {
        List<String> nonEmpty = new ArrayList<>();
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                nonEmpty.add(v.trim());
            }
        }
        return TextUtils.join(separator, nonEmpty);
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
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
        PropertyDto prop = viewModel.getProperty().getValue();
        if (minRent == Double.MAX_VALUE && prop != null && prop.getMinRent() != null && prop.getMinRent() > 0) {
            minRent = prop.getMinRent();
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

    /** Website "Flats in this building": counts, status/floor filters, flat cards, and apply card. */
    private void renderFlats() {
        if (binding == null) return;
        int total = allFlats.size();
        int available = 0;
        TreeSet<Integer> floors = new TreeSet<>();
        for (FlatDto f : allFlats) {
            if (f.isAvailable()) available++;
            floors.add(f.getFloorNumber());
        }

        if (selectedFloor != null && !floors.contains(selectedFloor)) {
            selectedFloor = null;
        }

        boolean showStatusFilter = available > 0 && available < total;
        if (!showStatusFilter) availableOnly = false;

        boolean showFloorFilter = floors.size() >= 2 && total >= 3;
        if (!showFloorFilter) selectedFloor = null;

        binding.tvFlatsHeading.setText(getString(R.string.building_flats_heading, total));
        binding.tvFlatsHint.setVisibility(total > 0 ? View.VISIBLE : View.GONE);

        String availLabel = available > 0
                ? getString(R.string.building_available_count, available)
                : getString(R.string.building_fully_rented);
        binding.tvAvailableCount.setText(availLabel);
        binding.tvAvailableCount.setBackgroundResource(
                available > 0 ? R.drawable.bg_pill_mint : R.drawable.bg_pill_grey
        );
        binding.tvAvailableCount.setTextColor(ContextCompat.getColor(
                requireContext(),
                available > 0 ? R.color.status_success_dark : R.color.text_secondary
        ));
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

        binding.toggleFlatFilter.setVisibility(showStatusFilter ? View.VISIBLE : View.GONE);
        binding.btnFilterAll.setText(getString(R.string.building_filter_all, total));
        binding.btnFilterAvailable.setText(getString(R.string.building_filter_available, available));
        styleFlatFilterSegment(binding.btnFilterAll, !availableOnly);
        styleFlatFilterSegment(binding.btnFilterAvailable, availableOnly);

        if (showFloorFilter) {
            binding.hsFloorFilters.setVisibility(View.VISIBLE);
            populateFloorChips(floors);
        } else {
            binding.hsFloorFilters.setVisibility(View.GONE);
            binding.chipFloorContainer.removeAllViews();
        }

        List<FlatDto> visible = new ArrayList<>();
        for (FlatDto f : allFlats) {
            if (availableOnly && !f.isAvailable()) continue;
            if (selectedFloor != null && f.getFloorNumber() != selectedFloor) continue;
            visible.add(f);
        }
        flatAdapter.submitList(visible);
        binding.rvFlats.setVisibility(visible.isEmpty() ? View.GONE : View.VISIBLE);

        boolean hasLoadedProperty = viewModel.getProperty().getValue() != null;
        if (total == 0 && hasLoadedProperty) {
            binding.layoutFlatsFilterEmpty.setVisibility(View.VISIBLE);
            binding.tvFlatsFilterEmpty.setText(R.string.building_flats_empty);
        } else if (visible.isEmpty() && total > 0) {
            binding.layoutFlatsFilterEmpty.setVisibility(View.VISIBLE);
            binding.tvFlatsFilterEmpty.setText(R.string.building_flats_filter_empty);
        } else {
            binding.layoutFlatsFilterEmpty.setVisibility(View.GONE);
        }

        renderApplyFlats(available);
    }

    private void styleFlatFilterSegment(@NonNull TextView tab, boolean selected) {
        Context ctx = requireContext();
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_seg_selected);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        } else {
            tab.setBackgroundResource(0);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        }
    }

    private void populateFloorChips(@NonNull TreeSet<Integer> floors) {
        binding.chipFloorContainer.removeAllViews();
        addFloorChip(null, getString(R.string.building_floor_all), true);
        for (Integer floor : floors) {
            addFloorChip(floor, getString(R.string.building_floor_chip, floor), false);
        }
    }

    private void addFloorChip(@Nullable Integer floorValue, @NonNull String label, boolean isFirst) {
        Context ctx = requireContext();
        boolean selected = Objects.equals(floorValue, selectedFloor);
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_bill_chip_outlined);
        chip.setTextColor(ContextCompat.getColor(
                ctx,
                selected ? R.color.brand_on_primary : R.color.text_primary
        ));
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        chip.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        chip.setPadding(dp(14), dp(7), dp(14), dp(7));
        chip.setClickable(true);
        chip.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        if (!isFirst) {
            lp.setMarginStart(dp(8));
        }
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> selectFloorFilter(floorValue));
        binding.chipFloorContainer.addView(chip);
    }

    /** Apply action pre-selects the first available flat; the apply screen allows 1 to 10 flats. */
    private void renderApplyFlats(int available) {
        PropertyDto prop = viewModel.getProperty().getValue();
        if (prop == null || available == 0 || viewModel.isOwnBuilding(prop) || !viewModel.canApplyForFlats()) {
            binding.layoutApplyFlatsSection.setVisibility(View.GONE);
            binding.btnApplyFlats.setOnClickListener(null);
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
        binding.layoutApplyFlatsSection.setVisibility(View.VISIBLE);
        binding.btnApplyFlats.setText(getString(R.string.building_apply_flats));
        binding.btnApplyFlats.setOnClickListener(v -> {
            if (navigator != null) {
                navigator.openApplyFlat(prop, initial);
            }
        });
    }

    private void refreshPrimaryCta() {
        PropertyDto prop = viewModel.getProperty().getValue();
        if (prop == null) return;

        if (viewModel.isOwnBuilding(prop)) {
            binding.layoutBottomBar.setVisibility(View.GONE);
            return;
        }
        binding.layoutBottomBar.setVisibility(View.VISIBLE);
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
        if (prop == null) return;
        for (FlatDto f : prop.getFlats()) {
            if (f.isAvailable()) {
                navigator.openBookVisit(prop, f);
                return;
            }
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

    private void selectFloorFilter(@Nullable Integer floor) {
        if (Objects.equals(floor, selectedFloor)) return;
        selectedFloor = floor;
        renderFlats();
    }
}
