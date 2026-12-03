package com.mojahid.to_let.ui.listing;

import android.text.InputType;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentListYourHomeBinding;
import com.mojahid.to_let.databinding.ItemYieldSliderBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.neighborhoods.NeighborhoodData;
import com.mojahid.to_let.util.InputValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * List your home (website /list-your-home): the steps, a local request form and the yield calculator.
 * Like the website, the request is confirmed on screen and not sent anywhere yet.
 */
public class ListYourHomeFragment extends Fragment {

    private static final int VALUE_MIN = 5_000_000;
    private static final int VALUE_STEP = 500_000;
    private static final int VALUE_DEFAULT_STEPS = 80;   // 45,000,000
    private static final int RENT_MIN = 20_000;
    private static final int RENT_STEP = 5_000;
    private static final int RENT_DEFAULT_STEPS = 23;    // 135,000
    private static final int RENT_MIN_ACCEPTED = 5_000;
    private static final int RENT_MAX_ACCEPTED = 2_000_000;

    private FragmentListYourHomeBinding binding;

    public static ListYourHomeFragment newInstance() {
        return new ListYourHomeFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentListYourHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.list_title),
                getString(R.string.home_landlord_tag)
        );

        String[] titles = getResources().getStringArray(R.array.list_step_titles);
        String[] bodies = getResources().getStringArray(R.array.list_step_bodies);
        for (int i = 0; i < titles.length; i++) {
            binding.containerListSteps.addView(UiKit.createStep(requireContext(), i + 1, titles[i], bodies[i]));
        }

        setupForm();
        setupCalculator();
    }

    private void setupForm() {
        binding.tilListName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        binding.tilListPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        binding.tilListEmail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        binding.tilListRent.setInputType(InputType.TYPE_CLASS_NUMBER);

        List<String> areas = new ArrayList<>();
        for (NeighborhoodData.Area area : NeighborhoodData.ALL) {
            areas.add(getString(area.nameRes));
        }
        areas.add(getString(R.string.list_area_other));
        binding.tilListArea.setDropdownItems(areas.toArray(new String[0]));

        String[] types = {
                getString(R.string.list_type_apartment),
                getString(R.string.list_type_house),
                getString(R.string.list_type_penthouse),
                getString(R.string.list_type_studio)};
        binding.tilListType.setDropdownItems(types);
        binding.tilListType.setText(types[0]);

        String[] beds = {"1", "2", "3", "4", "5", "6"};
        binding.tilListBeds.setDropdownItems(beds);
        binding.tilListBeds.setText("3");

        binding.cbListConsent.setText(getString(R.string.list_f_consent_pre) + " "
                + getString(R.string.list_f_consent_terms) + " "
                + getString(R.string.list_f_consent_mid) + " "
                + getString(R.string.list_f_consent_privacy)
                + getString(R.string.list_f_consent_post));

        binding.slotListSubmit.addView(UiKit.createButton(requireContext(),
                getString(R.string.list_f_submit), UiKit.ButtonStyle.PRIMARY, v -> submit()));
    }

    private void submit() {
        binding.tilListName.clearError();
        binding.tilListPhone.clearError();
        binding.tilListEmail.clearError();
        binding.tilListArea.clearError();
        binding.tilListRent.clearError();
        binding.tvListConsentError.setVisibility(View.GONE);

        String name = binding.tilListName.getTrimmedText();
        String phone = binding.tilListPhone.getTrimmedText();
        String email = binding.tilListEmail.getTrimmedText();
        String area = binding.tilListArea.getTrimmedText();
        double rent = parseRent(binding.tilListRent.getTrimmedText());

        boolean valid = true;
        if (name.length() < 2) {
            binding.tilListName.setErrorMessage(getString(R.string.list_err_name));
            valid = false;
        }
        if (!InputValidator.isBdMobile(phone)) {
            binding.tilListPhone.setErrorMessage(getString(R.string.list_err_phone));
            valid = false;
        }
        if (!email.isEmpty() && !InputValidator.isEmail(email)) {
            binding.tilListEmail.setErrorMessage(getString(R.string.list_err_email));
            valid = false;
        }
        if (area.isEmpty()) {
            binding.tilListArea.setErrorMessage(getString(R.string.list_err_area));
            valid = false;
        }
        if (rent < RENT_MIN_ACCEPTED || rent > RENT_MAX_ACCEPTED) {
            binding.tilListRent.setErrorMessage(getString(R.string.list_err_rent));
            valid = false;
        }
        if (!binding.cbListConsent.isChecked()) {
            binding.tvListConsentError.setText(R.string.list_err_consent);
            binding.tvListConsentError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (!valid) return;

        String firstName = name.split(" ")[0];
        binding.tvListSentBody.setText(getString(R.string.list_sent_body, firstName, area, phone));
        binding.slotListAgain.removeAllViews();
        binding.slotListAgain.addView(UiKit.createButton(requireContext(),
                getString(R.string.list_sent_again), UiKit.ButtonStyle.OUTLINE, v -> resetForm()));
        binding.layoutListForm.setVisibility(View.GONE);
        binding.layoutListSent.setVisibility(View.VISIBLE);
    }

    private void resetForm() {
        binding.tilListName.setText("");
        binding.tilListPhone.setText("");
        binding.tilListEmail.setText("");
        binding.tilListArea.setText("");
        binding.tilListRent.setText("");
        binding.tilListNotes.setText("");
        binding.cbListConsent.setChecked(false);
        binding.tilListType.setText(getString(R.string.list_type_apartment));
        binding.tilListBeds.setText("3");
        binding.layoutListSent.setVisibility(View.GONE);
        binding.layoutListForm.setVisibility(View.VISIBLE);
    }

    // ----- Yield calculator (website YieldCalculator + computeYield) -----

    private void setupCalculator() {
        setupSlider(binding.yieldValue, R.string.yield_value, 390, VALUE_DEFAULT_STEPS,
                steps -> bdt(VALUE_MIN + steps * (double) VALUE_STEP));
        setupSlider(binding.yieldRent, R.string.yield_rent, 116, RENT_DEFAULT_STEPS,
                steps -> bdt(RENT_MIN + steps * (double) RENT_STEP));
        setupSlider(binding.yieldCosts, R.string.yield_costs, 50, 18, steps -> steps + "%");
        setupSlider(binding.yieldVacancy, R.string.yield_vacancy, 30, 6, steps -> steps + "%");
        updateYield();
    }

    private interface SliderFormat {
        String format(int steps);
    }

    private void setupSlider(@NonNull ItemYieldSliderBinding slider, @StringRes int labelRes,
                             int maxSteps, int defaultSteps, @NonNull SliderFormat format) {
        slider.tvSliderLabel.setText(labelRes);
        slider.seekSlider.setMax(maxSteps);
        slider.seekSlider.setProgress(defaultSteps);
        slider.tvSliderFigure.setText(format.format(defaultSteps));
        slider.seekSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                slider.tvSliderFigure.setText(format.format(progress));
                updateYield();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }

    private void updateYield() {
        if (binding == null) return;
        double price = VALUE_MIN + binding.yieldValue.seekSlider.getProgress() * (double) VALUE_STEP;
        double rent = RENT_MIN + binding.yieldRent.seekSlider.getProgress() * (double) RENT_STEP;
        double costsPct = binding.yieldCosts.seekSlider.getProgress();
        double vacancyPct = binding.yieldVacancy.seekSlider.getProgress();

        double gross = rent * 12;
        double effective = gross * (1 - vacancyPct / 100);
        double net = Math.max(0, effective * (1 - costsPct / 100));
        double grossYield = price > 0 ? gross / price * 100 : 0;
        double netYield = price > 0 ? net / price * 100 : 0;

        binding.tvYieldNet.setText(String.format(Locale.US, "%.1f%%", netYield));
        binding.tvYieldGross.setText(String.format(Locale.US, "%.1f%%", grossYield));
        binding.tvYieldMonthly.setText(bdt(net / 12));
    }

    /** Website format: ৳ with en-US thousands separators. */
    private static String bdt(double amount) {
        return "৳" + String.format(Locale.US, "%,d", Math.round(amount));
    }

    private static double parseRent(@NonNull String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
