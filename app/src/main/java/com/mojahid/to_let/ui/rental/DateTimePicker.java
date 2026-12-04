package com.mojahid.to_let.ui.rental;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

/** Date dialog followed by a time dialog; the result is a local date-time. */
final class DateTimePicker {

    private DateTimePicker() {
    }

    static void pick(@NonNull Context ctx, @NonNull Consumer<Date> onPicked) {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(ctx, (view, year, month, day) ->
                new TimePickerDialog(ctx, (timeView, hour, minute) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.clear();
                    picked.set(year, month, day, hour, minute, 0);
                    onPicked.accept(picked.getTime());
                }, now.get(Calendar.HOUR_OF_DAY), 0, DateFormat.is24HourFormat(ctx)).show(),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }

    @NonNull
    static String label(@NonNull Date date) {
        return new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(date);
    }
}
