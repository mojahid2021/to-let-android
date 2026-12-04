package com.mojahid.to_let.ui.engagement;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.PropertyReviewsDto;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Locale;

/** Public tenant reviews of a property, plus the "Report this listing" link for permitted users. */
public final class PropertyReviewsSection {

    private PropertyReviewsSection() {
    }

    public static void attach(@NonNull Fragment fragment, @NonNull LinearLayout container, @NonNull String propertyId) {
        ToLetApplication app = (ToLetApplication) fragment.requireActivity().getApplication();
        app.getEngagementRepository().propertyReviews(propertyId, result -> {
            if (!fragment.isAdded() || !result.isSuccess() || result.getData() == null) return;
            render(fragment.requireContext(), container, propertyId, result.getData(), app.getSessionManager());
        });
    }

    private static void render(
            @NonNull Context ctx,
            @NonNull LinearLayout container,
            @NonNull String propertyId,
            @NonNull PropertyReviewsDto data,
            @NonNull SessionManager session
    ) {
        container.removeAllViews();
        container.addView(text(ctx, R.style.ToLetTextHeading, ctx.getString(R.string.reviews_property_heading), 0));
        if (data.getCount() == 0 || data.getAverageRating() == null) {
            container.addView(text(ctx, R.style.ToLetTextCaption, ctx.getString(R.string.reviews_property_none), 6));
        } else {
            container.addView(text(ctx, R.style.ToLetTextCaption, ctx.getString(R.string.reviews_property_summary,
                    String.format(Locale.US, "%.1f", data.getAverageRating()), data.getCount()), 6));
            for (PropertyReviewsDto.Item item : data.getReviews()) {
                String head = "★ " + ctx.getString(R.string.reviews_stars, item.getRating())
                        + " · " + item.getReviewerName() + " · " + DateTimeUtils.formatDateShort(item.getCreatedAt());
                container.addView(text(ctx, R.style.ToLetTextSectionLabel, head, 12));
                if (item.getComment() != null && !item.getComment().isEmpty()) {
                    container.addView(text(ctx, R.style.ToLetTextBody, item.getComment(), 2));
                }
            }
        }
        if (session.hasToken() && session.hasPermission(PermissionConstants.REPORT_REPORT_CREATE)) {
            TextView report = text(ctx, R.style.ToLetTextLink, ctx.getString(R.string.report_action_listing), 16);
            report.setOnClickListener(v -> EngagementDialogs.showReport(ctx, "LISTING", propertyId));
            container.addView(report);
        }
        container.setVisibility(View.VISIBLE);
    }

    private static TextView text(Context ctx, int style, String value, int topDp) {
        TextView view = new TextView(ctx);
        TextViewCompat.setTextAppearance(view, style);
        view.setText(value);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, topDp);
        view.setLayoutParams(params);
        return view;
    }
}
