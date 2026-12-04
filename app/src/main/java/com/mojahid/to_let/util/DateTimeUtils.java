package com.mojahid.to_let.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class DateTimeUtils {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private DateTimeUtils() {
    }

    @Nullable
    public static Date parseIsoUtc(@Nullable String iso) {
        if (iso == null || iso.trim().isEmpty()) {
            return null;
        }
        String trimmed = iso.trim();
        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                "yyyy-MM-dd'T'HH:mm:ssX"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setTimeZone(UTC);
                return sdf.parse(trimmed);
            } catch (ParseException ignored) {
            }
        }
        return null;
    }

    @NonNull
    public static String toIsoUtc(@NonNull Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        sdf.setTimeZone(UTC);
        return sdf.format(date);
    }

    public static boolean isFuture(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        return d != null && d.getTime() > System.currentTimeMillis();
    }

    public static boolean isPastOrNow(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        return d != null && d.getTime() <= System.currentTimeMillis();
    }

    public static boolean isWithinNextDays(@Nullable String iso, int days) {
        Date d = parseIsoUtc(iso);
        if (d == null) return false;
        long now = System.currentTimeMillis();
        long limit = now + days * 24L * 60L * 60L * 1000L;
        return d.getTime() >= now && d.getTime() <= limit;
    }

    @NonNull
    public static String formatDateTimeShort(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return iso != null ? iso : "-";
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault());
        return sdf.format(d);
    }

    @NonNull
    public static String formatDateShort(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return iso != null ? iso : "-";
        SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
        return sdf.format(d);
    }

    @NonNull
    public static String formatDayGroupHeader(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault());
        return sdf.format(d);
    }

    @NonNull
    public static String formatTimeOnly(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        return sdf.format(d);
    }

    @NonNull
    public static String formatRelativeTime(@Nullable String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return "";
        long diffMs = System.currentTimeMillis() - d.getTime();
        if (diffMs < 0) return formatDateTimeShort(iso);
        long mins = diffMs / 60_000L;
        if (mins < 1) return "Just now";
        if (mins < 60) return mins + "m ago";
        long hours = mins / 60;
        if (hours < 24) return hours + "h ago";
        long days = hours / 24;
        if (days == 1) return "Yesterday";
        if (days < 7) return days + "d ago";
        return formatDateShort(iso);
    }

    @NonNull
    public static String getDayOfWeekShort(@NonNull Date date) {
        return new SimpleDateFormat("EEE", Locale.getDefault()).format(date);
    }

    @NonNull
    public static String getDayNumber(@NonNull Date date) {
        return new SimpleDateFormat("d", Locale.getDefault()).format(date);
    }

    @NonNull
    public static String getMonthShort(@NonNull Date date) {
        return new SimpleDateFormat("MMM", Locale.getDefault()).format(date);
    }

    @NonNull
    public static Date combineLocalDateAndTime(int year, int monthZeroBased, int dayOfMonth, int hourOfDay, int minute) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, monthZeroBased);
        cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
        cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    @NonNull
    public static String formatCurrencyBdt(double amount) {
        long rounded = Math.round(amount);
        return String.format(Locale.US, "৳ %,d", rounded);
    }

    @NonNull
    public static String formatCurrency(double amount, @Nullable String currency) {
        if (currency == null || currency.trim().isEmpty() || "BDT".equalsIgnoreCase(currency.trim())) {
            return formatCurrencyBdt(amount);
        }
        long rounded = Math.round(amount);
        String code = currency.trim().toUpperCase(Locale.US);
        switch (code) {
            case "USD":
                return String.format(Locale.US, "$ %,d", rounded);
            case "EUR":
                return String.format(Locale.US, "€ %,d", rounded);
            case "GBP":
                return String.format(Locale.US, "£ %,d", rounded);
            default:
                return String.format(Locale.US, "%s %,d", code, rounded);
        }
    }
}
