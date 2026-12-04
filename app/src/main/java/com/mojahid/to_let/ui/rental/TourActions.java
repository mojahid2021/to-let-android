package com.mojahid.to_let.ui.rental;

import android.content.Context;

import androidx.annotation.NonNull;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.util.DateTimeUtils;

/** Tour actions shared by the tenant and landlord visit lists. */
public final class TourActions {

    private TourActions() {
    }

    public static boolean canReschedule(@NonNull Context ctx, @NonNull TourDto tour) {
        String status = tour.getStatus() != null ? tour.getStatus().toUpperCase() : "";
        boolean open = "PENDING".equals(status) || "CONFIRMED".equals(status);
        return open && ((ToLetApplication) ctx.getApplicationContext()).getSessionManager()
                .hasPermission(PermissionConstants.TOUR_REQUEST_SCHEDULE_UPDATE);
    }

    /** Asks for a new time and moves the tour. A tenant's move goes back to PENDING, a landlord's is CONFIRMED. */
    public static void reschedule(@NonNull Context ctx, @NonNull TourDto tour, @NonNull Runnable onDone) {
        if (tour.getId() == null) return;
        DateTimePicker.pick(ctx, date -> {
            if (date.getTime() <= System.currentTimeMillis()) {
                CustomToast.showError(ctx, ctx.getString(R.string.tour_reschedule_past));
                return;
            }
            ((ToLetApplication) ctx.getApplicationContext()).getTourRepository()
                    .rescheduleTour(tour.getId(), DateTimeUtils.toIsoUtc(date), result -> {
                        if (result.isSuccess()) {
                            CustomToast.showSuccess(ctx, ctx.getString(R.string.tour_rescheduled));
                            onDone.run();
                        } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                            CustomToast.showError(ctx, result.getMessage());
                        }
                    });
        });
    }
}
