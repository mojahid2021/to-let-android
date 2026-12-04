package com.mojahid.to_let.ui.map;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.EngagementRepository;
import com.mojahid.to_let.databinding.FragmentPropertyMapBinding;
import com.mojahid.to_let.databinding.ViewMapPinCalloutBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.DeviceLocationHelper;
import com.mojahid.to_let.util.OsrmRouteClient;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.infowindow.InfoWindow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import okhttp3.Call;

/**
 * Interactive property map showing all houses, apartments, penthouses, studios,
 * and other properties with their saved coordinates, in-map pointer popups, and route directions.
 */
public class PropertyMapFragment extends Fragment {

    private static final double DEFAULT_LAT = 23.8103;
    private static final double DEFAULT_LNG = 90.4125;

    private FragmentPropertyMapBinding binding;
    private PropertyMapViewModel viewModel;
    private SessionManager sessionManager;
    private EngagementRepository engagementRepository;

    private List<PropertyDto> currentPins = Collections.emptyList();
    private final List<Marker> propertyMarkers = new ArrayList<>();
    private int selectedIndex = -1;
    @Nullable
    private String selectedPropertyId;
    private boolean hasCenteredInitial = false;

    @Nullable
    private PropertyInfoWindow pinCalloutWindow;
    @Nullable
    private MapEventsOverlay mapEventsOverlay;

    @Nullable
    private GeoPoint myLocationPoint;
    @Nullable
    private Marker myLocationMarker;
    @Nullable
    private CancellationSignal locationCancellation;
    private boolean pendingRouteAfterLocation = false;
    private boolean pendingRouteAfterPermission = false;

    @Nullable
    private Call activeRouteCall;
    @Nullable
    private Polyline routeCasingLine;
    @Nullable
    private Polyline routeMainLine;
    @Nullable
    private String activeRoutePropertyId;
    private boolean routeBusy = false;
    @StringRes
    private int routeBusyLabelRes = R.string.map_route_btn;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (binding == null) return;
                boolean routePending = pendingRouteAfterPermission;
                pendingRouteAfterPermission = false;
                if (DeviceLocationHelper.hasLocationPermission(requireContext())) {
                    fetchCurrentLocation(routePending);
                } else {
                    setRouteButtonBusy(false, R.string.map_route_btn);
                    DeviceLocationHelper.showPermissionRequiredDialog(requireContext());
                }
            });

    public static PropertyMapFragment newInstance() {
        return new PropertyMapFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentPropertyMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ToLetApplication app = (ToLetApplication) requireActivity().getApplication();
        sessionManager = app.getSessionManager();
        engagementRepository = app.getEngagementRepository();
        viewModel = new ViewModelProvider(this).get(PropertyMapViewModel.class);

        binding.mapSheetContent.setClipToOutline(true);
        setupHeader();
        setupMap();
        setupListeners();
        observeViewModel();

        viewModel.loadIfNeeded();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.mapView.onResume();
            bindHeaderTitle(currentPins.size());
            if (pinCalloutWindow != null && pinCalloutWindow.isOpen()) {
                pinCalloutWindow.refreshFavoriteState();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.mapView.onPause();
        }
    }

    private void setupHeader() {
        bindHeaderTitle(-1);
        List<PageHeaderView.FilterChipItem> chips = Arrays.asList(
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_ALL,
                        R.string.home_cat_all,
                        R.drawable.ic_cat_all
                ),
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_APARTMENT,
                        R.string.home_cat_apartment,
                        R.drawable.ic_cat_apartment
                ),
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_HOUSE,
                        R.string.home_cat_house,
                        R.drawable.ic_cat_house
                ),
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_PENTHOUSE,
                        R.string.home_cat_penthouse,
                        R.drawable.ic_cat_villa
                ),
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_STUDIO,
                        R.string.home_cat_studio,
                        R.drawable.ic_home_key
                ),
                new PageHeaderView.FilterChipItem(
                        PropertyMapViewModel.CATEGORY_OTHER,
                        R.string.map_cat_others,
                        R.drawable.ic_buildings
                )
        );
        binding.pageHeader.setFilterChips(
                chips,
                viewModel.getSelectedCategory().getValue(),
                key -> viewModel.selectCategory(Objects.requireNonNullElse(key, PropertyMapViewModel.CATEGORY_ALL))
        );
    }

    private void bindHeaderTitle(int count) {
        if (binding == null) return;
        String subtitle = count >= 0
                ? getResources().getQuantityString(R.plurals.map_subtitle_count, count, count)
                : getString(R.string.map_subtitle_default);
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                getString(R.string.map_title),
                subtitle
        );
    }

    private void setupMap() {
        binding.mapView.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapView.setMultiTouchControls(true);
        binding.mapView.getController().setZoom(12.5);
        binding.mapView.getController().setCenter(new GeoPoint(DEFAULT_LAT, DEFAULT_LNG));

        pinCalloutWindow = new PropertyInfoWindow(binding.mapView);
        mapEventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (selectedIndex >= 0 || (pinCalloutWindow != null && pinCalloutWindow.isOpen())) {
                    closeActivePinCallout();
                    return true;
                }
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
    }

    private void setupListeners() {
        UiKit.attachPressScale(binding.chipAvailableOnly);
        UiKit.attachPressScale(binding.btnMapRefresh);
        UiKit.attachPressScale(binding.btnMapFitAll);
        UiKit.attachPressScale(binding.btnZoomIn);
        UiKit.attachPressScale(binding.btnZoomOut);
        UiKit.attachPressScale(binding.btnMapMyLocation);
        UiKit.attachPressScale(binding.btnRouteNavigate);

        binding.chipAvailableOnly.setOnClickListener(v -> {
            closeActivePinCallout();
            viewModel.toggleAvailableOnly();
        });
        binding.btnMapRefresh.setOnClickListener(v -> {
            closeActivePinCallout();
            clearRoute();
            hasCenteredInitial = false;
            viewModel.refresh();
        });
        binding.btnMapFitAll.setOnClickListener(v -> fitAllPins());
        binding.btnZoomIn.setOnClickListener(v -> binding.mapView.getController().zoomIn());
        binding.btnZoomOut.setOnClickListener(v -> binding.mapView.getController().zoomOut());
        binding.btnMapMyLocation.setOnClickListener(v -> requestCurrentLocation(false));

        binding.btnRouteClear.setOnClickListener(v -> clearRoute());
        binding.btnRouteNavigate.setOnClickListener(v -> openExternalNavigation());
    }

    private void observeViewModel() {
        viewModel.getSelectedCategory().observe(getViewLifecycleOwner(), category -> {
            if (binding != null) {
                binding.pageHeader.setSelectedFilterChip(category);
                closeActivePinCallout();
            }
        });

        viewModel.getAvailableOnly().observe(
                getViewLifecycleOwner(),
                avail -> syncAvailableChip(Boolean.TRUE.equals(avail))
        );

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (binding == null) return;
            boolean active = Boolean.TRUE.equals(isLoading);
            binding.progressLoading.setVisibility(active && currentPins.isEmpty() ? View.VISIBLE : View.GONE);
            binding.btnMapRefresh.setEnabled(!active);
            if (active && currentPins.isEmpty()) {
                binding.tvPinCount.setText(R.string.map_loading_pins);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), err -> {
            if (binding == null) return;
            if (err != null && !err.trim().isEmpty()) {
                binding.alertBanner.showError(err);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getPinnedProperties().observe(getViewLifecycleOwner(), list -> {
            currentPins = list != null ? list : Collections.emptyList();
            renderMarkers();
        });
    }

    private void syncAvailableChip(boolean active) {
        if (binding == null) return;
        Context ctx = requireContext();
        if (active) {
            binding.chipAvailableOnly.setBackgroundResource(R.drawable.bg_chip_selected);
            binding.chipAvailableOnly.setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary));
        } else {
            binding.chipAvailableOnly.setBackgroundResource(R.drawable.bg_bill_chip_outlined);
            binding.chipAvailableOnly.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        }
    }

    private void renderMarkers() {
        if (binding == null) return;
        if (pinCalloutWindow != null) {
            pinCalloutWindow.close();
        }
        for (Marker marker : propertyMarkers) {
            marker.setInfoWindow((InfoWindow) null);
        }
        binding.mapView.getOverlays().clear();
        propertyMarkers.clear();

        if (mapEventsOverlay != null) {
            binding.mapView.getOverlays().add(mapEventsOverlay);
        }

        int count = currentPins.size();
        bindHeaderTitle(count);
        binding.tvPinCount.setText(getResources().getQuantityString(R.plurals.map_pin_count, count, count));

        boolean loadingNow = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        binding.tvMapNoPins.setVisibility(count == 0 && !loadingNow ? View.VISIBLE : View.GONE);

        if (count == 0) {
            selectedIndex = -1;
            selectedPropertyId = null;
            clearRoute();
            if (myLocationPoint != null) {
                addMyLocationMarker(myLocationPoint);
            }
            binding.mapView.invalidate();
            return;
        }

        selectedIndex = findPropertyIndexById(selectedPropertyId);
        if (selectedIndex < 0) {
            selectedPropertyId = null;
        }

        if (activeRoutePropertyId != null && findPropertyIndexById(activeRoutePropertyId) < 0) {
            clearRouteOverlaysOnly();
            activeRoutePropertyId = null;
            binding.cardRouteInfo.setVisibility(View.GONE);
        } else if (routeCasingLine != null && routeMainLine != null) {
            binding.mapView.getOverlays().add(routeCasingLine);
            binding.mapView.getOverlays().add(routeMainLine);
        }

        for (int i = 0; i < count; i++) {
            final int index = i;
            PropertyDto prop = currentPins.get(i);
            GeoPoint point = new GeoPoint(prop.getLatitude(), prop.getLongitude());
            Marker marker = new Marker(binding.mapView);
            marker.setPosition(point);
            marker.setTitle(prop.getTitle());
            marker.setRelatedObject(prop);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setInfoWindowAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_TOP);
            boolean isSelected = (i == selectedIndex);
            marker.setIcon(createPinDrawable(requireContext(), prop.getPropertyType(), isSelected));
            marker.setOnMarkerClickListener((m, mapView) -> {
                selectPin(index);
                return true;
            });
            propertyMarkers.add(marker);
            binding.mapView.getOverlays().add(marker);

            if (isSelected && pinCalloutWindow != null) {
                marker.setInfoWindow(pinCalloutWindow);
                marker.showInfoWindow();
            }
        }

        if (myLocationPoint != null) {
            addMyLocationMarker(myLocationPoint);
        }

        if (!hasCenteredInitial) {
            hasCenteredInitial = true;
            fitAllPins();
        } else {
            binding.mapView.invalidate();
        }
    }

    private int findPropertyIndexById(@Nullable String propertyId) {
        if (propertyId == null) return -1;
        for (int i = 0; i < currentPins.size(); i++) {
            if (Objects.equals(propertyId, currentPins.get(i).getId())) {
                return i;
            }
        }
        return -1;
    }

    private void selectPin(int index) {
        if (index < 0 || index >= currentPins.size() || binding == null) return;
        int prev = selectedIndex;
        selectedIndex = index;

        PropertyDto selected = currentPins.get(index);
        selectedPropertyId = selected.getId();

        if (activeRoutePropertyId != null && !Objects.equals(activeRoutePropertyId, selected.getId())) {
            clearRoute();
        }

        if (prev >= 0 && prev < propertyMarkers.size() && prev != index) {
            PropertyDto prevProp = currentPins.get(prev);
            Marker prevMarker = propertyMarkers.get(prev);
            prevMarker.setInfoWindow((InfoWindow) null);
            prevMarker.setIcon(createPinDrawable(requireContext(), prevProp.getPropertyType(), false));
        }

        if (index < propertyMarkers.size()) {
            Marker activeMarker = propertyMarkers.get(index);
            activeMarker.setRelatedObject(selected);
            activeMarker.setIcon(createPinDrawable(requireContext(), selected.getPropertyType(), true));
            if (pinCalloutWindow != null) {
                activeMarker.setInfoWindow(pinCalloutWindow);
                activeMarker.showInfoWindow();
            }
            binding.mapView.getController().animateTo(activeMarker.getPosition());
        }
        binding.mapView.invalidate();
    }

    private void closeActivePinCallout() {
        if (binding == null) return;
        if (pinCalloutWindow != null) {
            pinCalloutWindow.close();
        }
        if (selectedIndex >= 0 && selectedIndex < propertyMarkers.size() && selectedIndex < currentPins.size()) {
            Marker prevMarker = propertyMarkers.get(selectedIndex);
            PropertyDto prevProp = currentPins.get(selectedIndex);
            prevMarker.setInfoWindow((InfoWindow) null);
            prevMarker.setIcon(createPinDrawable(requireContext(), prevProp.getPropertyType(), false));
        }
        selectedIndex = -1;
        selectedPropertyId = null;
        binding.mapView.invalidate();
    }

    private void fitAllPins() {
        if (binding == null || currentPins.isEmpty()) return;
        if (currentPins.size() == 1) {
            PropertyDto only = currentPins.get(0);
            GeoPoint pt = new GeoPoint(only.getLatitude(), only.getLongitude());
            binding.mapView.getController().setZoom(15.0);
            binding.mapView.getController().animateTo(pt);
            binding.mapView.invalidate();
            return;
        }
        List<GeoPoint> points = new ArrayList<>(currentPins.size());
        for (PropertyDto p : currentPins) {
            points.add(new GeoPoint(p.getLatitude(), p.getLongitude()));
        }
        fitBoundingBox(points, UiKit.dp(requireContext(), 48));
    }

    private void fitBoundingBox(@NonNull List<GeoPoint> points, int paddingPx) {
        if (binding == null || points.isEmpty()) return;
        BoundingBox box = BoundingBox.fromGeoPointsSafe(points);
        binding.mapView.post(() -> {
            if (binding == null) return;
            if (binding.mapView.getWidth() > 0 && binding.mapView.getHeight() > 0) {
                binding.mapView.zoomToBoundingBox(box, true, paddingPx);
            } else {
                binding.mapView.getController().setCenter(box.getCenterWithDateLine());
            }
            binding.mapView.invalidate();
        });
    }

    private void startRouteToSelected() {
        PropertyDto dest = getRouteTargetProperty();
        if (dest == null || !PropertyMapViewModel.hasValidCoordinates(dest)) return;
        setRouteButtonBusy(true, R.string.map_route_locating);
        requestCurrentLocation(true);
    }

    private void requestCurrentLocation(boolean routeAfter) {
        if (!DeviceLocationHelper.hasLocationPermission(requireContext())) {
            pendingRouteAfterPermission = routeAfter;
            locationPermissionLauncher.launch(DeviceLocationHelper.LOCATION_PERMISSIONS);
            return;
        }
        fetchCurrentLocation(routeAfter);
    }

    private void fetchCurrentLocation(boolean routeAfter) {
        if (binding == null) return;
        if (locationCancellation != null) {
            locationCancellation.cancel();
        }
        locationCancellation = new CancellationSignal();
        pendingRouteAfterLocation = routeAfter;
        binding.btnMapMyLocation.setEnabled(false);

        DeviceLocationHelper.fetchCurrentLocation(
                requireContext(),
                locationCancellation,
                new DeviceLocationHelper.Callback() {
                    @Override
                    public void onLocation(@NonNull Location location) {
                        if (binding == null || !isAdded()) return;
                        binding.btnMapMyLocation.setEnabled(true);
                        myLocationPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
                        addMyLocationMarker(myLocationPoint);

                        if (pendingRouteAfterLocation) {
                            pendingRouteAfterLocation = false;
                            fetchRouteFromMyLocation();
                        } else {
                            setRouteButtonBusy(false, R.string.map_route_btn);
                            binding.mapView.getController().setZoom(15.0);
                            binding.mapView.getController().animateTo(myLocationPoint);
                            binding.mapView.invalidate();
                        }
                    }

                    @Override
                    public void onPermissionRequired() {
                        if (binding == null || !isAdded()) return;
                        binding.btnMapMyLocation.setEnabled(true);
                        boolean route = pendingRouteAfterLocation;
                        pendingRouteAfterLocation = false;
                        pendingRouteAfterPermission = route;
                        locationPermissionLauncher.launch(DeviceLocationHelper.LOCATION_PERMISSIONS);
                    }

                    @Override
                    public void onLocationDisabled() {
                        if (binding == null || !isAdded()) return;
                        binding.btnMapMyLocation.setEnabled(true);
                        pendingRouteAfterLocation = false;
                        setRouteButtonBusy(false, R.string.map_route_btn);
                        DeviceLocationHelper.showLocationDisabledDialog(requireContext());
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        if (binding == null || !isAdded()) return;
                        binding.btnMapMyLocation.setEnabled(true);
                        pendingRouteAfterLocation = false;
                        setRouteButtonBusy(false, R.string.map_route_btn);
                        CustomToast.showError(requireContext(), message);
                    }
                }
        );
    }

    private void fetchRouteFromMyLocation() {
        PropertyDto dest = getRouteTargetProperty();
        if (binding == null || myLocationPoint == null || dest == null || !PropertyMapViewModel.hasValidCoordinates(dest)) {
            setRouteButtonBusy(false, R.string.map_route_btn);
            return;
        }
        if (activeRouteCall != null) {
            activeRouteCall.cancel();
            activeRouteCall = null;
        }

        setRouteButtonBusy(true, R.string.map_route_loading);
        final String targetId = dest.getId();
        final String targetTitle = dest.getTitle();
        final double destLat = dest.getLatitude();
        final double destLng = dest.getLongitude();

        activeRouteCall = OsrmRouteClient.fetchRoute(
                myLocationPoint.getLatitude(),
                myLocationPoint.getLongitude(),
                destLat,
                destLng,
                result -> {
                    if (binding == null || !isAdded()) return;
                    activeRouteCall = null;
                    setRouteButtonBusy(false, R.string.map_route_btn);

                    PropertyDto current = getSelectedProperty();
                    if (current == null || (targetId != null && !Objects.equals(targetId, current.getId()))) {
                        return;
                    }
                    activeRoutePropertyId = targetId;
                    drawRouteOnMap(result, targetTitle != null ? targetTitle : getString(R.string.map_title));
                }
        );
    }

    private void drawRouteOnMap(@NonNull OsrmRouteClient.RouteResult result, @NonNull String destTitle) {
        if (binding == null) return;
        Context ctx = requireContext();
        clearRouteOverlaysOnly();

        routeCasingLine = new Polyline(binding.mapView);
        routeCasingLine.setPoints(result.points);
        routeCasingLine.setInfoWindow(null);
        routeCasingLine.getOutlinePaint().setColor(0xE6FFFFFF);
        routeCasingLine.getOutlinePaint().setStrokeWidth(UiKit.dp(ctx, 8));
        routeCasingLine.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        routeCasingLine.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);

        routeMainLine = new Polyline(binding.mapView);
        routeMainLine.setPoints(result.points);
        routeMainLine.setInfoWindow(null);
        routeMainLine.getOutlinePaint().setColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        routeMainLine.getOutlinePaint().setStrokeWidth(UiKit.dp(ctx, 5));
        routeMainLine.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        routeMainLine.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);
        if (result.directFallback) {
            routeMainLine.getOutlinePaint().setPathEffect(
                    new DashPathEffect(new float[]{UiKit.dp(ctx, 9), UiKit.dp(ctx, 6)}, 0f)
            );
        }

        // Insert right above MapEventsOverlay and beneath property pins and the user dot.
        int insertIndex = mapEventsOverlay != null ? 1 : 0;
        if (insertIndex > binding.mapView.getOverlays().size()) {
            insertIndex = 0;
        }
        binding.mapView.getOverlays().add(insertIndex, routeMainLine);
        binding.mapView.getOverlays().add(insertIndex, routeCasingLine);

        String dist = OsrmRouteClient.formatDistance(ctx, result.distanceMeters);
        String eta = OsrmRouteClient.formatDuration(ctx, result.durationSeconds);
        binding.tvRouteSummary.setText(result.directFallback
                ? getString(R.string.map_route_direct_fmt, dist)
                : getString(R.string.map_route_eta_fmt, eta, dist));
        binding.tvRouteDest.setText(getString(R.string.map_route_to_fmt, destTitle));
        binding.cardRouteInfo.setVisibility(View.VISIBLE);

        List<GeoPoint> boundsPoints = new ArrayList<>(result.points);
        if (myLocationPoint != null) {
            boundsPoints.add(myLocationPoint);
        }
        fitBoundingBox(boundsPoints, UiKit.dp(ctx, 72));
    }

    private void clearRoute() {
        if (activeRouteCall != null) {
            activeRouteCall.cancel();
            activeRouteCall = null;
        }
        activeRoutePropertyId = null;
        setRouteButtonBusy(false, R.string.map_route_btn);
        clearRouteOverlaysOnly();
        if (binding != null) {
            binding.cardRouteInfo.setVisibility(View.GONE);
            binding.mapView.invalidate();
        }
    }

    private void clearRouteOverlaysOnly() {
        if (binding == null) return;
        if (routeCasingLine != null) {
            binding.mapView.getOverlays().remove(routeCasingLine);
            routeCasingLine = null;
        }
        if (routeMainLine != null) {
            binding.mapView.getOverlays().remove(routeMainLine);
            routeMainLine = null;
        }
    }

    private void openExternalNavigation() {
        PropertyDto dest = getRouteTargetProperty();
        if (dest == null || !PropertyMapViewModel.hasValidCoordinates(dest)) return;
        double lat = dest.getLatitude();
        double lng = dest.getLongitude();

        Intent navIntent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f", lat, lng))
        );
        try {
            startActivity(navIntent);
        } catch (ActivityNotFoundException e) {
            String label = Uri.encode(dest.getTitle() != null ? dest.getTitle() : getString(R.string.map_title));
            Intent geoIntent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", lat, lng, lat, lng, label))
            );
            try {
                startActivity(geoIntent);
            } catch (ActivityNotFoundException ex) {
                CustomToast.showInfo(requireContext(), getString(R.string.map_route_no_app));
            }
        }
    }

    private void setRouteButtonBusy(boolean busy, @StringRes int labelRes) {
        routeBusy = busy;
        routeBusyLabelRes = labelRes;
        if (pinCalloutWindow != null) {
            pinCalloutWindow.syncRouteButton();
        }
    }

    @Nullable
    private PropertyDto getSelectedProperty() {
        if (selectedIndex < 0 || selectedIndex >= currentPins.size()) {
            return null;
        }
        return currentPins.get(selectedIndex);
    }

    @Nullable
    private PropertyDto getRouteTargetProperty() {
        PropertyDto selected = getSelectedProperty();
        if (selected != null) return selected;
        int routeIdx = findPropertyIndexById(activeRoutePropertyId);
        return routeIdx >= 0 ? currentPins.get(routeIdx) : null;
    }

    private void addMyLocationMarker(@NonNull GeoPoint point) {
        if (binding == null) return;
        if (myLocationMarker != null) {
            binding.mapView.getOverlays().remove(myLocationMarker);
        }
        myLocationMarker = new Marker(binding.mapView);
        myLocationMarker.setPosition(point);
        myLocationMarker.setTitle(getString(R.string.map_you_title));
        myLocationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        myLocationMarker.setIcon(createMyLocationDrawable(requireContext()));
        binding.mapView.getOverlays().add(myLocationMarker);
    }

    /**
     * In-map callout popup displayed directly above a clicked property pointer.
     */
    private final class PropertyInfoWindow extends InfoWindow {

        private final ViewMapPinCalloutBinding callout;
        @Nullable
        private PropertyDto boundProperty;

        PropertyInfoWindow(@NonNull MapView mapView) {
            super(ViewMapPinCalloutBinding.inflate(
                    LayoutInflater.from(mapView.getContext()),
                    mapView,
                    false
            ).getRoot(), mapView);
            callout = ViewMapPinCalloutBinding.bind(mView);

            UiKit.attachPressScale(callout.btnCalloutRoute);
            UiKit.attachPressScale(callout.btnCalloutView);

            callout.btnCalloutClose.setOnClickListener(v -> closeActivePinCallout());
            callout.btnCalloutFavorite.setOnClickListener(v -> {
                if (boundProperty == null || boundProperty.getId() == null) return;
                boolean saved = sessionManager.toggleSavedProperty(boundProperty.getId());
                engagementRepository.syncFavorite(boundProperty.getId(), saved);
                refreshFavoriteState();
            });
            callout.btnCalloutRoute.setOnClickListener(v -> startRouteToSelected());
            callout.btnCalloutView.setOnClickListener(v -> {
                if (boundProperty != null && boundProperty.getId() != null && getActivity() instanceof AppNavigator) {
                    ((AppNavigator) getActivity()).openBuildingDetail(boundProperty.getId());
                }
            });
        }

        @Override
        public void onOpen(Object item) {
            if (!(item instanceof Marker)) return;
            Object related = ((Marker) item).getRelatedObject();
            if (!(related instanceof PropertyDto)) return;

            PropertyDto prop = (PropertyDto) related;
            boundProperty = prop;
            Context ctx = mView.getContext();

            callout.tvCalloutType.setText(PropertyCardBinder.formatPropertyType(ctx, prop.getPropertyType()));

            boolean avail = prop.getAvailableFlatCount() > 0
                    || "AVAILABLE".equalsIgnoreCase(prop.getStatus())
                    || prop.isAvailable();
            callout.tvCalloutStatus.setText(avail ? R.string.status_available : R.string.status_unavailable);
            callout.tvCalloutStatus.setBackgroundResource(avail
                    ? R.drawable.bg_card_status_available
                    : R.drawable.bg_card_status_unavailable);

            callout.tvCalloutTitle.setText(prop.getTitle());

            String location = PropertyCardBinder.formatLocation(prop);
            callout.tvCalloutAddress.setText(!location.isEmpty()
                    ? location
                    : PropertyCardBinder.formatPropertyType(ctx, prop.getPropertyType()));

            FlatDto flat = PropertyCardBinder.pickRepresentativeFlat(prop.getFlats());
            if (flat != null) {
                if (flat.getRentAmount() > 0) {
                    String currency = flat.getCurrency() != null && !flat.getCurrency().trim().isEmpty()
                            ? flat.getCurrency() : prop.getCurrency();
                    callout.tvCalloutPrice.setText(DateTimeUtils.formatCurrency(flat.getRentAmount(), currency));
                    callout.tvCalloutPeriod.setVisibility(View.VISIBLE);
                } else {
                    callout.tvCalloutPrice.setText(R.string.search_contact_for_rent);
                    callout.tvCalloutPeriod.setVisibility(View.GONE);
                }
                int beds = flat.getBedrooms();
                callout.tvCalloutSpec.setText(beds <= 0
                        ? getString(R.string.property_studio)
                        : getResources().getQuantityString(R.plurals.property_beds_count, beds, beds));
            } else {
                if (prop.getMinRent() != null && prop.getMinRent() > 0) {
                    callout.tvCalloutPrice.setText(DateTimeUtils.formatCurrency(prop.getMinRent(), prop.getCurrency()));
                    callout.tvCalloutPeriod.setVisibility(View.VISIBLE);
                } else {
                    callout.tvCalloutPrice.setText(R.string.search_contact_for_rent);
                    callout.tvCalloutPeriod.setVisibility(View.GONE);
                }
                int floors = prop.getTotalFloors();
                callout.tvCalloutSpec.setText(floors > 0
                        ? getResources().getQuantityString(R.plurals.property_floors_count, floors, floors)
                        : "");
            }

            refreshFavoriteState();
            syncRouteButton();
        }

        @Override
        public void onClose() {
            boundProperty = null;
        }

        void refreshFavoriteState() {
            if (boundProperty == null || boundProperty.getId() == null) return;
            boolean saved = sessionManager.isPropertySaved(boundProperty.getId());
            callout.btnCalloutFavorite.setImageResource(saved ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            callout.btnCalloutFavorite.setColorFilter(ContextCompat.getColor(
                    mView.getContext(),
                    saved ? R.color.home_heart_saved : R.color.text_muted
            ));
        }

        void syncRouteButton() {
            callout.btnCalloutRoute.setEnabled(!routeBusy);
            callout.tvCalloutRouteLabel.setText(routeBusyLabelRes);
        }
    }

    @NonNull
    private static Drawable createPinDrawable(
            @NonNull Context ctx,
            @Nullable String propertyType,
            boolean selected
    ) {
        int sizeDp = selected ? 40 : 32;
        int tailDp = selected ? 7 : 5;
        int w = UiKit.dp(ctx, sizeDp);
        int h = w + UiKit.dp(ctx, tailDp);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float cx = w / 2f;
        float r = (w / 2f) - UiKit.dp(ctx, 2);
        float cy = r + UiKit.dp(ctx, 2);

        @ColorInt int fillColor = pinColorForType(ctx, propertyType, selected);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(fillColor);
        fill.setStyle(Paint.Style.FILL);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setColor(Color.WHITE);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(UiKit.dp(ctx, selected ? 3 : 2));

        // Tail pointer
        Path tail = new Path();
        float tailTopY = cy + r * 0.55f;
        float tailHalfW = r * 0.42f;
        tail.moveTo(cx - tailHalfW, tailTopY);
        tail.lineTo(cx, h - UiKit.dp(ctx, 1));
        tail.lineTo(cx + tailHalfW, tailTopY);
        tail.close();
        canvas.drawPath(tail, stroke);
        canvas.drawPath(tail, fill);

        // Circle head
        canvas.drawCircle(cx, cy, r, fill);
        canvas.drawCircle(cx, cy, r, stroke);

        // Inner type icon
        Drawable rawIcon = ContextCompat.getDrawable(ctx, typeIconRes(propertyType));
        if (rawIcon != null) {
            Drawable icon = DrawableCompat.wrap(rawIcon.mutate());
            DrawableCompat.setTint(icon, Color.WHITE);
            int iconSize = Math.round(r * 1.05f);
            int left = Math.round(cx - iconSize / 2f);
            int top = Math.round(cy - iconSize / 2f);
            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(canvas);
        }

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    @NonNull
    private static Drawable createMyLocationDrawable(@NonNull Context ctx) {
        int size = UiKit.dp(ctx, 22);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        float c = size / 2f;

        Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        halo.setColor(0x3800779E);
        canvas.drawCircle(c, c, c, halo);

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setColor(Color.WHITE);
        canvas.drawCircle(c, c, c * 0.62f, border);

        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(ContextCompat.getColor(ctx, R.color.brand_primary));
        canvas.drawCircle(c, c, c * 0.42f, dot);

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    @ColorInt
    private static int pinColorForType(
            @NonNull Context ctx,
            @Nullable String propertyType,
            boolean selected
    ) {
        if (selected) {
            return ContextCompat.getColor(ctx, R.color.home_heart_saved);
        }
        String upper = propertyType != null ? propertyType.trim().toUpperCase(Locale.US) : "";
        switch (upper) {
            case PropertyMapViewModel.CATEGORY_HOUSE:
                return ContextCompat.getColor(ctx, R.color.navy_primary);
            case PropertyMapViewModel.CATEGORY_APARTMENT:
                return ContextCompat.getColor(ctx, R.color.brand_primary);
            default:
                return ContextCompat.getColor(ctx, R.color.cta_mint);
        }
    }

    @DrawableRes
    private static int typeIconRes(@Nullable String raw) {
        if (raw == null) return R.drawable.ic_cat_apartment;
        switch (raw.trim().toUpperCase(Locale.US)) {
            case "HOUSE":
                return R.drawable.ic_cat_house;
            case "PENTHOUSE":
            case "VILLA":
                return R.drawable.ic_cat_villa;
            case "STUDIO":
                return R.drawable.ic_home_key;
            case "APARTMENT":
                return R.drawable.ic_cat_apartment;
            default:
                return R.drawable.ic_buildings;
        }
    }

    @Override
    public void onDestroyView() {
        if (locationCancellation != null) {
            locationCancellation.cancel();
            locationCancellation = null;
        }
        if (activeRouteCall != null) {
            activeRouteCall.cancel();
            activeRouteCall = null;
        }
        for (Marker marker : propertyMarkers) {
            marker.setInfoWindow((InfoWindow) null);
        }
        if (pinCalloutWindow != null) {
            pinCalloutWindow.onDetach();
            pinCalloutWindow = null;
        }
        if (binding != null) {
            binding.mapView.onDetach();
        }
        super.onDestroyView();
        binding = null;
    }
}
