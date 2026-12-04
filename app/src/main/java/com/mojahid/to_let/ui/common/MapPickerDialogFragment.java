package com.mojahid.to_let.ui.common;

import android.location.Location;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.DialogMapPickerBinding;
import com.mojahid.to_let.util.DeviceLocationHelper;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.Locale;

/**
 * Full-screen interactive map picker allowing landlords to tap to choose coordinates
 * or snap directly to their current device location.
 */
public class MapPickerDialogFragment extends DialogFragment {

    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LNG = "extra_lng";

    private static final String ARG_LAT = "arg_lat";
    private static final String ARG_LNG = "arg_lng";
    private static final String ARG_REQUEST_KEY = "arg_request_key";
    private static final double DEFAULT_LAT = 23.7461;
    private static final double DEFAULT_LNG = 90.3742;

    private DialogMapPickerBinding binding;
    private String requestKey = "result_map_location";
    private double selectedLat = DEFAULT_LAT;
    private double selectedLng = DEFAULT_LNG;

    @Nullable
    private Marker pinMarker;
    @Nullable
    private CancellationSignal locationCancellation;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (binding == null) return;
                if (DeviceLocationHelper.hasLocationPermission(requireContext())) {
                    fetchCurrentLocation();
                } else {
                    DeviceLocationHelper.showPermissionRequiredDialog(requireContext());
                }
            });

    public static MapPickerDialogFragment newInstance(
            @NonNull String requestKey,
            double initialLat,
            double initialLng
    ) {
        MapPickerDialogFragment fragment = new MapPickerDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_REQUEST_KEY, requestKey);
        args.putDouble(ARG_LAT, initialLat);
        args.putDouble(ARG_LNG, initialLng);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NORMAL, R.style.Theme_Tolet);
        if (getArguments() != null) {
            requestKey = getArguments().getString(ARG_REQUEST_KEY, "result_map_location");
            selectedLat = getArguments().getDouble(ARG_LAT, DEFAULT_LAT);
            selectedLng = getArguments().getDouble(ARG_LNG, DEFAULT_LNG);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window window = getDialog().getWindow();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = DialogMapPickerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        final int headerBaseTop = binding.mapPickerHeader.getPaddingTop();
        final int footerBaseBottom = binding.mapPickerFooter.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.mapPickerRoot, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.mapPickerHeader.setPadding(
                    binding.mapPickerHeader.getPaddingLeft(),
                    headerBaseTop + bars.top,
                    binding.mapPickerHeader.getPaddingRight(),
                    binding.mapPickerHeader.getPaddingBottom()
            );
            binding.mapPickerFooter.setPadding(
                    binding.mapPickerFooter.getPaddingLeft(),
                    binding.mapPickerFooter.getPaddingTop(),
                    binding.mapPickerFooter.getPaddingRight(),
                    footerBaseBottom + bars.bottom
            );
            return insets;
        });

        setupMap();
        setupListeners();
    }

    private void setupMap() {
        binding.mapPickerView.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapPickerView.setMultiTouchControls(true);

        GeoPoint start = new GeoPoint(selectedLat, selectedLng);
        binding.mapPickerView.getController().setZoom(16.0);
        binding.mapPickerView.getController().setCenter(start);

        pinMarker = new Marker(binding.mapPickerView);
        pinMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        pinMarker.setPosition(start);
        pinMarker.setTitle(getString(R.string.location_section_label));
        binding.mapPickerView.getOverlays().add(pinMarker);

        MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                movePinTo(p, true);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                movePinTo(p, true);
                return true;
            }
        });
        binding.mapPickerView.getOverlays().add(0, tapOverlay);
        updateCoordinatesLabel();
    }

    private void setupListeners() {
        binding.btnClosePicker.setOnClickListener(v -> dismissAllowingStateLoss());
        binding.btnZoomIn.setOnClickListener(v -> binding.mapPickerView.getController().zoomIn());
        binding.btnZoomOut.setOnClickListener(v -> binding.mapPickerView.getController().zoomOut());

        View.OnClickListener myLocationClick = v -> requestCurrentLocation();
        binding.btnMapMyLocation.setOnClickListener(myLocationClick);
        binding.btnPickerUseCurrent.setOnClickListener(myLocationClick);

        binding.btnConfirmLocation.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putDouble(EXTRA_LAT, selectedLat);
            result.putDouble(EXTRA_LNG, selectedLng);
            getParentFragmentManager().setFragmentResult(requestKey, result);
            dismissAllowingStateLoss();
        });
    }

    private void requestCurrentLocation() {
        if (!DeviceLocationHelper.hasLocationPermission(requireContext())) {
            locationPermissionLauncher.launch(DeviceLocationHelper.LOCATION_PERMISSIONS);
            return;
        }
        fetchCurrentLocation();
    }

    private void fetchCurrentLocation() {
        if (binding == null) return;
        if (locationCancellation != null) {
            locationCancellation.cancel();
        }
        locationCancellation = new CancellationSignal();
        setFetchingUi(true);

        DeviceLocationHelper.fetchCurrentLocation(
                requireContext(),
                locationCancellation,
                new DeviceLocationHelper.Callback() {
                    @Override
                    public void onLocation(@NonNull Location location) {
                        if (binding == null || !isAdded()) return;
                        setFetchingUi(false);
                        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
                        movePinTo(point, true);
                        if (binding.mapPickerView.getZoomLevelDouble() < 16.0) {
                            binding.mapPickerView.getController().setZoom(16.5);
                        }
                        CustomToast.showSuccess(requireContext(), getString(R.string.location_updated_toast));
                    }

                    @Override
                    public void onPermissionRequired() {
                        if (binding == null || !isAdded()) return;
                        setFetchingUi(false);
                        locationPermissionLauncher.launch(DeviceLocationHelper.LOCATION_PERMISSIONS);
                    }

                    @Override
                    public void onLocationDisabled() {
                        if (binding == null || !isAdded()) return;
                        setFetchingUi(false);
                        DeviceLocationHelper.showLocationDisabledDialog(requireContext());
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        if (binding == null || !isAdded()) return;
                        setFetchingUi(false);
                        CustomToast.showError(requireContext(), message);
                    }
                }
        );
    }

    private void setFetchingUi(boolean fetching) {
        if (binding == null) return;
        binding.btnPickerUseCurrent.setEnabled(!fetching);
        binding.btnMapMyLocation.setEnabled(!fetching);
        binding.btnPickerUseCurrent.setText(
                fetching ? R.string.location_fetching : R.string.location_use_current
        );
    }

    private void movePinTo(@NonNull GeoPoint point, boolean animate) {
        selectedLat = point.getLatitude();
        selectedLng = point.getLongitude();
        if (pinMarker != null) {
            pinMarker.setPosition(point);
        }
        if (animate) {
            binding.mapPickerView.getController().animateTo(point);
        }
        binding.mapPickerView.invalidate();
        updateCoordinatesLabel();
    }

    private void updateCoordinatesLabel() {
        binding.tvPickerCoords.setText(String.format(
                Locale.US,
                getString(R.string.location_coordinates_value),
                selectedLat,
                selectedLng
        ));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.mapPickerView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.mapPickerView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        if (locationCancellation != null) {
            locationCancellation.cancel();
            locationCancellation = null;
        }
        if (binding != null) {
            binding.mapPickerView.onDetach();
        }
        super.onDestroyView();
        binding = null;
    }
}
