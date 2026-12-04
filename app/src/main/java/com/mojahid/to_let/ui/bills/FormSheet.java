package com.mojahid.to_let.ui.bills;

import android.app.Dialog;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import com.mojahid.to_let.ui.common.CustomTextField;
import android.app.DatePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Bottom sheet form for the bills screens: text, date and dropdown fields with inline errors. */
public final class FormSheet {

    private final Context ctx;
    private final Dialog dialog;
    private final LinearLayout body;
    private final TextView topError;
    private final Button submit;
    private final Map<String, CustomTextField> layouts = new HashMap<>();
    private final Map<String, EditText> inputs = new HashMap<>();
    private final Map<String, List<String>> labels = new HashMap<>();
    private final Map<String, List<String>> values = new HashMap<>();
    private Consumer<FormSheet> submitAction;

    public FormSheet(@NonNull Context ctx, @NonNull String title, @Nullable String subtitle) {
        this.ctx = ctx;
        dialog = new Dialog(ctx, R.style.ToLetBottomSheetDialog);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(ctx, 24);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundResource(R.drawable.bg_bottom_sheet);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        TextViewCompat.setTextAppearance(titleView, R.style.ToLetTextSectionLabel);
        root.addView(titleView);

        if (subtitle != null) {
            TextView subtitleView = new TextView(ctx);
            subtitleView.setText(subtitle);
            TextViewCompat.setTextAppearance(subtitleView, R.style.ToLetTextCaption);
            root.addView(subtitleView);
        }

        body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(body);

        topError = new TextView(ctx);
        TextViewCompat.setTextAppearance(topError, R.style.ToLetTextCaption);
        topError.setTextColor(ContextCompat.getColor(ctx, R.color.status_error));
        topError.setVisibility(View.GONE);
        root.addView(topError, matchWrap(ctx, 12));

        submit = UiKit.createButton(ctx, "", UiKit.ButtonStyle.PRIMARY, v -> {
            if (submitAction != null) submitAction.accept(this);
        });
        root.addView(submit, matchWrap(ctx, 16));

        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(root);
        dialog.setContentView(scroll);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    public FormSheet text(@NonNull String key, @NonNull String label, @Nullable String value,
                   @Nullable String helper, int inputType) {
        CustomTextField layout = new CustomTextField(ctx);
        layout.setLabel(label);
        layout.setHelperText(helper);
        layout.setInputType(inputType);
        if (value != null) layout.setText(value);
        body.addView(layout, matchWrap(ctx, 12));
        layouts.put(key, layout);
        inputs.put(key, layout.getEditText());
        return this;
    }

    public FormSheet date(@NonNull String key, @NonNull String label, @NonNull String value) {
        text(key, label, value, null, InputType.TYPE_NULL);
        EditText field = inputs.get(key);
        field.setFocusable(false);
        field.setOnClickListener(v -> pickDate(field));
        return this;
    }

    /** labelsList and valuesList run in parallel; a null value means "no filter". */
    public FormSheet dropdown(@NonNull String key, @NonNull String label,
                       @NonNull List<String> labelsList, @NonNull List<String> valuesList, int selected) {
        CustomTextField layout = new CustomTextField(ctx);
        layout.setLabel(label);
        layout.setDropdownItems(labelsList.toArray(new String[0]));
        if (selected >= 0 && selected < labelsList.size()) {
            layout.setText(labelsList.get(selected));
        }
        body.addView(layout, matchWrap(ctx, 12));
        layouts.put(key, layout);
        inputs.put(key, layout.getEditText());
        labels.put(key, labelsList);
        values.put(key, valuesList);
        return this;
    }

    /** Makes a text field act as a button (for example a photo picker): not editable, tap runs the action. */
    public FormSheet pick(@NonNull String key, @NonNull String label, @NonNull String value, @NonNull Runnable action) {
        text(key, label, value, null, InputType.TYPE_NULL);
        EditText field = inputs.get(key);
        field.setFocusable(false);
        field.setOnClickListener(v -> action.run());
        return this;
    }

    public void setText(@NonNull String key, @NonNull String value) {
        EditText field = inputs.get(key);
        if (field != null) field.setText(value);
    }

    public FormSheet submit(@NonNull String label, @NonNull Consumer<FormSheet> action) {
        submit.setText(label);
        submitAction = action;
        return this;
    }

    public String text(@NonNull String key) {
        EditText field = inputs.get(key);
        if (field == null || field.getText() == null) return "";
        return field.getText().toString().trim();
    }

    /** The value behind the selected dropdown label, or null when none is chosen. */
    @Nullable
    public String choice(@NonNull String key) {
        int index = labels.get(key).indexOf(text(key));
        return index >= 0 ? values.get(key).get(index) : null;
    }

    /** Shows an inline error under a field; a null or unknown key shows it at the top of the sheet. */
    public void error(@Nullable String key, @Nullable String message) {
        CustomTextField layout = key != null ? layouts.get(key) : null;
        if (layout != null) {
            layout.setErrorMessage(message);
            return;
        }
        topError.setText(message);
        topError.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    public void clearErrors() {
        for (CustomTextField layout : layouts.values()) layout.clearError();
        topError.setVisibility(View.GONE);
    }

    public void setBusy(boolean busy) {
        submit.setEnabled(!busy);
    }

    public void onDismissed(@NonNull Runnable action) {
        dialog.setOnDismissListener(d -> action.run());
    }

    public void show() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }

    private void pickDate(@NonNull EditText target) {
        Calendar calendar = Calendar.getInstance();
        String current = target.getText() != null ? target.getText().toString() : "";
        if (BillFormat.DATE.matcher(current).matches()) {
            String[] parts = current.split("-");
            calendar.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
        }
        new DatePickerDialog(ctx,
                (view, year, month, day) -> target.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private LinearLayout.LayoutParams matchWrap(Context ctx, int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, topDp);
        return params;
    }
}
