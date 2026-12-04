package com.mojahid.to_let.ui.tenant.applications;

import android.app.DatePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.CreateBookingResponse;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentApplyFlatBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomTextField;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ApplyFlatFragment extends Fragment {

    private static final String ARG_PROPERTY = "arg_property";
    private static final String ARG_FLAT = "arg_flat";

    private FragmentApplyFlatBinding binding;
    private ApplyFlatViewModel viewModel;
    private AppNavigator navigator;
    private PropertyDto property;
    private FlatDto initialFlat;
    private CustomTextField occupants;
    private CustomTextField occupation;
    private CustomTextField income;
    private CustomTextField pets;
    private CustomTextField stay;
    private CustomTextField references;

    private final Set<String> selectedFlatIds = new LinkedHashSet<>();
    private final Calendar moveInCal = Calendar.getInstance();

    public static ApplyFlatFragment newInstance(@NonNull PropertyDto property, @NonNull FlatDto initialFlat) {
        ApplyFlatFragment fragment = new ApplyFlatFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROPERTY, property);
        args.putSerializable(ARG_FLAT, initialFlat);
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
            property = (PropertyDto) getArguments().getSerializable(ARG_PROPERTY);
            initialFlat = (FlatDto) getArguments().getSerializable(ARG_FLAT);
        }
        // Default move-in: first of next month or +14 days
        moveInCal.add(Calendar.DAY_OF_MONTH, 14);
        moveInCal.set(Calendar.HOUR_OF_DAY, 0);
        moveInCal.set(Calendar.MINUTE, 0);
        moveInCal.set(Calendar.SECOND, 0);
        moveInCal.set(Calendar.MILLISECOND, 0);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentApplyFlatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ApplyFlatViewModel.class);

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.apply_title),
                property != null ? property.getTitle() : null
        );

        if (property != null && initialFlat != null) {
            selectedFlatIds.add(initialFlat.getId());
            bindFlatHeader();
            populateOtherFlats();
        }

        updateMoveInLabel();
        buildApplicantFields();
        binding.btnPickStartDate.setOnClickListener(v -> openDatePicker());

        binding.btnSubmit.setOnClickListener(v -> {
            if (property == null || !validateApplicantFields()) return;
            String occupationText = occupation.getTrimmedText();
            String referencesText = references.getTrimmedText();
            String petsText = pets.getTrimmedText();
            viewModel.submitApplication(
                    property.getId(),
                    new ArrayList<>(selectedFlatIds),
                    moveInCal.getTime(),
                    binding.etNote.getText().toString(),
                    occupants.getTrimmedText().isEmpty() ? null : Integer.valueOf(occupants.getTrimmedText()),
                    occupationText.isEmpty() ? null : occupationText,
                    income.getTrimmedText().isEmpty() ? null : Double.valueOf(income.getTrimmedText()),
                    petsText.equals(getString(R.string.apply_extra_pets_yes)) ? Boolean.TRUE
                            : petsText.equals(getString(R.string.apply_extra_pets_no)) ? Boolean.FALSE : null,
                    stay.getTrimmedText().isEmpty() ? null : Integer.valueOf(stay.getTrimmedText()),
                    referencesText.isEmpty() ? null : referencesText
            );
        });

        observeViewModel();
    }

    private CustomTextField applicantField(int labelRes, int inputType) {
        CustomTextField field = new CustomTextField(requireContext());
        field.setLabel(getString(labelRes));
        field.setInputType(inputType);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Math.round(8 * getResources().getDisplayMetrics().density);
        binding.layoutApplicantExtra.addView(field, params);
        return field;
    }

    private void buildApplicantFields() {
        occupants = applicantField(R.string.apply_extra_occupants, InputType.TYPE_CLASS_NUMBER);
        occupation = applicantField(R.string.apply_extra_occupation, InputType.TYPE_CLASS_TEXT);
        income = applicantField(R.string.apply_extra_income,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        pets = applicantField(R.string.apply_extra_pets, InputType.TYPE_CLASS_TEXT);
        pets.setDropdownItems(new String[]{
                getString(R.string.apply_extra_pets_skip),
                getString(R.string.apply_extra_pets_yes),
                getString(R.string.apply_extra_pets_no)});
        stay = applicantField(R.string.apply_extra_stay, InputType.TYPE_CLASS_NUMBER);
        references = applicantField(R.string.apply_extra_references, InputType.TYPE_CLASS_TEXT);
    }

    /** Every field is optional; a filled one must respect the documented range. */
    private boolean validateApplicantFields() {
        boolean ok = true;
        for (CustomTextField f : new CustomTextField[]{occupants, occupation, income, stay, references}) {
            f.clearError();
        }
        if (!inRange(occupants.getTrimmedText(), 1, 20)) {
            occupants.setErrorMessage(getString(R.string.apply_extra_invalid_occupants));
            ok = false;
        }
        if (!inRange(stay.getTrimmedText(), 1, 120)) {
            stay.setErrorMessage(getString(R.string.apply_extra_invalid_stay));
            ok = false;
        }
        String incomeText = income.getTrimmedText();
        if (!incomeText.isEmpty()) {
            try {
                if (Double.parseDouble(incomeText) < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                income.setErrorMessage(getString(R.string.apply_extra_invalid_income));
                ok = false;
            }
        }
        if (occupation.getTrimmedText().length() > 100) {
            occupation.setErrorMessage(getString(R.string.apply_extra_invalid_text));
            ok = false;
        }
        if (references.getTrimmedText().length() > 500) {
            references.setErrorMessage(getString(R.string.apply_extra_invalid_text));
            ok = false;
        }
        return ok;
    }

    private static boolean inRange(@NonNull String text, int min, int max) {
        if (text.isEmpty()) return true;
        try {
            int value = Integer.parseInt(text);
            return value >= min && value <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void bindFlatHeader() {
        String cover = !initialFlat.getImages().isEmpty()
                ? initialFlat.getImages().get(0)
                : (!property.getImages().isEmpty() ? property.getImages().get(0) : null);
        ImageLoader.loadMediaKey(binding.ivFlatThumb, cover);

        binding.tvFlatTitle.setText(String.format(
                Locale.getDefault(),
                "Flat %s, %s",
                initialFlat.getFlatNumber(),
                property.getTitle()
        ));
        String beds = initialFlat.getBedrooms() == 0
                ? "Studio"
                : initialFlat.getBedrooms() + (initialFlat.getBedrooms() == 1 ? " bedroom" : " bedrooms");
        binding.tvFlatSpecs.setText(String.format(
                Locale.getDefault(),
                "Floor %d · %s",
                initialFlat.getFloorNumber(),
                beds
        ));
        binding.tvFlatRent.setText(String.format(
                Locale.getDefault(),
                "%s / month",
                DateTimeUtils.formatCurrencyBdt(initialFlat.getRentAmount())
        ));
    }

    private void populateOtherFlats() {
        List<FlatDto> otherAvailable = new ArrayList<>();
        for (FlatDto f : property.getFlats()) {
            if (f.isAvailable() && !f.getId().equals(initialFlat.getId())) {
                otherAvailable.add(f);
            }
        }
        if (otherAvailable.isEmpty()) {
            binding.sectionOtherFlats.setVisibility(View.GONE);
            return;
        }
        binding.sectionOtherFlats.setVisibility(View.VISIBLE);
        binding.layoutFlatChips.removeAllViews();

        for (FlatDto f : otherAvailable) {
            TextView chip = new TextView(requireContext());
            chip.setText("Flat " + f.getFlatNumber());
            chip.setTextSize(13f);
            chip.setTypeface(chip.getTypeface(), android.graphics.Typeface.BOLD);
            int hPad = dp(14);
            int vPad = dp(9);
            chip.setPadding(hPad, vPad, hPad, vPad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(dp(8));
            chip.setLayoutParams(lp);
            styleFlatChip(chip, selectedFlatIds.contains(f.getId()));
            chip.setOnClickListener(v -> {
                if (selectedFlatIds.contains(f.getId())) {
                    selectedFlatIds.remove(f.getId());
                } else if (selectedFlatIds.size() < 10) {
                    selectedFlatIds.add(f.getId());
                } else {
                    CustomToast.showWarning(requireContext(), "Limit reached", "You can select up to 10 flats.");
                }
                styleFlatChip(chip, selectedFlatIds.contains(f.getId()));
            });
            binding.layoutFlatChips.addView(chip);
        }
    }

    private void styleFlatChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    private void openDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, year, month, dayOfMonth) -> {
                    moveInCal.set(Calendar.YEAR, year);
                    moveInCal.set(Calendar.MONTH, month);
                    moveInCal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateMoveInLabel();
                },
                moveInCal.get(Calendar.YEAR),
                moveInCal.get(Calendar.MONTH),
                moveInCal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000L);
        dialog.show();
    }

    private void updateMoveInLabel() {
        String text = new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(moveInCal.getTime());
        binding.tvStartDate.setText(text);
    }

    private void observeViewModel() {
        viewModel.getSubmitting().observe(getViewLifecycleOwner(), busy -> {
            binding.btnSubmit.setLoading(Boolean.TRUE.equals(busy));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getApplySuccess().observe(getViewLifecycleOwner(), event -> {
            CreateBookingResponse response = event.getContentIfNotHandled();
            if (response != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        "Application sent",
                        "The landlord will review your application."
                );
                if (navigator != null) {
                    navigator.openApplications();
                }
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
