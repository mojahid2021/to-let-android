package com.mojahid.to_let.ui.tenant.search;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.DialogSearchFiltersBinding;

public class SearchFiltersBottomSheet extends DialogFragment {

    public interface OnApplyListener {
        void onFiltersApplied(
                @Nullable String propertyType,
                @Nullable Double maxRent,
                @Nullable Integer bedrooms
        );
    }

    private static final String ARG_TYPE = "arg_type";
    private static final String ARG_MAX_RENT = "arg_max_rent";
    private static final String ARG_BEDROOMS = "arg_bedrooms";

    private DialogSearchFiltersBinding binding;
    @Nullable
    private OnApplyListener listener;

    @Nullable
    private String selectedType;
    @Nullable
    private Double selectedMaxRent;
    @Nullable
    private Integer selectedBedrooms;

    public static SearchFiltersBottomSheet newInstance(
            @Nullable String propertyType,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        SearchFiltersBottomSheet fragment = new SearchFiltersBottomSheet();
        Bundle args = new Bundle();
        if (propertyType != null) args.putString(ARG_TYPE, propertyType);
        if (maxRent != null) args.putDouble(ARG_MAX_RENT, maxRent);
        if (bedrooms != null) args.putInt(ARG_BEDROOMS, bedrooms);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnApplyListener(@Nullable OnApplyListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.ToLetBottomSheetDialog);
        Bundle args = getArguments();
        if (args != null) {
            selectedType = args.getString(ARG_TYPE, null);
            selectedMaxRent = args.containsKey(ARG_MAX_RENT) ? args.getDouble(ARG_MAX_RENT) : null;
            selectedBedrooms = args.containsKey(ARG_BEDROOMS) ? args.getInt(ARG_BEDROOMS) : null;
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = DialogSearchFiltersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window window = getDialog().getWindow();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.45f);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.optRent15k.setOnClickListener(v -> {
            selectedMaxRent = 15000.0;
            refreshSelections();
        });
        binding.optRent25k.setOnClickListener(v -> {
            selectedMaxRent = 25000.0;
            refreshSelections();
        });
        binding.optRent40k.setOnClickListener(v -> {
            selectedMaxRent = 40000.0;
            refreshSelections();
        });
        binding.optRentAny.setOnClickListener(v -> {
            selectedMaxRent = null;
            refreshSelections();
        });

        binding.optBedAny.setOnClickListener(v -> {
            selectedBedrooms = null;
            refreshSelections();
        });
        binding.optBed1.setOnClickListener(v -> {
            selectedBedrooms = 1;
            refreshSelections();
        });
        binding.optBed2.setOnClickListener(v -> {
            selectedBedrooms = 2;
            refreshSelections();
        });
        binding.optBed3.setOnClickListener(v -> {
            selectedBedrooms = 3;
            refreshSelections();
        });

        binding.optTypeAny.setOnClickListener(v -> {
            selectedType = null;
            refreshSelections();
        });
        binding.optTypeApartment.setOnClickListener(v -> {
            selectedType = "APARTMENT";
            refreshSelections();
        });
        binding.optTypeHouse.setOnClickListener(v -> {
            selectedType = "HOUSE";
            refreshSelections();
        });

        binding.btnReset.setOnClickListener(v -> {
            selectedType = null;
            selectedMaxRent = null;
            selectedBedrooms = null;
            refreshSelections();
        });

        binding.btnApplyFilters.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFiltersApplied(selectedType, selectedMaxRent, selectedBedrooms);
            }
            dismiss();
        });

        refreshSelections();
    }

    private void refreshSelections() {
        applyChipState(binding.optRent15k, selectedMaxRent != null && Math.round(selectedMaxRent) == 15000);
        applyChipState(binding.optRent25k, selectedMaxRent != null && Math.round(selectedMaxRent) == 25000);
        applyChipState(binding.optRent40k, selectedMaxRent != null && Math.round(selectedMaxRent) == 40000);
        applyChipState(binding.optRentAny, selectedMaxRent == null);

        applyChipState(binding.optBedAny, selectedBedrooms == null);
        applyChipState(binding.optBed1, selectedBedrooms != null && selectedBedrooms == 1);
        applyChipState(binding.optBed2, selectedBedrooms != null && selectedBedrooms == 2);
        applyChipState(binding.optBed3, selectedBedrooms != null && selectedBedrooms >= 3);

        applyChipState(binding.optTypeAny, selectedType == null);
        applyChipState(binding.optTypeApartment, "APARTMENT".equalsIgnoreCase(selectedType));
        applyChipState(binding.optTypeHouse, "HOUSE".equalsIgnoreCase(selectedType));
    }

    private void applyChipState(@NonNull TextView view, boolean selected) {
        view.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        view.setTextColor(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.navy_primary : R.color.text_primary
        ));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
