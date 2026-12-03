package com.mojahid.to_let.ui.tenant.visits;

import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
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
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.FragmentBookVisitBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.DateTimeUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookVisitFragment extends Fragment {

    private static final String ARG_PROPERTY = "arg_property";

    private FragmentBookVisitBinding binding;
    private BookVisitViewModel viewModel;
    private AppNavigator navigator;
    private PropertyDto property;

    private final List<Calendar> days = new ArrayList<>();
    private int selectedDayIndex = 1;
    private int selectedHour = 11;
    private int selectedMinute = 0;
    private boolean usingCustomTime = false;

    public static BookVisitFragment newInstance(@NonNull PropertyDto property) {
        BookVisitFragment fragment = new BookVisitFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROPERTY, property);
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
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentBookVisitBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BookVisitViewModel.class);

        String subtitle = property != null
                ? property.getTitle() + " · " + property.getAddress()
                : null;
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.book_visit_title),
                subtitle
        );

        if (property != null) {
            viewModel.checkActiveTour(property.getId());
        }

        buildRollingDays();
        setupSlotButtons();
        refreshTimeSlotUi();
        updateCtaLabel();

        binding.btnRequestVisit.setOnClickListener(v -> {
            if (property == null) return;
            TourDto existing = viewModel.getExistingActiveTour().getValue();
            if (existing != null) {
                if (navigator != null) {
                    navigator.openTourRequests();
                }
                return;
            }
            Date chosen = buildSelectedDateTime();
            viewModel.submitVisitRequest(
                    property.getId(),
                    chosen,
                    binding.etNote.getText().toString()
            );
        });

        observeViewModel();
    }

    private void buildRollingDays() {
        days.clear();
        binding.layoutDays.removeAllViews();

        Calendar now = Calendar.getInstance();
        // Start from today if before 16:00, else start from tomorrow
        int startOffset = now.get(Calendar.HOUR_OF_DAY) >= 16 ? 1 : 0;
        selectedDayIndex = startOffset == 0 ? 1 : 0;

        for (int i = 0; i < 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, startOffset + i);
            day.set(Calendar.HOUR_OF_DAY, 0);
            day.set(Calendar.MINUTE, 0);
            day.set(Calendar.SECOND, 0);
            day.set(Calendar.MILLISECOND, 0);
            days.add(day);

            final int index = i;
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(64), dp(74));
            lp.setMarginEnd(dp(8));
            card.setLayoutParams(lp);
            card.setClickable(true);
            card.setFocusable(true);

            TextView tvDow = new TextView(requireContext());
            tvDow.setText(DateTimeUtils.getDayOfWeekShort(day.getTime()));
            tvDow.setTextSize(12f);
            tvDow.setTypeface(tvDow.getTypeface(), android.graphics.Typeface.BOLD);
            tvDow.setGravity(Gravity.CENTER);

            TextView tvNum = new TextView(requireContext());
            tvNum.setText(DateTimeUtils.getDayNumber(day.getTime()));
            tvNum.setTextSize(20f);
            tvNum.setTypeface(tvNum.getTypeface(), android.graphics.Typeface.BOLD);
            tvNum.setGravity(Gravity.CENTER);

            card.addView(tvDow);
            card.addView(tvNum);
            card.setOnClickListener(v -> {
                selectedDayIndex = index;
                ensureValidTimeForSelectedDay();
                refreshDaySelectionUi();
                refreshTimeSlotUi();
                updateCtaLabel();
            });
            binding.layoutDays.addView(card);
        }
        refreshDaySelectionUi();
    }

    private void refreshDaySelectionUi() {
        for (int i = 0; i < binding.layoutDays.getChildCount(); i++) {
            LinearLayout card = (LinearLayout) binding.layoutDays.getChildAt(i);
            boolean selected = i == selectedDayIndex;
            card.setBackgroundResource(selected ? R.drawable.bg_date_box_selected : R.drawable.bg_date_box_normal);
            TextView tvDow = (TextView) card.getChildAt(0);
            TextView tvNum = (TextView) card.getChildAt(1);
            tvDow.setTextColor(ContextCompat.getColor(
                    requireContext(),
                    selected ? R.color.brand_primary_soft : R.color.text_secondary
            ));
            tvNum.setTextColor(ContextCompat.getColor(
                    requireContext(),
                    selected ? R.color.white : R.color.text_primary
            ));
        }
    }

    private void setupSlotButtons() {
        binding.slot1000.setOnClickListener(v -> selectSlot(10, 0));
        binding.slot1100.setOnClickListener(v -> selectSlot(11, 0));
        binding.slot1200.setOnClickListener(v -> selectSlot(12, 0));
        binding.slot1500.setOnClickListener(v -> selectSlot(15, 0));
        binding.slot1630.setOnClickListener(v -> selectSlot(16, 30));

        View.OnClickListener openPicker = v -> {
            TimePickerDialog dialog = new TimePickerDialog(
                    requireContext(),
                    (picker, hourOfDay, minute) -> {
                        selectedHour = hourOfDay;
                        selectedMinute = minute;
                        usingCustomTime = true;
                        refreshTimeSlotUi();
                        updateCtaLabel();
                    },
                    selectedHour,
                    selectedMinute,
                    false
            );
            dialog.show();
        };
        binding.btnCustomTime.setOnClickListener(openPicker);
        binding.slotCustomDisplay.setOnClickListener(openPicker);
    }

    private void selectSlot(int hour, int minute) {
        if (!isSlotFuture(hour, minute)) return;
        selectedHour = hour;
        selectedMinute = minute;
        usingCustomTime = false;
        refreshTimeSlotUi();
        updateCtaLabel();
    }

    private void ensureValidTimeForSelectedDay() {
        if (isSlotFuture(selectedHour, selectedMinute)) {
            return;
        }
        int[][] presets = {{10, 0}, {11, 0}, {12, 0}, {15, 0}, {16, 30}};
        for (int[] p : presets) {
            if (isSlotFuture(p[0], p[1])) {
                selectedHour = p[0];
                selectedMinute = p[1];
                usingCustomTime = false;
                return;
            }
        }
    }

    private boolean isSlotFuture(int hour, int minute) {
        if (selectedDayIndex < 0 || selectedDayIndex >= days.size()) return false;
        Calendar cal = (Calendar) days.get(selectedDayIndex).clone();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        return cal.getTimeInMillis() > System.currentTimeMillis() + 60_000L;
    }

    private void refreshTimeSlotUi() {
        applySlotStyle(binding.slot1000, !usingCustomTime && selectedHour == 10 && selectedMinute == 0, isSlotFuture(10, 0));
        applySlotStyle(binding.slot1100, !usingCustomTime && selectedHour == 11 && selectedMinute == 0, isSlotFuture(11, 0));
        applySlotStyle(binding.slot1200, !usingCustomTime && selectedHour == 12 && selectedMinute == 0, isSlotFuture(12, 0));
        applySlotStyle(binding.slot1500, !usingCustomTime && selectedHour == 15 && selectedMinute == 0, isSlotFuture(15, 0));
        applySlotStyle(binding.slot1630, !usingCustomTime && selectedHour == 16 && selectedMinute == 30, isSlotFuture(16, 30));

        if (usingCustomTime) {
            binding.slotCustomDisplay.setText(formatTime(selectedHour, selectedMinute));
            applySlotStyle(binding.slotCustomDisplay, true, true);
        } else {
            binding.slotCustomDisplay.setText("Other time");
            applySlotStyle(binding.slotCustomDisplay, false, true);
        }
    }

    private void applySlotStyle(@NonNull TextView view, boolean selected, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.45f);
        view.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        view.setTextColor(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.navy_primary : R.color.text_primary
        ));
    }

    @NonNull
    private Date buildSelectedDateTime() {
        Calendar cal = (Calendar) days.get(selectedDayIndex).clone();
        cal.set(Calendar.HOUR_OF_DAY, selectedHour);
        cal.set(Calendar.MINUTE, selectedMinute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    @NonNull
    private String formatTime(int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(c.getTime());
    }

    private void updateCtaLabel() {
        TourDto existing = viewModel.getExistingActiveTour().getValue();
        if (existing != null) {
            binding.btnRequestVisit.setText("View existing visit");
            return;
        }
        Date dt = buildSelectedDateTime();
        String label = new SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault()).format(dt);
        binding.btnRequestVisit.setText("Request visit · " + label);
    }

    private void observeViewModel() {
        viewModel.getExistingActiveTour().observe(getViewLifecycleOwner(), existing -> {
            if (existing != null) {
                binding.alertBanner.showInfo(
                        "You already have an active visit request for this building on "
                                + DateTimeUtils.formatDateTimeShort(existing.getScheduledAt()) + "."
                );
            }
            updateCtaLabel();
        });

        viewModel.getSubmitting().observe(getViewLifecycleOwner(), loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            binding.btnRequestVisit.setLoading(busy);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });

        viewModel.getBookingSuccess().observe(getViewLifecycleOwner(), event -> {
            TourDto created = event.getContentIfNotHandled();
            if (created != null) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.visit_requested_title),
                        getString(R.string.visit_requested_body)
                );
                if (navigator != null) {
                    navigator.openTourRequests();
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
