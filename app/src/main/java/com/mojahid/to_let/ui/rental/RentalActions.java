package com.mojahid.to_let.ui.rental;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.engagement.EngagementDialogs;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Locale;
import java.util.function.Consumer;

/** Rows for one rental (booking row): sign lease, renew, end, inspections, documents, review. Each is gated on its permission. */
public final class RentalActions {

    private RentalActions() {
    }

    /** Appends the actions the user may take on this row and shows the container. The caller clears it first. */
    public static void render(
            @NonNull Context ctx,
            @NonNull LinearLayout container,
            @NonNull BookingDto booking,
            boolean landlord,
            @NonNull Consumer<BookingDto> onUpdated
    ) {
        ToLetApplication app = (ToLetApplication) ctx.getApplicationContext();
        SessionManager session = app.getSessionManager();
        BookingRepository bookings = app.getBookingRepository();
        AppNavigator navigator = ctx instanceof AppNavigator ? (AppNavigator) ctx : null;
        String id = booking.getId();
        String status = booking.getStatus() != null ? booking.getStatus().toUpperCase(Locale.US) : "";
        boolean approved = "APPROVED".equals(status);
        boolean ended = "ENDED".equals(status);
        if (id == null || !(approved || ended)) return;

        if (approved && !landlord && session.hasPermission(PermissionConstants.BOOKING_AGREEMENT_SIGN)) {
            if (booking.getAgreementSignedAt() != null) {
                add(container, UiKit.createRow(ctx, R.drawable.ic_document_check,
                        ctx.getString(R.string.rental_lease_signed,
                                DateTimeUtils.formatDateShort(booking.getAgreementSignedAt())), null, v -> { }));
            } else {
                add(container, UiKit.createRow(ctx, R.drawable.ic_document_check,
                        ctx.getString(R.string.rental_sign_lease), ctx.getString(R.string.rental_sign_lease_sub),
                        v -> bookings.signAgreement(id, result -> {
                            if (result.isSuccess() && result.getData() != null) {
                                CustomToast.showSuccess(ctx, ctx.getString(R.string.rental_sign_done));
                                onUpdated.accept(result.getData());
                            } else {
                                fail(ctx, result);
                            }
                        })));
            }
        }
        if (approved && landlord && session.hasPermission(PermissionConstants.BOOKING_RENTAL_RENEWAL_CREATE)) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_refresh,
                    ctx.getString(R.string.rental_renew), ctx.getString(R.string.rental_renew_sub),
                    v -> showRenewSheet(ctx, bookings, booking, onUpdated)));
        }
        if (approved && landlord && session.hasPermission(PermissionConstants.BOOKING_APPLICATION_STATUS_UPDATE)) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_logout,
                    ctx.getString(R.string.rental_end), ctx.getString(R.string.rental_end_sub),
                    v -> new AlertDialog.Builder(ctx)
                            .setMessage(R.string.rental_end_confirm)
                            .setPositiveButton(R.string.rental_end, (d, w) ->
                                    bookings.updateBookingStatus(id, "ENDED", result -> {
                                        if (result.isSuccess() && result.getData() != null) {
                                            BookingDto ended1 = result.getData();
                                            Double owed = ended1.getOutstandingAmount();
                                            CustomToast.showSuccess(ctx, owed != null && owed > 0
                                                    ? ctx.getString(R.string.rental_end_outstanding,
                                                    DateTimeUtils.formatCurrencyBdt(owed),
                                                    ended1.getCurrency() != null ? ended1.getCurrency() : "")
                                                    : ctx.getString(R.string.rental_end_done));
                                            onUpdated.accept(ended1);
                                        } else {
                                            fail(ctx, result);
                                        }
                                    }))
                            .setNegativeButton(R.string.common_cancel_dialog, null)
                            .show()));
        }
        if (ended && booking.getOutstandingAmount() != null && booking.getOutstandingAmount() > 0) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_info_circle,
                    ctx.getString(R.string.rental_end_outstanding,
                            DateTimeUtils.formatCurrencyBdt(booking.getOutstandingAmount()),
                            booking.getCurrency() != null ? booking.getCurrency() : ""), null, v -> { }));
        }
        if (session.hasPermission(PermissionConstants.INSPECTION_REPORT_VIEW)) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_shield_check,
                    ctx.getString(R.string.rental_inspections), ctx.getString(R.string.rental_inspections_sub),
                    v -> {
                        if (navigator != null) navigator.openInspections(id, landlord);
                    }));
        }
        if (session.hasPermission(PermissionConstants.DOCUMENT_DOCUMENT_VIEW)) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_document,
                    ctx.getString(R.string.rental_documents), ctx.getString(R.string.rental_documents_sub),
                    v -> {
                        if (navigator != null) navigator.openDocuments(null, id);
                    }));
        }
        if (ended && session.hasPermission(PermissionConstants.REVIEW_REVIEW_CREATE)) {
            add(container, UiKit.createRow(ctx, R.drawable.ic_heart_outline,
                    ctx.getString(R.string.rental_write_review), ctx.getString(R.string.rental_write_review_sub),
                    v -> EngagementDialogs.showReview(ctx, id, null)));
        }
        if (container.getChildCount() > 0) container.setVisibility(View.VISIBLE);
    }

    private static void showRenewSheet(
            @NonNull Context ctx,
            @NonNull BookingRepository bookings,
            @NonNull BookingDto booking,
            @NonNull Consumer<BookingDto> onUpdated
    ) {
        FormSheet sheet = new FormSheet(ctx, ctx.getString(R.string.rental_renew), null);
        sheet.date("end", ctx.getString(R.string.rental_renew_end_label), "");
        sheet.submit(ctx.getString(R.string.rental_renew_submit), s -> {
            s.clearErrors();
            String end = s.text("end");
            if (!end.matches("\\d{4}-\\d{2}-\\d{2}")) {
                s.error("end", ctx.getString(R.string.rental_date_invalid));
                return;
            }
            s.setBusy(true);
            bookings.renewBooking(booking.getId(), end + "T00:00:00.000Z", result -> {
                s.setBusy(false);
                if (result.isSuccess() && result.getData() != null) {
                    s.dismiss();
                    CustomToast.showSuccess(ctx, ctx.getString(R.string.rental_renewed));
                    onUpdated.accept(result.getData());
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    s.error(null, result.getMessage());
                }
            });
        });
        sheet.show();
    }

    private static void fail(@NonNull Context ctx, @NonNull ApiResult<?> result) {
        if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
            CustomToast.showError(ctx, result.getMessage());
        }
    }

    private static void add(@NonNull LinearLayout container, @NonNull View row) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = UiKit.dp(container.getContext(), 8);
        container.addView(row, params);
    }
}
