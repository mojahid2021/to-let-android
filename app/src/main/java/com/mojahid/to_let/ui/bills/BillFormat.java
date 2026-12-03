package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.ui.common.UiKit;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

/** Bill rules shared by the list, the forms and the summary (mirrors website bills page helpers). */
final class BillFormat {

    static final Pattern MONTH = Pattern.compile("\\d{4}-(0[1-9]|1[0-2])");
    static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private BillFormat() {
    }

    static String currentBillingMonth() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    /** Website default: the 7th of the billing month. */
    static String defaultDueDate(String month) {
        return month + "-07";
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

    /** Pill badge: mint when paid, tinted while partly paid, struck through when void, outlined when unpaid. */
    static void applyStatusStyle(@NonNull TextView badge, @Nullable String status) {
        Context ctx = badge.getContext();
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(UiKit.dp(ctx, 999));
        int text = R.color.text_primary;
        if ("PAID".equals(status)) {
            pill.setColor(ContextCompat.getColor(ctx, R.color.cta_mint));
        } else if ("PARTIALLY_PAID".equals(status)) {
            pill.setColor(ContextCompat.getColor(ctx, R.color.bg_surface_subtle));
            text = R.color.brand_primary;
        } else if ("VOID".equals(status)) {
            pill.setColor(ContextCompat.getColor(ctx, R.color.bg_surface_subtle));
            text = R.color.text_muted;
        } else {
            pill.setColor(ContextCompat.getColor(ctx, R.color.bg_surface));
            pill.setStroke(UiKit.dp(ctx, 1), ContextCompat.getColor(ctx, R.color.border_default));
        }
        badge.setBackground(pill);
        badge.setTextColor(ContextCompat.getColor(ctx, text));
        if ("VOID".equals(status)) {
            badge.setPaintFlags(badge.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            badge.setPaintFlags(badge.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }
}
