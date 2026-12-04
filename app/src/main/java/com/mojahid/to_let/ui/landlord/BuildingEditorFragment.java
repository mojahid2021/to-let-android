package com.mojahid.to_let.ui.landlord;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentBuildingEditorBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.MapPickerDialogFragment;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.DeviceLocationHelper;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.List;
import java.util.Locale;

public class BuildingEditorFragment extends Fragment {

    private static final String ARG_PROPERTY = "arg_property";
    private static final String REQUEST_BUILDING_MAP_PICK = "request_building_map_pick";
    private static final double DEFAULT_LAT = 23.7461;
    private static final double DEFAULT_LNG = 90.3742;

    private FragmentBuildingEditorBinding binding;
    private BuildingEditorViewModel viewModel;
    private AppNavigator navigator;
    private EditorPhotoAdapter photoAdapter;

    private String selectedType = "APARTMENT";
    private int totalFloors = 5;
    private double pinLat = DEFAULT_LAT;
    private double pinLng = DEFAULT_LNG;
    private int editingDraftIndex = -1;
    private boolean initializedForm = false;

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

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotosLauncher =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(20), uris -> {
                if (uris == null || uris.isEmpty() || binding == null) return;
                viewModel.addPickedUris(uris);
                refreshPhotosUi();
            });

    public static BuildingEditorFragment newInstance(@Nullable PropertyDto existingProperty) {
        BuildingEditorFragment fragment = new BuildingEditorFragment();
        Bundle args = new Bundle();
        if (existingProperty != null) {
            args.putSerializable(ARG_PROPERTY, existingProperty);
        }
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
        binding = FragmentBuildingEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BuildingEditorViewModel.class);

        PropertyDto argProp = getArguments() != null
                ? (PropertyDto) getArguments().getSerializable(ARG_PROPERTY)
                : null;
        if (!initializedForm) {
            viewModel.initWithProperty(argProp);
            initializedForm = true;
            if (argProp != null) {
                populateForm(argProp);
            } else {
                binding.btnSave.setText("Create building");
                binding.tvFloorsValue.setText(String.valueOf(totalFloors));
                binding.tvFlatsHelper.setVisibility(View.VISIBLE);
            }
        }
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(viewModel.getExistingProperty().getValue() != null || argProp != null
                        ? R.string.edit_building_title
                        : R.string.add_building_title),
                getString(R.string.landlord_workspace_label)
        );

        setupPhotoRecycler();
        setupMap();
        setupListeners();
        setupFragmentResults();
        observeViewModel();
        refreshPhotosUi();
        renderFlatsList();
    }

    private void populateForm(@NonNull PropertyDto p) {
        binding.pageHeader.setTitle(R.string.edit_building_title);
        binding.btnSave.setText("Save building");
        binding.fieldTitle.setText(p.getTitle() != null ? p.getTitle() : "");
        binding.fieldAddress.setText(p.getAddress() != null ? p.getAddress() : "");
        binding.fieldCity.setText(p.getCity() != null ? p.getCity() : "");
        binding.etDescription.setText(p.getDescription() != null ? p.getDescription() : "");

        selectedType = "HOUSE".equalsIgnoreCase(p.getPropertyType()) ? "HOUSE" : "APARTMENT";
        updateTypeToggleUi();

        totalFloors = Math.max(1, Math.min(50, p.getTotalFloors()));
        binding.tvFloorsValue.setText(String.valueOf(totalFloors));

        if (p.hasCoordinates()) {
            pinLat = p.getLatitude();
            pinLng = p.getLongitude();
        }
        binding.tvFlatsHelper.setVisibility(View.GONE);
        binding.btnDeleteBuilding.setVisibility(viewModel.canDeleteProperty() ? View.VISIBLE : View.GONE);
    }

    private void setupPhotoRecycler() {
        photoAdapter = new EditorPhotoAdapter(true, position -> {
            viewModel.removePhotoAt(position);
            refreshPhotosUi();
        });
        binding.rvPhotos.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        binding.rvPhotos.setAdapter(photoAdapter);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupMap() {
        binding.mapPin.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapPin.setMultiTouchControls(true);
        GeoPoint start = new GeoPoint(pinLat, pinLng);
        binding.mapPin.getController().setZoom(15.0);
        binding.mapPin.getController().setCenter(start);

        pinMarker = new Marker(binding.mapPin);
        pinMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        pinMarker.setPosition(start);
        pinMarker.setTitle("Building location");
        binding.mapPin.getOverlays().add(pinMarker);

        MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                movePinTo(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                movePinTo(p);
                return true;
            }
        });
        binding.mapPin.getOverlays().add(0, tapOverlay);

        binding.mapPin.setOnTouchListener((v, event) -> {
            int action = event.getAction();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                binding.scrollForm.requestDisallowInterceptTouchEvent(true);
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                binding.scrollForm.requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });

        updateCoordinatesCaption();
    }

    private void movePinTo(@NonNull GeoPoint point) {
        pinLat = point.getLatitude();
        pinLng = point.getLongitude();
        if (pinMarker != null) {
            pinMarker.setPosition(point);
        }
        binding.mapPin.invalidate();
        updateCoordinatesCaption();
    }

    private void updateCoordinatesCaption() {
        binding.tvCoordinatesCaption.setText(String.format(
                Locale.US,
                getString(R.string.location_coordinates_inline),
                pinLat,
                pinLng
        ));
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
        binding.btnUseCurrentLocation.setEnabled(false);
        binding.tvUseCurrentLocation.setText(R.string.location_fetching);

        DeviceLocationHelper.fetchCurrentLocation(
                requireContext(),
                locationCancellation,
                new DeviceLocationHelper.Callback() {
                    @Override
                    public void onLocation(@NonNull Location location) {
                        if (binding == null || !isAdded()) return;
                        resetLocationButton();
                        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
                        movePinTo(point);
                        binding.mapPin.getController().animateTo(point);
                        if (binding.mapPin.getZoomLevelDouble() < 15.5) {
                            binding.mapPin.getController().setZoom(16.0);
                        }
                        CustomToast.showSuccess(requireContext(), getString(R.string.location_updated_toast));
                    }

                    @Override
                    public void onPermissionRequired() {
                        if (binding == null || !isAdded()) return;
                        resetLocationButton();
                        locationPermissionLauncher.launch(DeviceLocationHelper.LOCATION_PERMISSIONS);
                    }

                    @Override
                    public void onLocationDisabled() {
                        if (binding == null || !isAdded()) return;
                        resetLocationButton();
                        DeviceLocationHelper.showLocationDisabledDialog(requireContext());
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        if (binding == null || !isAdded()) return;
                        resetLocationButton();
                        CustomToast.showError(requireContext(), message);
                    }
                }
        );
    }

    private void resetLocationButton() {
        if (binding == null) return;
        binding.btnUseCurrentLocation.setEnabled(true);
        binding.tvUseCurrentLocation.setText(R.string.location_use_current);
    }

    private void openMapPicker() {
        MapPickerDialogFragment.newInstance(REQUEST_BUILDING_MAP_PICK, pinLat, pinLng)
                .show(getParentFragmentManager(), REQUEST_BUILDING_MAP_PICK);
    }

    private void setupListeners() {
        binding.btnUseCurrentLocation.setOnClickListener(v -> requestCurrentLocation());
        binding.btnChooseOnMap.setOnClickListener(v -> openMapPicker());

        binding.btnCancel.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });

        binding.btnTypeApartment.setOnClickListener(v -> {
            selectedType = "APARTMENT";
            updateTypeToggleUi();
        });
        binding.btnTypeHouse.setOnClickListener(v -> {
            selectedType = "HOUSE";
            updateTypeToggleUi();
        });

        binding.btnFloorsMinus.setOnClickListener(v -> {
            int minFloors = viewModel.getExistingProperty().getValue() != null
                    ? Math.max(1, viewModel.getHighestExistingFlatFloor())
                    : 1;
            if (totalFloors > minFloors) {
                totalFloors--;
                binding.tvFloorsValue.setText(String.valueOf(totalFloors));
            } else if (minFloors > 1) {
                CustomToast.showInfo(
                        requireContext(),
                        "Floor in use",
                        "A flat is listed on floor " + minFloors + "."
                );
            }
        });

        binding.btnFloorsPlus.setOnClickListener(v -> {
            if (totalFloors < 50) {
                totalFloors++;
                binding.tvFloorsValue.setText(String.valueOf(totalFloors));
            }
        });

        binding.btnAddPhoto.setOnClickListener(v -> {
            if (viewModel.getPhotos().size() >= 20) {
                CustomToast.showInfo(requireContext(), "Limit reached", "Up to 20 photos allowed.");
                return;
            }
            pickPhotosLauncher.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        binding.btnAddFlat.setOnClickListener(v -> {
            if (navigator == null) return;
            PropertyDto editing = viewModel.getExistingProperty().getValue();
            if (editing != null) {
                navigator.openFlatEditorForProperty(editing, null);
            } else {
                editingDraftIndex = -1;
                navigator.openFlatEditorForDraft(totalFloors, null, pinLat, pinLng);
            }
        });

        binding.btnBatchFlats.setOnClickListener(v -> {
            if (navigator == null) return;
            editingDraftIndex = -1;
            navigator.openFlatEditorForDraft(totalFloors, null, pinLat, pinLng);
        });
        binding.btnManagers.setOnClickListener(v -> {
            PropertyDto editing = viewModel.getExistingProperty().getValue();
            if (editing != null && editing.getId() != null) {
                ListingToolsDialogs.showManagers(requireContext(), editing.getId());
            }
        });

        binding.btnDeleteBuilding.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete building?")
                    .setMessage("This removes the building and its flats. Buildings with pending or approved applications cannot be deleted.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> viewModel.deleteBuilding())
                    .show();
        });

        binding.btnSave.setOnClickListener(v -> {
            binding.alertBanner.hide();
            String title = binding.fieldTitle.getText();
            String address = binding.fieldAddress.getText();
            String city = binding.fieldCity.getText();
            String desc = binding.etDescription.getText() != null
                    ? binding.etDescription.getText().toString()
                    : "";
            viewModel.saveBuilding(
                    requireContext(),
                    title,
                    selectedType,
                    address,
                    city,
                    pinLat,
                    pinLng,
                    totalFloors,
                    desc
            );
        });
    }

    private void setupFragmentResults() {
        getParentFragmentManager().setFragmentResultListener(
                REQUEST_BUILDING_MAP_PICK,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    if (binding == null) return;
                    double lat = bundle.getDouble(MapPickerDialogFragment.EXTRA_LAT, pinLat);
                    double lng = bundle.getDouble(MapPickerDialogFragment.EXTRA_LNG, pinLng);
                    GeoPoint point = new GeoPoint(lat, lng);
                    movePinTo(point);
                    binding.mapPin.getController().animateTo(point);
                }
        );

        getParentFragmentManager().setFragmentResultListener(
                FlatEditorFragment.RESULT_DRAFT_FLAT,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    FlatPayloadDto draft = (FlatPayloadDto) bundle.getSerializable(FlatEditorFragment.EXTRA_DRAFT_FLAT);
                    if (draft != null) {
                        viewModel.upsertDraftFlat(editingDraftIndex, draft);
                        editingDraftIndex = -1;
                        renderFlatsList();
                    }
                    if (bundle.getBoolean(FlatEditorFragment.EXTRA_COORDS_CHANGED, false) && binding != null) {
                        double lat = bundle.getDouble(FlatEditorFragment.EXTRA_LAT, pinLat);
                        double lng = bundle.getDouble(FlatEditorFragment.EXTRA_LNG, pinLng);
                        GeoPoint point = new GeoPoint(lat, lng);
                        movePinTo(point);
                        binding.mapPin.getController().animateTo(point);
                    }
                }
        );

        getParentFragmentManager().setFragmentResultListener(
                FlatEditorFragment.RESULT_PROPERTY_FLAT_CHANGED,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    if (bundle.getBoolean(FlatEditorFragment.EXTRA_COORDS_CHANGED, false) && binding != null) {
                        double lat = bundle.getDouble(FlatEditorFragment.EXTRA_LAT, pinLat);
                        double lng = bundle.getDouble(FlatEditorFragment.EXTRA_LNG, pinLng);
                        GeoPoint point = new GeoPoint(lat, lng);
                        movePinTo(point);
                        binding.mapPin.getController().animateTo(point);
                    }
                    PropertyDto editing = viewModel.getExistingProperty().getValue();
                    if (editing != null && editing.getId() != null) {
                        viewModel.refreshProperty(editing.getId());
                    }
                }
        );
    }

    private void observeViewModel() {
        viewModel.getExistingProperty().observe(getViewLifecycleOwner(), p -> {
            if (p != null) {
                renderFlatsList();
            }
        });

        viewModel.getBatchDone().observe(getViewLifecycleOwner(), event -> {
            if (event.getContentIfNotHandled() != null) {
                CustomToast.showSuccess(requireContext(), getString(R.string.batch_flats_done));
                renderFlatsList();
            }
        });

        viewModel.getSaving().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnSave.setLoading(loading);
            binding.btnCancel.setEnabled(!loading);
            binding.btnDeleteBuilding.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
                binding.scrollForm.smoothScrollTo(0, 0);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getSavedSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), "Saved", msg);
                if (navigator != null) navigator.navigateBack();
            }
        });

        viewModel.getDeletedSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), "Deleted", msg);
                if (navigator != null) navigator.navigateBack();
            }
        });
    }

    private void updateTypeToggleUi() {
        boolean isApt = "APARTMENT".equals(selectedType);
        binding.btnTypeApartment.setBackgroundResource(isApt ? R.drawable.bg_chip_selected : 0);
        binding.btnTypeApartment.setTextColor(ContextCompat.getColor(
                requireContext(), isApt ? R.color.brand_on_primary : R.color.text_secondary
        ));
        binding.btnTypeHouse.setBackgroundResource(!isApt ? R.drawable.bg_chip_selected : 0);
        binding.btnTypeHouse.setTextColor(ContextCompat.getColor(
                requireContext(), !isApt ? R.color.brand_on_primary : R.color.text_secondary
        ));
    }

    private void refreshPhotosUi() {
        List<EditorPhotoAdapter.PhotoItem> items = viewModel.getPhotos();
        photoAdapter.submitList(items);
        binding.rvPhotos.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        binding.btnAddPhoto.setVisibility(items.size() >= 20 ? View.GONE : View.VISIBLE);
    }

    private void renderFlatsList() {
        if (binding == null) return;
        binding.containerFlats.removeAllViews();
        PropertyDto editing = viewModel.getExistingProperty().getValue();

        if (editing != null) {
            binding.btnAddFlat.setVisibility(viewModel.canCreateFlat() ? View.VISIBLE : View.GONE);
            List<FlatDto> flats = editing.getFlats();
            binding.btnBatchFlats.setVisibility(viewModel.canBatchFlats() ? View.VISIBLE : View.GONE);
            binding.btnManagers.setVisibility(viewModel.canViewManagers() ? View.VISIBLE : View.GONE);
            if (flats.isEmpty()) {
                addEmptyFlatsMessage("No flats listed yet. Tap + Add flat above.");
            }
            for (FlatDto flat : flats) {
                View row = LayoutInflater.from(requireContext())
                        .inflate(R.layout.item_editor_flat_row, binding.containerFlats, false);
                TextView tvTitle = row.findViewById(R.id.tv_flat_title);
                TextView tvMeta = row.findViewById(R.id.tv_flat_meta);
                TextView tvPill = row.findViewById(R.id.tv_flat_status_pill);
                TextView btnEdit = row.findViewById(R.id.btn_edit_flat);

                tvTitle.setText("Flat " + flat.getFlatNumber());
                tvMeta.setText(String.format(
                        Locale.US,
                        "Floor %d · %d bed · %d bath · %s/mo",
                        flat.getFloorNumber(),
                        flat.getBedrooms(),
                        flat.getBathrooms(),
                        DateTimeUtils.formatCurrencyBdt(flat.getRentAmount())
                ));
                if (flat.isAvailable()) {
                    tvPill.setText("Free");
                    tvPill.setBackgroundResource(R.drawable.bg_pill_mint);
                    tvPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
                } else {
                    tvPill.setText("Rented");
                    tvPill.setBackgroundResource(R.drawable.bg_pill_grey);
                    tvPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
                }
                View.OnClickListener openEdit = v -> {
                    if (navigator != null) navigator.openFlatEditorForProperty(editing, flat);
                };
                btnEdit.setOnClickListener(openEdit);
                row.setOnClickListener(openEdit);
                binding.containerFlats.addView(row);
            }
            List<FlatPayloadDto> queued = viewModel.getDraftFlats();
            if (!queued.isEmpty() && viewModel.canBatchFlats()) {
                addDraftRows(queued);
                binding.containerFlats.addView(UiKit.createButton(requireContext(),
                        getString(R.string.batch_flats_submit, queued.size()), UiKit.ButtonStyle.PRIMARY,
                        v -> viewModel.submitBatch()));
            }
        } else {
            binding.btnAddFlat.setVisibility(View.VISIBLE);
            List<FlatPayloadDto> drafts = viewModel.getDraftFlats();
            if (drafts.isEmpty()) {
                addEmptyFlatsMessage("No flats added yet. Tap + Add flat above.");
                return;
            }
            addDraftRows(drafts);
        }
    }

    private void addDraftRows(@NonNull List<FlatPayloadDto> drafts) {
        for (int i = 0; i < drafts.size(); i++) {
            final int idx = i;
            FlatPayloadDto draft = drafts.get(i);
            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_editor_flat_row, binding.containerFlats, false);
            TextView tvTitle = row.findViewById(R.id.tv_flat_title);
            TextView tvMeta = row.findViewById(R.id.tv_flat_meta);
            TextView tvPill = row.findViewById(R.id.tv_flat_status_pill);
            TextView btnEdit = row.findViewById(R.id.btn_edit_flat);

            tvTitle.setText("Flat " + draft.getFlatNumber());
            int floor = draft.getFloorNumber() != null ? draft.getFloorNumber() : 1;
            int beds = draft.getBedrooms() != null ? draft.getBedrooms() : 1;
            int baths = draft.getBathrooms() != null ? draft.getBathrooms() : 1;
            double rent = draft.getRentAmount() != null ? draft.getRentAmount() : 0;
            tvMeta.setText(String.format(
                    Locale.US,
                    "Floor %d · %d bed · %d bath · %s/mo",
                    floor, beds, baths, DateTimeUtils.formatCurrencyBdt(rent)
            ));
            tvPill.setText("Ready");
            tvPill.setBackgroundResource(R.drawable.bg_pill_blue);
            tvPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary_pressed));
            View.OnClickListener openDraftEdit = v -> {
                if (navigator != null) {
                    editingDraftIndex = idx;
                    navigator.openFlatEditorForDraft(totalFloors, draft, pinLat, pinLng);
                }
            };
            btnEdit.setOnClickListener(openDraftEdit);
            row.setOnClickListener(openDraftEdit);
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Remove draft flat?")
                        .setMessage("Remove Flat " + draft.getFlatNumber() + " from this new building?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Remove", (d, w) -> {
                            viewModel.removeDraftFlat(idx);
                            renderFlatsList();
                        })
                        .show();
                return true;
            });
            binding.containerFlats.addView(row);
        }
    }

    private void addEmptyFlatsMessage(@NonNull String message) {
        TextView tv = new TextView(requireContext());
        tv.setText(message);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        tv.setTextSize(14f);
        tv.setBackgroundResource(R.drawable.bg_soft_card);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        binding.containerFlats.addView(tv);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.mapPin.onResume();
        }
        PropertyDto editing = viewModel != null ? viewModel.getExistingProperty().getValue() : null;
        if (editing != null && editing.getId() != null) {
            viewModel.refreshProperty(editing.getId());
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.mapPin.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        if (locationCancellation != null) {
            locationCancellation.cancel();
            locationCancellation = null;
        }
        super.onDestroyView();
        if (binding != null) {
            binding.mapPin.onDetach();
        }
        binding = null;
    }
}
