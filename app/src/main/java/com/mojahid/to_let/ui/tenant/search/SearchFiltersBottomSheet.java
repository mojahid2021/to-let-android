package com.mojahid.to_let.ui.tenant.search;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.DialogSearchFiltersBinding;
import com.mojahid.to_let.ui.common.CustomTextField;
import com.mojahid.to_let.ui.common.UiKit;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SearchFiltersBottomSheet extends DialogFragment {

    public interface OnApplyListener {
        void onFiltersApplied(
                @Nullable String propertyType,
                @Nullable Double maxRent,
                @Nullable Integer bedrooms,
                @NonNull Map<String, String> extras
        );
    }

    private static final String ARG_EXTRAS = "arg_extras";
    private static final String[] DIVISIONS = {"Barishal", "Chattogram", "Dhaka", "Khulna", "Mymensingh",
            "Rajshahi", "Rangpur", "Sylhet"};
    private static final String[] AMENITIES = {"lift", "generator", "parking", "gas", "water_supply", "balcony",
            "security_guard", "wifi", "air_conditioning", "furnished"};

    /** A dropdown whose labels map to query values; the first entry means "no filter". */
    private static final class Choice {
        final String key;
        final String[] labels;
        final String[] codes;
        CustomTextField field;

        Choice(String key, String[] labels, String[] codes) {
            this.key = key;
            this.labels = labels;
            this.codes = codes;
        }

        @Nullable
        String code() {
            int index = Arrays.asList(labels).indexOf(field.getTrimmedText());
            return index > 0 ? codes[index] : null;
        }
    }

    private final Map<String, String> extras = new HashMap<>();
    private final List<Choice> choices = new ArrayList<>();
    private CustomTextField fieldDistrict;
    private CustomTextField fieldArea;
    private CustomTextField fieldAvailableBy;
    private CustomTextField fieldAmenities;
    private final boolean[] amenityChecked = new boolean[AMENITIES.length];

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
            @Nullable Integer bedrooms,
            @NonNull Map<String, String> extras
    ) {
        SearchFiltersBottomSheet fragment = new SearchFiltersBottomSheet();
        Bundle args = new Bundle();
        if (propertyType != null) args.putString(ARG_TYPE, propertyType);
        if (maxRent != null) args.putDouble(ARG_MAX_RENT, maxRent);
        if (bedrooms != null) args.putInt(ARG_BEDROOMS, bedrooms);
        args.putSerializable(ARG_EXTRAS, new HashMap<>(extras));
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
            Serializable saved = args.getSerializable(ARG_EXTRAS);
            if (saved instanceof Map) {
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) saved).entrySet()) {
                    extras.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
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

        buildExtraFilters();

        binding.btnReset.setOnClickListener(v -> {
            selectedType = null;
            selectedMaxRent = null;
            selectedBedrooms = null;
            extras.clear();
            binding.containerExtraFilters.removeAllViews();
            choices.clear();
            buildExtraFilters();
            refreshSelections();
        });

        binding.btnApplyFilters.setOnClickListener(v -> {
            String availableBy = fieldAvailableBy.getTrimmedText();
            if (!availableBy.isEmpty() && !availableBy.matches("\\d{4}-\\d{2}-\\d{2}")) {
                fieldAvailableBy.setErrorMessage(getString(R.string.filter_available_by_invalid));
                return;
            }
            if (listener != null) {
                listener.onFiltersApplied(selectedType, selectedMaxRent, selectedBedrooms, collectExtras(availableBy));
            }
            dismiss();
        });

        refreshSelections();
    }

    private Map<String, String> collectExtras(@NonNull String availableBy) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Choice choice : choices) {
            String code = choice.code();
            if (code != null) out.put(choice.key, code);
        }
        putIfPresent(out, "district", fieldDistrict.getTrimmedText());
        putIfPresent(out, "area", fieldArea.getTrimmedText());
        putIfPresent(out, "availableBy", availableBy);
        List<String> amenities = new ArrayList<>();
        for (int i = 0; i < AMENITIES.length; i++) {
            if (amenityChecked[i]) amenities.add(AMENITIES[i]);
        }
        putIfPresent(out, "amenities", TextUtils.join(",", amenities));
        return out;
    }

    private static void putIfPresent(@NonNull Map<String, String> map, @NonNull String key, @NonNull String value) {
        if (!value.isEmpty()) map.put(key, value);
    }

    private void buildExtraFilters() {
        Context ctx = requireContext();
        addChoice(ctx, "division", R.string.filter_division,
                withAny(DIVISIONS), withAny(DIVISIONS));
        fieldDistrict = addText(ctx, R.string.filter_district, extras.get("district"));
        fieldArea = addText(ctx, R.string.filter_area, extras.get("area"));
        addChoice(ctx, "furnishing", R.string.filter_furnishing,
                new String[]{"Any", "Furnished", "Semi furnished", "Unfurnished"},
                new String[]{"", "FURNISHED", "SEMI_FURNISHED", "UNFURNISHED"});
        addChoice(ctx, "occupancy", R.string.filter_occupancy,
                new String[]{"Any", "Family", "Bachelor"}, new String[]{"", "FAMILY", "BACHELOR"});
        addChoice(ctx, "petsAllowed", R.string.filter_pets,
                new String[]{"Any", "Pets allowed", "No pets"}, new String[]{"", "true", "false"});
        fieldAvailableBy = addText(ctx, R.string.filter_available_by, extras.get("availableBy"));
        fieldAvailableBy.setHint("YYYY-MM-DD");
        addChoice(ctx, "sort", R.string.filter_sort,
                new String[]{"Newest", "Lowest rent", "Highest rent"}, new String[]{"", "rent_asc", "rent_desc"});
        // The first sort entry is the default, so only an explicit pick is sent.

        List<String> savedAmenities = Arrays.asList(
                extras.containsKey("amenities") ? extras.get("amenities").split(",") : new String[0]);
        for (int i = 0; i < AMENITIES.length; i++) {
            amenityChecked[i] = savedAmenities.contains(AMENITIES[i]);
        }
        fieldAmenities = new CustomTextField(ctx);
        fieldAmenities.setLabel(getString(R.string.filter_amenities));
        EditText amenityInput = fieldAmenities.getEditText();
        amenityInput.setFocusable(false);
        amenityInput.setOnClickListener(v -> new AlertDialog.Builder(ctx)
                .setTitle(R.string.filter_amenities)
                .setMultiChoiceItems(AMENITIES, amenityChecked, (d, which, checked) -> amenityChecked[which] = checked)
                .setPositiveButton(android.R.string.ok, (d, w) -> showAmenities())
                .show());
        showAmenities();
        addWithMargin(ctx, fieldAmenities);
    }

    private void showAmenities() {
        List<String> picked = new ArrayList<>();
        for (int i = 0; i < AMENITIES.length; i++) {
            if (amenityChecked[i]) picked.add(AMENITIES[i].replace('_', ' '));
        }
        fieldAmenities.setText(TextUtils.join(", ", picked));
    }

    private static String[] withAny(@NonNull String[] values) {
        String[] out = new String[values.length + 1];
        out[0] = "Any";
        System.arraycopy(values, 0, out, 1, values.length);
        return out;
    }

    private void addChoice(
            @NonNull Context ctx, @NonNull String key, int labelRes,
            @NonNull String[] labels, @NonNull String[] codes
    ) {
        Choice choice = new Choice(key, labels, codes);
        choice.field = new CustomTextField(ctx);
        choice.field.setLabel(getString(labelRes));
        choice.field.setDropdownItems(labels);
        int selected = Arrays.asList(codes).indexOf(extras.get(key));
        choice.field.setText(labels[selected > 0 ? selected : 0]);
        choices.add(choice);
        addWithMargin(ctx, choice.field);
    }

    private CustomTextField addText(@NonNull Context ctx, int labelRes, @Nullable String value) {
        CustomTextField field = new CustomTextField(ctx);
        field.setLabel(getString(labelRes));
        if (value != null) field.setText(value);
        addWithMargin(ctx, field);
        return field;
    }

    private void addWithMargin(@NonNull Context ctx, @NonNull View view) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 12);
        binding.containerExtraFilters.addView(view, params);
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
                selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
