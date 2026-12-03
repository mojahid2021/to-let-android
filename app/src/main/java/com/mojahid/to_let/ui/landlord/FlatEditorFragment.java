package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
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
import com.mojahid.to_let.databinding.FragmentFlatEditorBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;

import java.util.List;
import java.util.Locale;

public class FlatEditorFragment extends Fragment {

    public static final String RESULT_DRAFT_FLAT = "result_draft_flat";
    public static final String EXTRA_DRAFT_FLAT = "extra_draft_flat";
    public static final String RESULT_PROPERTY_FLAT_CHANGED = "result_property_flat_changed";

    private static final String ARG_PROPERTY = "arg_property";
    private static final String ARG_FLAT = "arg_flat";
    private static final String ARG_TOTAL_FLOORS = "arg_total_floors";
    private static final String ARG_DRAFT_FLAT = "arg_draft_flat";

    private FragmentFlatEditorBinding binding;
    private FlatEditorViewModel viewModel;
    private AppNavigator navigator;
    private EditorPhotoAdapter photoAdapter;

    @Nullable
    private PropertyDto property;
    @Nullable
    private FlatDto existingFlat;
    private int totalFloors = 1;

    private int floorNumber = 1;
    private int bedrooms = 2;
    private int bathrooms = 2;
    private String flatStatus = "AVAILABLE";
    private boolean initializedForm = false;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotosLauncher =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(10), uris -> {
                if (uris == null || uris.isEmpty() || binding == null) return;
                viewModel.addPickedUris(uris);
                refreshPhotosUi();
            });

    public static FlatEditorFragment newInstanceForProperty(
            @NonNull PropertyDto property,
            @Nullable FlatDto existingFlat
    ) {
        FlatEditorFragment fragment = new FlatEditorFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROPERTY, property);
        if (existingFlat != null) {
            args.putSerializable(ARG_FLAT, existingFlat);
        }
        fragment.setArguments(args);
        return fragment;
    }

    public static FlatEditorFragment newInstanceForDraft(
            int totalFloors,
            @Nullable FlatPayloadDto existingDraft
    ) {
        FlatEditorFragment fragment = new FlatEditorFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TOTAL_FLOORS, Math.max(1, totalFloors));
        if (existingDraft != null) {
            args.putSerializable(ARG_DRAFT_FLAT, existingDraft);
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
        binding = FragmentFlatEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(FlatEditorViewModel.class);

        binding.fieldSize.getEditText().setInputType(InputType.TYPE_CLASS_NUMBER);
        binding.fieldRent.getEditText().setInputType(InputType.TYPE_CLASS_NUMBER);

        Bundle args = getArguments();
        FlatPayloadDto draft = null;
        if (args != null) {
            property = (PropertyDto) args.getSerializable(ARG_PROPERTY);
            existingFlat = (FlatDto) args.getSerializable(ARG_FLAT);
            draft = (FlatPayloadDto) args.getSerializable(ARG_DRAFT_FLAT);
            totalFloors = property != null
                    ? Math.max(1, property.getTotalFloors())
                    : Math.max(1, args.getInt(ARG_TOTAL_FLOORS, 1));
        }

        if (!initializedForm) {
            initializedForm = true;
            if (property != null) {
                binding.tvBuildingSubtitle.setText(property.getTitle() != null ? property.getTitle() : "Building");
            } else {
                binding.tvBuildingSubtitle.setText("New building");
            }

            if (existingFlat != null) {
                binding.tvTitle.setText(R.string.edit_flat_title);
                binding.fieldFlatNumber.setText(existingFlat.getFlatNumber() != null ? existingFlat.getFlatNumber() : "");
                floorNumber = Math.max(1, Math.min(totalFloors, existingFlat.getFloorNumber()));
                bedrooms = existingFlat.getBedrooms();
                bathrooms = existingFlat.getBathrooms();
                if (existingFlat.getSizeSqFt() != null) {
                    binding.fieldSize.setText(String.valueOf(existingFlat.getSizeSqFt()));
                }
                binding.fieldRent.setText(String.valueOf(Math.round(existingFlat.getRentAmount())));
                flatStatus = "RENTED".equalsIgnoreCase(existingFlat.getStatus()) ? "RENTED" : "AVAILABLE";
                binding.layoutStatusToggle.setVisibility(View.VISIBLE);
                binding.btnDeleteFlat.setVisibility(viewModel.canDeleteFlat() ? View.VISIBLE : View.GONE);
                viewModel.initPhotos(existingFlat.getImages());
            } else if (draft != null) {
                binding.tvTitle.setText(R.string.edit_flat_title);
                binding.fieldFlatNumber.setText(draft.getFlatNumber() != null ? draft.getFlatNumber() : "");
                floorNumber = draft.getFloorNumber() != null
                        ? Math.max(1, Math.min(totalFloors, draft.getFloorNumber()))
                        : 1;
                bedrooms = draft.getBedrooms() != null ? draft.getBedrooms() : 2;
                bathrooms = draft.getBathrooms() != null ? draft.getBathrooms() : 2;
                if (draft.getSizeSqFt() != null) {
                    binding.fieldSize.setText(String.valueOf(draft.getSizeSqFt()));
                }
                if (draft.getRentAmount() != null) {
                    binding.fieldRent.setText(String.valueOf(Math.round(draft.getRentAmount())));
                }
                viewModel.initPhotos(draft.getImages());
            } else {
                binding.tvTitle.setText(R.string.add_flat_title);
            }
        }

        setupPhotoRecycler();
        setupListeners();
        observeViewModel();
        updateFloorUi();
        updateBedroomsUi();
        updateBathroomsUi();
        updateStatusUi();
        refreshPhotosUi();
    }

    private void setupPhotoRecycler() {
        photoAdapter = new EditorPhotoAdapter(false, position -> {
            viewModel.removePhotoAt(position);
            refreshPhotosUi();
        });
        binding.rvPhotos.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        binding.rvPhotos.setAdapter(photoAdapter);
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });
        binding.btnCancel.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });

        binding.btnFloorMinus.setOnClickListener(v -> {
            if (floorNumber > 1) {
                floorNumber--;
                updateFloorUi();
            }
        });
        binding.btnFloorPlus.setOnClickListener(v -> {
            if (floorNumber < totalFloors) {
                floorNumber++;
                updateFloorUi();
            }
        });
        binding.tvFloorValue.setOnClickListener(v -> showFloorPickerDialog());

        binding.btnBed0.setOnClickListener(v -> selectBedrooms(0));
        binding.btnBed1.setOnClickListener(v -> selectBedrooms(1));
        binding.btnBed2.setOnClickListener(v -> selectBedrooms(2));
        binding.btnBed3.setOnClickListener(v -> selectBedrooms(3));
        binding.btnBed4.setOnClickListener(v -> selectBedrooms(4));

        binding.btnBath1.setOnClickListener(v -> selectBathrooms(1));
        binding.btnBath2.setOnClickListener(v -> selectBathrooms(2));
        binding.btnBath3.setOnClickListener(v -> selectBathrooms(3));
        binding.btnBath4.setOnClickListener(v -> selectBathrooms(4));

        binding.btnStatusAvailable.setOnClickListener(v -> {
            flatStatus = "AVAILABLE";
            updateStatusUi();
        });
        binding.btnStatusRented.setOnClickListener(v -> {
            flatStatus = "RENTED";
            updateStatusUi();
        });

        binding.btnAddPhoto.setOnClickListener(v -> {
            if (viewModel.getPhotos().size() >= 10) {
                CustomToast.showInfo(requireContext(), "Limit reached", "Up to 10 photos allowed per flat.");
                return;
            }
            pickPhotosLauncher.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        binding.btnDeleteFlat.setOnClickListener(v -> {
            if (property == null || existingFlat == null) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete flat " + existingFlat.getFlatNumber() + "?")
                    .setMessage("Flats with pending or approved applications, or the last flat of a building, cannot be deleted.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> viewModel.deleteFlat(property.getId(), existingFlat.getId()))
                    .show();
        });

        binding.btnSave.setOnClickListener(v -> {
            binding.alertBanner.hide();
            viewModel.saveFlat(
                    requireContext(),
                    property,
                    existingFlat,
                    totalFloors,
                    binding.fieldFlatNumber.getText(),
                    floorNumber,
                    bedrooms,
                    bathrooms,
                    binding.fieldSize.getText(),
                    binding.fieldRent.getText(),
                    existingFlat != null ? flatStatus : null
            );
        });
    }

    private void showFloorPickerDialog() {
        String[] labels = new String[totalFloors];
        for (int i = 0; i < totalFloors; i++) {
            labels[i] = "Floor " + (i + 1);
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Select floor")
                .setItems(labels, (d, which) -> {
                    floorNumber = which + 1;
                    updateFloorUi();
                })
                .show();
    }

    private void selectBedrooms(int value) {
        bedrooms = value;
        updateBedroomsUi();
    }

    private void selectBathrooms(int value) {
        bathrooms = value;
        updateBathroomsUi();
    }

    private void updateFloorUi() {
        binding.tvFloorValue.setText(String.format(Locale.US, "Floor %d", floorNumber));
    }

    private void updateBedroomsUi() {
        applyChip(binding.btnBed0, bedrooms == 0);
        applyChip(binding.btnBed1, bedrooms == 1);
        applyChip(binding.btnBed2, bedrooms == 2);
        applyChip(binding.btnBed3, bedrooms == 3);
        applyChip(binding.btnBed4, bedrooms >= 4);
    }

    private void updateBathroomsUi() {
        applyChip(binding.btnBath1, bathrooms == 1);
        applyChip(binding.btnBath2, bathrooms == 2);
        applyChip(binding.btnBath3, bathrooms == 3);
        applyChip(binding.btnBath4, bathrooms >= 4);
    }

    private void updateStatusUi() {
        boolean isAvailable = "AVAILABLE".equals(flatStatus);
        binding.btnStatusAvailable.setBackgroundResource(isAvailable ? R.drawable.bg_chip_selected : 0);
        binding.btnStatusAvailable.setTextColor(ContextCompat.getColor(
                requireContext(), isAvailable ? R.color.white : R.color.text_secondary
        ));
        binding.btnStatusRented.setBackgroundResource(!isAvailable ? R.drawable.bg_chip_selected : 0);
        binding.btnStatusRented.setTextColor(ContextCompat.getColor(
                requireContext(), !isAvailable ? R.color.white : R.color.text_secondary
        ));
    }

    private void applyChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(), selected ? R.color.white : R.color.text_primary
        ));
    }

    private void refreshPhotosUi() {
        List<EditorPhotoAdapter.PhotoItem> items = viewModel.getPhotos();
        photoAdapter.submitList(items);
        binding.rvPhotos.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        binding.btnAddPhoto.setVisibility(items.size() >= 10 ? View.GONE : View.VISIBLE);
    }

    private void observeViewModel() {
        viewModel.getSaving().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnSave.setLoading(loading);
            binding.btnCancel.setEnabled(!loading);
            binding.btnDeleteFlat.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getDraftReady().observe(getViewLifecycleOwner(), event -> {
            FlatPayloadDto draft = event.getContentIfNotHandled();
            if (draft != null) {
                Bundle result = new Bundle();
                result.putSerializable(EXTRA_DRAFT_FLAT, draft);
                getParentFragmentManager().setFragmentResult(RESULT_DRAFT_FLAT, result);
                if (navigator != null) navigator.navigateBack();
            }
        });

        viewModel.getSavedSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), "Saved", msg);
                getParentFragmentManager().setFragmentResult(RESULT_PROPERTY_FLAT_CHANGED, new Bundle());
                if (navigator != null) navigator.navigateBack();
            }
        });

        viewModel.getDeletedSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showSuccess(requireContext(), "Deleted", msg);
                getParentFragmentManager().setFragmentResult(RESULT_PROPERTY_FLAT_CHANGED, new Bundle());
                if (navigator != null) navigator.navigateBack();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
