package com.mojahid.to_let.ui.engagement;

import android.content.Context;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.EngagementRepository;
import com.mojahid.to_let.ui.common.CustomTextField;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.function.Consumer;

/** Small form dialogs: report a listing, write a review, save a search. */
public final class EngagementDialogs {

    private EngagementDialogs() {
    }

    private static EngagementRepository repository(@NonNull Context ctx) {
        return ((ToLetApplication) ctx.getApplicationContext()).getEngagementRepository();
    }

    private static CustomTextField field(
            @NonNull Context ctx, @NonNull LinearLayout form, int labelRes, boolean multiline) {
        CustomTextField field = new CustomTextField(ctx);
        field.setLabel(ctx.getString(labelRes));
        field.setInputType(InputType.TYPE_CLASS_TEXT | (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        if (multiline) field.setMultiline(3);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 8);
        form.addView(field, params);
        return field;
    }

    private static LinearLayout form(@NonNull Context ctx) {
        LinearLayout form = new LinearLayout(ctx);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(ctx, 20);
        form.setPadding(pad, pad / 2, pad, 0);
        return form;
    }

    /** Builds the dialog; submit runs on the positive button and keeps the dialog open until it dismisses. */
    private static AlertDialog dialog(
            @NonNull Context ctx, int titleRes, int submitRes, @NonNull LinearLayout form,
            @NonNull Consumer<AlertDialog> submit) {
        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(titleRes)
                .setView(form)
                .setPositiveButton(submitRes, null)
                .setNegativeButton(R.string.common_cancel_dialog, null)
                .create();
        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> submit.accept(dialog)));
        return dialog;
    }

    public static void showReport(@NonNull Context ctx, @NonNull String targetType, @NonNull String targetId) {
        LinearLayout form = form(ctx);
        CustomTextField reason = field(ctx, form, R.string.report_reason_label, false);
        CustomTextField details = field(ctx, form, R.string.report_details_label, true);
        dialog(ctx, R.string.report_title, R.string.report_submit, form, dialog -> {
            String reasonText = reason.getTrimmedText();
            if (reasonText.isEmpty() || reasonText.length() > 200) {
                reason.setErrorMessage(ctx.getString(R.string.report_reason_required));
                return;
            }
            String detailsText = details.getTrimmedText();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            repository(ctx).createReport(targetType, targetId, reasonText,
                    detailsText.isEmpty() ? null : detailsText, result -> {
                        if (result.isSuccess()) {
                            dialog.dismiss();
                            CustomToast.showSuccess(ctx, ctx.getString(R.string.report_done));
                        } else {
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                                CustomToast.showError(ctx, result.getMessage());
                            }
                        }
                    });
        }).show();
    }

    /** Reviews an ended rental. The booking must have status ENDED (the API answers RENTAL_NOT_ENDED otherwise). */
    public static void showReview(@NonNull Context ctx, @NonNull String bookingId, @Nullable Runnable onDone) {
        LinearLayout form = form(ctx);
        CustomTextField rating = field(ctx, form, R.string.reviews_write_rating_label, false);
        rating.setDropdownItems(new String[]{"1", "2", "3", "4", "5"});
        rating.setText("5");
        CustomTextField comment = field(ctx, form, R.string.reviews_write_comment_label, true);
        dialog(ctx, R.string.reviews_write_title, R.string.reviews_write_submit, form, dialog -> {
            String commentText = comment.getTrimmedText();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            repository(ctx).createReview(bookingId, Integer.parseInt(rating.getTrimmedText()),
                    commentText.isEmpty() ? null : commentText, result -> {
                        if (result.isSuccess()) {
                            dialog.dismiss();
                            CustomToast.showSuccess(ctx, ctx.getString(R.string.reviews_write_done));
                            if (onDone != null) onDone.run();
                        } else {
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                                CustomToast.showError(ctx, result.getMessage());
                            }
                        }
                    });
        }).show();
    }

    public static void showSaveSearch(
            @NonNull Context ctx, @NonNull SavedSearchDto.Criteria criteria) {
        LinearLayout form = form(ctx);
        CustomTextField name = field(ctx, form, R.string.search_save_name_label, false);
        dialog(ctx, R.string.search_save_title, R.string.search_save_action, form, dialog -> {
            String nameText = name.getTrimmedText();
            if (nameText.isEmpty() || nameText.length() > 80) {
                name.setErrorMessage(ctx.getString(R.string.search_save_name_required));
                return;
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            repository(ctx).createSavedSearch(nameText, criteria, result -> {
                if (result.isSuccess()) {
                    dialog.dismiss();
                    CustomToast.showSuccess(ctx, ctx.getString(R.string.search_save_done));
                } else {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        CustomToast.showError(ctx, result.getMessage());
                    }
                }
            });
        }).show();
    }
}
