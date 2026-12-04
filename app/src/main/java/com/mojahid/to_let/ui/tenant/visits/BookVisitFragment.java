package com.mojahid.to_let.ui.tenant.visits;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.VisitSlotDto;
import com.mojahid.to_let.databinding.FragmentBookVisitBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.DateTimeUtils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookVisitFragment extends Fragment {

    private static final String ARG_PROPERTY = "arg_property";
    private static final String ARG_FLAT = "arg_flat";
    private static final int MAX_MONTHS_AHEAD = 12;

    private FragmentBookVisitBinding binding;
    private BookVisitViewModel viewModel;
    private AppNavigator navigator;
    private PropertyDto property;
    private FlatDto flat;

    private final Calendar today = Calendar.getInstance();
    private final Calendar displayedMonth = Calendar.getInstance();
    private final Calendar selectedDate = Calendar.getInstance();

    private int selectedHour24 = 11;
    private int selectedMinute = 0;

    public static BookVisitFragment newInstance(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        BookVisitFragment fragment = new BookVisitFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROPERTY, property);
        args.putSerializable(ARG_FLAT, flat);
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
            flat = (FlatDto) getArguments().getSerializable(ARG_FLAT);
        }
        initDefaultDateTime();
    }

    private void initDefaultDateTime() {
        stripTime(today);
        Calendar now = Calendar.getInstance();
        selectedDate.setTimeInMillis(today.getTimeInMillis());

        // Default to ~2 hours from now rounded up to 15 min if before 19:00, else tomorrow 11:00 AM
        if (now.get(Calendar.HOUR_OF_DAY) < 19) {
            Calendar initial = (Calendar) now.clone();
            initial.add(Calendar.HOUR_OF_DAY, 2);
            int minute = initial.get(Calendar.MINUTE);
            int rounded = ((minute + 14) / 15) * 15;
            if (rounded == 60) {
                initial.add(Calendar.HOUR_OF_DAY, 1);
                rounded = 0;
            }
            if (initial.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)) {
                selectedHour24 = initial.get(Calendar.HOUR_OF_DAY);
                selectedMinute = rounded;
            } else {
                selectedDate.add(Calendar.DAY_OF_MONTH, 1);
                selectedHour24 = 11;
                selectedMinute = 0;
            }
        } else {
            selectedDate.add(Calendar.DAY_OF_MONTH, 1);
            selectedHour24 = 11;
            selectedMinute = 0;
        }

        displayedMonth.setTimeInMillis(selectedDate.getTimeInMillis());
        displayedMonth.set(Calendar.DAY_OF_MONTH, 1);
        stripTime(displayedMonth);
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

        if (property != null && flat != null) {
            viewModel.checkActiveTour(property.getId(), flat.getId());
        }

        setupCalendar();
        setupCustomTimePickers();
        updateSummaryAndCta();

        binding.btnRequestVisit.setOnClickListener(v -> {
            if (property == null || flat == null) return;
            TourDto existing = viewModel.getExistingActiveTour().getValue();
            if (existing != null) {
                if (navigator != null) {
                    navigator.openTourRequests();
                }
                return;
            }
            Date chosen = buildSelectedDateTime();
            if (!isSelectionInFuture()) {
                binding.tvTimeValidationHint.setVisibility(View.VISIBLE);
                return;
            }
            viewModel.submitVisitRequest(
                    flat.getId(),
                    chosen,
                    binding.etNote.getText().toString()
            );
        });

        binding.btnPickSlot.setOnClickListener(v -> {
            if (flat == null) return;
            if (viewModel.getExistingActiveTour().getValue() != null) {
                if (navigator != null) navigator.openTourRequests();
                return;
            }
            viewModel.loadOpenSlots(flat.getId(), this::showSlotChooser);
        });

        observeViewModel();
    }

    private void showSlotChooser(@NonNull List<VisitSlotDto> slots) {
        if (binding == null) return;
        if (slots.isEmpty()) {
            CustomToast.showInfo(requireContext(), getString(R.string.slots_choose_none));
            return;
        }
        String[] labels = new String[slots.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = DateTimeUtils.formatDateTimeShort(slots.get(i).getStartsAt())
                    + " - " + DateTimeUtils.formatTimeOnly(slots.get(i).getEndsAt());
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.slots_choose_title)
                .setItems(labels, (d, which) -> viewModel.submitSlotRequest(
                        flat.getId(), slots.get(which), binding.etNote.getText().toString()))
                .setNegativeButton(R.string.common_cancel_dialog, null)
                .show();
    }

    private void setupCalendar() {
        binding.btnPrevMonth.setOnClickListener(v -> {
            if (!canGoPrevMonth()) return;
            displayedMonth.add(Calendar.MONTH, -1);
            renderCalendarMonth();
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            if (!canGoNextMonth()) return;
            displayedMonth.add(Calendar.MONTH, 1);
            renderCalendarMonth();
        });
        renderCalendarMonth();
    }

    private boolean canGoPrevMonth() {
        int dispYear = displayedMonth.get(Calendar.YEAR);
        int dispMonth = displayedMonth.get(Calendar.MONTH);
        int todayYear = today.get(Calendar.YEAR);
        int todayMonth = today.get(Calendar.MONTH);
        return dispYear > todayYear || (dispYear == todayYear && dispMonth > todayMonth);
    }

    private boolean canGoNextMonth() {
        Calendar limit = (Calendar) today.clone();
        limit.set(Calendar.DAY_OF_MONTH, 1);
        limit.add(Calendar.MONTH, MAX_MONTHS_AHEAD);
        return displayedMonth.before(limit);
    }

    private void renderCalendarMonth() {
        Context ctx = requireContext();
        binding.tvCalendarMonth.setText(
                new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayedMonth.getTime())
        );

        boolean canPrev = canGoPrevMonth();
        binding.btnPrevMonth.setEnabled(canPrev);
        binding.btnPrevMonth.setAlpha(canPrev ? 1f : 0.35f);

        boolean canNext = canGoNextMonth();
        binding.btnNextMonth.setEnabled(canNext);
        binding.btnNextMonth.setAlpha(canNext ? 1f : 0.35f);

        binding.layoutCalendarWeeks.removeAllViews();

        Calendar cursor = (Calendar) displayedMonth.clone();
        cursor.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = cursor.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        int daysInMonth = cursor.getActualMaximum(Calendar.DAY_OF_MONTH);
        int totalCells = firstDayOfWeek + daysInMonth;
        int rowCount = (totalCells + 6) / 7;

        int cellHeight = dp(42);
        int circleSize = dp(36);

        for (int row = 0; row < rowCount; row++) {
            LinearLayout weekRow = new LinearLayout(ctx);
            weekRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    cellHeight
            );
            rowLp.topMargin = dp(2);
            weekRow.setLayoutParams(rowLp);

            for (int col = 0; col < 7; col++) {
                int cellIndex = row * 7 + col;
                int dayNum = cellIndex - firstDayOfWeek + 1;

                FrameLayout cell = new FrameLayout(ctx);
                cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

                if (dayNum >= 1 && dayNum <= daysInMonth) {
                    Calendar cellDate = (Calendar) displayedMonth.clone();
                    cellDate.set(Calendar.DAY_OF_MONTH, dayNum);
                    stripTime(cellDate);

                    boolean isPast = cellDate.before(today);
                    boolean isToday = isSameDay(cellDate, today);
                    boolean isSelected = isSameDay(cellDate, selectedDate);

                    TextView tvDay = new TextView(ctx);
                    FrameLayout.LayoutParams tvLp = new FrameLayout.LayoutParams(circleSize, circleSize);
                    tvLp.gravity = Gravity.CENTER;
                    tvDay.setLayoutParams(tvLp);
                    tvDay.setGravity(Gravity.CENTER);
                    tvDay.setText(String.valueOf(dayNum));
                    tvDay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                    tvDay.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));

                    if (isSelected) {
                        tvDay.setBackgroundResource(R.drawable.bg_calendar_day_selected);
                        tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.text_on_ink));
                    } else if (isToday) {
                        tvDay.setBackgroundResource(R.drawable.bg_calendar_day_today);
                        tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
                    } else if (isPast) {
                        tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
                        tvDay.setAlpha(0.35f);
                    } else {
                        tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                    }

                    if (!isPast) {
                        cell.setClickable(true);
                        cell.setFocusable(true);
                        cell.setOnClickListener(v -> {
                            selectedDate.setTimeInMillis(cellDate.getTimeInMillis());
                            renderCalendarMonth();
                            updateSummaryAndCta();
                        });
                    }

                    cell.addView(tvDay);
                }

                weekRow.addView(cell);
            }

            binding.layoutCalendarWeeks.addView(weekRow);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupCustomTimePickers() {
        NumberPicker hourPicker = binding.pickerHour;
        NumberPicker minutePicker = binding.pickerMinute;
        NumberPicker amPmPicker = binding.pickerAmpm;

        hourPicker.setMinValue(1);
        hourPicker.setMaxValue(12);
        hourPicker.setWrapSelectorWheel(true);

        minutePicker.setMinValue(0);
        minutePicker.setMaxValue(59);
        minutePicker.setFormatter(value -> String.format(Locale.getDefault(), "%02d", value));
        minutePicker.setWrapSelectorWheel(true);

        amPmPicker.setMinValue(0);
        amPmPicker.setMaxValue(1);
        amPmPicker.setDisplayedValues(new String[]{"AM", "PM"});
        amPmPicker.setWrapSelectorWheel(false);

        styleNumberPicker(hourPicker);
        styleNumberPicker(minutePicker);
        styleNumberPicker(amPmPicker);

        // Sync initial values from selectedHour24 & selectedMinute
        int hour12 = selectedHour24 % 12;
        if (hour12 == 0) hour12 = 12;
        int amPm = selectedHour24 >= 12 ? 1 : 0;

        hourPicker.setValue(hour12);
        minutePicker.setValue(selectedMinute);
        amPmPicker.setValue(amPm);

        NumberPicker.OnValueChangeListener listener = (picker, oldVal, newVal) -> {
            int h12 = hourPicker.getValue();
            int m = minutePicker.getValue();
            boolean isPm = amPmPicker.getValue() == 1;
            int h24 = (h12 % 12) + (isPm ? 12 : 0);
            selectedHour24 = h24;
            selectedMinute = m;
            updateSummaryAndCta();
        };

        hourPicker.setOnValueChangedListener(listener);
        minutePicker.setOnValueChangedListener(listener);
        amPmPicker.setOnValueChangedListener(listener);

        View.OnTouchListener preventParentScroll = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        };
        hourPicker.setOnTouchListener(preventParentScroll);
        minutePicker.setOnTouchListener(preventParentScroll);
        amPmPicker.setOnTouchListener(preventParentScroll);
    }

    private void styleNumberPicker(@NonNull NumberPicker picker) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            picker.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            picker.setTextSize(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    20f,
                    getResources().getDisplayMetrics()
            ));
            picker.setSelectionDividerHeight(0);
        }
    }

    private boolean isSelectionInFuture() {
        return buildSelectedDateTime().getTime() > System.currentTimeMillis() + 60_000L;
    }

    @NonNull
    private Date buildSelectedDateTime() {
        Calendar cal = (Calendar) selectedDate.clone();
        cal.set(Calendar.HOUR_OF_DAY, selectedHour24);
        cal.set(Calendar.MINUTE, selectedMinute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private void updateSummaryAndCta() {
        Date dt = buildSelectedDateTime();
        binding.tvSelectedDatePill.setText(
                new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(dt)
        );
        binding.tvSelectedTimePill.setText(
                new SimpleDateFormat("h:mm a", Locale.getDefault()).format(dt)
        );

        TourDto existing = viewModel.getExistingActiveTour().getValue();
        if (existing != null) {
            binding.tvTimeValidationHint.setVisibility(View.GONE);
            binding.btnRequestVisit.setEnabled(true);
            binding.btnRequestVisit.setText("View existing visit");
            return;
        }

        boolean validFuture = isSelectionInFuture();
        binding.tvTimeValidationHint.setVisibility(validFuture ? View.GONE : View.VISIBLE);
        binding.btnRequestVisit.setEnabled(validFuture);

        String label = new SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault()).format(dt);
        binding.btnRequestVisit.setText("Request tour · " + label);
    }

    private void observeViewModel() {
        viewModel.getExistingActiveTour().observe(getViewLifecycleOwner(), existing -> {
            if (existing != null) {
                binding.alertBanner.showInfo(
                        "You already have an active visit request for this building on "
                                + DateTimeUtils.formatDateTimeShort(existing.getScheduledAt()) + "."
                );
            }
            updateSummaryAndCta();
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

    private static void stripTime(@NonNull Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private static boolean isSameDay(@NonNull Calendar a, @NonNull Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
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
