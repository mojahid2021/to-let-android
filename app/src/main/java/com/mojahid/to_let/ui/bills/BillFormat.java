package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.graphics.Paint;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BillDto;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

/** Bill rules shared by the list, forms, and summary (mirrors website bills page helpers). */
final class BillFormat {

    static final Pattern MONTH = Pattern.compile("\\d{4}-(0[1-9]|1[0-2])");
    static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private BillFormat() {
    }

    static String currentBillingMonth() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** Website default: the 7th of the billing month. */
    static String defaultDueDate(String month) {
        return month + "-07";
    }

    /** Formats YYYY-MM as "Dec 2026" for display. */
    @NonNull
    static String formatMonthDisplay(@Nullable String month) {
        if (month == null || !MONTH.matcher(month).matches()) {
            return month != null ? month : "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM", Locale.US);
            Date d = in.parse(month);
            if (d != null) {
                return new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(d);
            }
        } catch (ParseException ignored) {
        }
        return month;
    }

    /** Shifts YYYY-MM by delta months; falls back to current month when null/invalid. */
    @NonNull
    static String shiftMonth(@Nullable String month, int deltaMonths) {
        String base = (month != null && MONTH.matcher(month).matches()) ? month : currentBillingMonth();
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM", Locale.US);
            Date d = fmt.parse(base);
            if (d != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(d);
                cal.add(Calendar.MONTH, deltaMonths);
                return fmt.format(cal.getTime());
            }
        } catch (ParseException ignored) {
        }
        return currentBillingMonth();
    }

    /** First ten characters of an ISO timestamp, which is the calendar date in UTC. */
    static String datePart(@Nullable String iso) {
        if (iso == null) return "";
        return iso.length() >= 10 ? iso.substring(0, 10) : iso;
    }

    static boolean isOpen(@NonNull BillDto bill) {
        return "UNPAID".equals(bill.getStatus()) || "PARTIALLY_PAID".equals(bill.getStatus());
    }

    static boolean isOverdue(@NonNull BillDto bill) {
        if (!isOpen(bill)) return false;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return datePart(bill.getDueDate()).compareTo(format.format(new Date())) < 0;
    }

    @DrawableRes
    static int kindIcon(@Nullable String kind) {
        if ("RENT".equals(kind)) {
            return R.drawable.ic_home_filled;
        }
        if ("SERVICE_CHARGE".equals(kind)) {
            return R.drawable.ic_settings;
        }
        return R.drawable.ic_document_check;
    }

    static String kindLabel(@NonNull Context ctx, @Nullable String kind) {
        if (kind == null) return "";
        switch (kind) {
            case "RENT": return ctx.getString(R.string.bills_kind_rent);
            case "ELECTRICITY": return ctx.getString(R.string.bills_kind_electricity);
            case "GAS": return ctx.getString(R.string.bills_kind_gas);
            case "WATER": return ctx.getString(R.string.bills_kind_water);
            case "SERVICE_CHARGE": return ctx.getString(R.string.bills_kind_service);
            case "INTERNET": return ctx.getString(R.string.bills_kind_internet);
            default: return ctx.getString(R.string.bills_kind_other);
        }
    }

    static String statusLabel(@NonNull Context ctx, @Nullable String status) {
        if (status == null) return "";
        switch (status) {
            case "UNPAID": return ctx.getString(R.string.bills_status_unpaid);
            case "PARTIALLY_PAID": return ctx.getString(R.string.bills_status_partial);
            case "PAID": return ctx.getString(R.string.bills_status_paid);
            default: return ctx.getString(R.string.bills_status_void);
        }
    }

    static String methodLabel(@NonNull Context ctx, @Nullable String method) {
        if (method == null) return "";
        switch (method) {
            case "CASH": return ctx.getString(R.string.bills_method_cash);
            case "BANK_TRANSFER": return ctx.getString(R.string.bills_method_bank);
            case "MOBILE_WALLET": return ctx.getString(R.string.bills_method_wallet);
            default: return ctx.getString(R.string.bills_method_other);
        }
    }

    /** Semantic pill badge consistent with DayNight tokens. */
    static void applyStatusStyle(@NonNull TextView badge, @Nullable String status, boolean overdue) {
        Context ctx = badge.getContext();
        int bgRes;
        int textColorRes;
        if ("PAID".equals(status)) {
            bgRes = R.drawable.bg_pill_mint;
            textColorRes = R.color.status_success_dark;
        } else if ("PARTIALLY_PAID".equals(status)) {
            bgRes = R.drawable.bg_pill_amber;
            textColorRes = R.color.status_warning_dark;
        } else if ("VOID".equals(status)) {
            bgRes = R.drawable.bg_pill_grey;
            textColorRes = R.color.text_muted;
        } else if (overdue) {
            bgRes = R.drawable.bg_pill_red;
            textColorRes = R.color.status_error_dark;
        } else {
            bgRes = R.drawable.bg_pill_blue;
            textColorRes = R.color.status_info;
        }
        badge.setBackgroundResource(bgRes);
        badge.setTextColor(ContextCompat.getColor(ctx, textColorRes));
        if ("VOID".equals(status)) {
            badge.setPaintFlags(badge.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            badge.setPaintFlags(badge.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }
}
