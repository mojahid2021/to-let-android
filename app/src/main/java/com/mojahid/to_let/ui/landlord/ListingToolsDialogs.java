package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.widget.TextViewCompat;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.ManagerDto;
import com.mojahid.to_let.data.remote.dto.RentChangeDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.ui.common.CustomTextField;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.List;

/** Landlord dialogs: a flat's rent history and a building's managers. */
final class ListingToolsDialogs {

    private ListingToolsDialogs() {
    }

    private static LinearLayout column(@NonNull Context ctx) {
        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(ctx, 20);
        column.setPadding(pad, pad / 2, pad, 0);
        return column;
    }

    private static TextView line(@NonNull Context ctx, int style, @NonNull String text) {
        TextView view = new TextView(ctx);
        TextViewCompat.setTextAppearance(view, style);
        view.setText(text);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 8);
        view.setLayoutParams(params);
        return view;
    }

    static void showRentHistory(@NonNull Context ctx, @NonNull String propertyId, @NonNull String flatId) {
        PropertyRepository repo = ((ToLetApplication) ctx.getApplicationContext()).getPropertyRepository();
        LinearLayout body = column(ctx);
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(body);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.rent_history_action)
                .setView(scroll)
                .setPositiveButton(R.string.managers_close, null)
                .show();
        repo.getRentHistory(propertyId, flatId, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    body.addView(line(ctx, R.style.ToLetTextCaption, result.getMessage()));
                }
                return;
            }
            if (result.getData().isEmpty()) {
                body.addView(line(ctx, R.style.ToLetTextCaption, ctx.getString(R.string.rent_history_empty)));
            }
            for (RentChangeDto change : result.getData()) {
                body.addView(line(ctx, R.style.ToLetTextBody, ctx.getString(R.string.rent_history_line,
                        DateTimeUtils.formatCurrencyBdt(change.getOldRent()),
                        DateTimeUtils.formatCurrencyBdt(change.getNewRent()),
                        DateTimeUtils.formatDateShort(change.getCreatedAt()))));
            }
        });
    }

    static void showManagers(@NonNull Context ctx, @NonNull String propertyId) {
        ToLetApplication app = (ToLetApplication) ctx.getApplicationContext();
        LinearLayout body = column(ctx);
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(body);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.managers_title)
                .setView(scroll)
                .setPositiveButton(R.string.managers_close, null)
                .show();
        renderManagers(ctx, body, propertyId, app.getPropertyRepository(), app.getSessionManager());
    }

    private static void renderManagers(
            @NonNull Context ctx,
            @NonNull LinearLayout body,
            @NonNull String propertyId,
            @NonNull PropertyRepository repo,
            @NonNull SessionManager session
    ) {
        body.removeAllViews();
        if (session.hasPermission(PermissionConstants.PROPERTY_MANAGER_CREATE)) {
            CustomTextField email = new CustomTextField(ctx);
            email.setLabel(ctx.getString(R.string.managers_email_label));
            email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            body.addView(email);
            body.addView(UiKit.createButton(ctx, ctx.getString(R.string.managers_add), UiKit.ButtonStyle.PRIMARY, v -> {
                String value = email.getTrimmedText();
                if (value.isEmpty()) return;
                repo.addManager(propertyId, value, result -> {
                    if (result.isSuccess()) {
                        renderManagers(ctx, body, propertyId, repo, session);
                    } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        email.setErrorMessage(result.getMessage());
                    }
                });
            }));
        }
        if (!session.hasPermission(PermissionConstants.PROPERTY_MANAGER_VIEW)) return;
        repo.getManagers(propertyId, result -> {
            if (!result.isSuccess() || result.getData() == null) {
                if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    body.addView(line(ctx, R.style.ToLetTextCaption, result.getMessage()));
                }
                return;
            }
            List<ManagerDto> managers = result.getData();
            if (managers.isEmpty()) {
                body.addView(line(ctx, R.style.ToLetTextCaption, ctx.getString(R.string.managers_empty)));
            }
            for (ManagerDto manager : managers) {
                body.addView(line(ctx, R.style.ToLetTextSectionLabel, String.valueOf(manager.getDisplayName())));
                String userId = manager.getUserId();
                if (userId != null && session.hasPermission(PermissionConstants.PROPERTY_MANAGER_DELETE)) {
                    TextView remove = line(ctx, R.style.ToLetTextLink, ctx.getString(R.string.managers_remove));
                    remove.setOnClickListener(v -> repo.removeManager(propertyId, userId, res -> {
                        if (res.isSuccess()) {
                            renderManagers(ctx, body, propertyId, repo, session);
                        } else if (res.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                            CustomToast.showError(ctx, res.getMessage());
                        }
                    }));
                    body.addView(remove);
                }
            }
        });
    }
}
