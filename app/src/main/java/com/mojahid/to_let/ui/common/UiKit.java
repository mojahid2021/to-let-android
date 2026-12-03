package com.mojahid.to_let.ui.common;

import android.widget.Button;
import androidx.appcompat.widget.AppCompatButton;
import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;


import com.mojahid.to_let.R;

/** Shared pieces of the website look: press feel, tappable tiles and rows. */
public final class UiKit {

    private UiKit() {
    }

    /** Web press feel: the control shrinks to 0.96 while it is held. Clicks still fire. */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressScale(@NonNull View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(120).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    public static int dp(@NonNull Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Tappable white row: icon disc, title, optional subtitle and a chevron. */
    @NonNull
    public static View createRow(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull CharSequence title,
            @Nullable CharSequence subtitle,
            @NonNull View.OnClickListener onClick
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_tile);
        row.setClickable(true);
        row.setFocusable(true);
        row.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12));
        row.setOnClickListener(onClick);
        attachPressScale(row);

        row.addView(iconDisc(context, iconRes, 40, 20));

        LinearLayout text = new LinearLayout(context);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(dp(context, 12));
        text.setLayoutParams(textParams);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        TextViewCompat.setTextAppearance(titleView, R.style.ToLetTextSectionLabel);
        text.addView(titleView);

        if (subtitle != null && subtitle.length() > 0) {
            TextView subtitleView = new TextView(context);
            subtitleView.setText(subtitle);
            TextViewCompat.setTextAppearance(subtitleView, R.style.ToLetTextCaption);
            text.addView(subtitleView);
        }
        row.addView(text);

        ImageView chevron = new ImageView(context);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setImageTintList(ContextCompat.getColorStateList(context, R.color.text_secondary));
        chevron.setContentDescription(null);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(context, 20), dp(context, 20)));

        return row;
    }

    /** White tile with a big figure and a label, used in the dashboard grid. */
    @NonNull
    public static LinearLayout createTile(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull CharSequence label,
            @NonNull CharSequence figure,
            @NonNull View.OnClickListener onClick
    ) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackgroundResource(R.drawable.bg_tile);
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14));
        tile.setOnClickListener(onClick);
        attachPressScale(tile);

        tile.addView(iconDisc(context, iconRes, 36, 18));

        TextView figureView = new TextView(context);
        figureView.setText(figure);
        TextViewCompat.setTextAppearance(figureView, R.style.ToLetSignSmall);
        figureView.setPadding(0, dp(context, 10), 0, 0);
        tile.addView(figureView);

        TextView labelView = new TextView(context);
        labelView.setText(label);
        TextViewCompat.setTextAppearance(labelView, R.style.ToLetTextCaption);
        tile.addView(labelView);

        return tile;
    }

    /** Icon in a soft circle; the icon is ink on the surface disc. */
    @NonNull
    public static ImageView iconDisc(@NonNull Context context, @DrawableRes int iconRes, int sizeDp, int iconDp) {
        ImageView icon = new ImageView(context);
        icon.setBackgroundResource(R.drawable.bg_icon_disc);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ContextCompat.getColorStateList(context, R.color.navy_primary));
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setContentDescription(null);
        int size = dp(context, sizeDp);
        icon.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        icon.setPadding(dp(context, (sizeDp - iconDp) / 2), dp(context, (sizeDp - iconDp) / 2),
                dp(context, (sizeDp - iconDp) / 2), dp(context, (sizeDp - iconDp) / 2));
        return icon;
    }

    public enum ButtonStyle {
        /** Mint pill, ink text: the website primary CTA. */
        PRIMARY,
        /** Ink pill, white text: the website secondary CTA. */
        SECONDARY,
        /** White pill with an ink outline. */
        OUTLINE
    }

    /** Full-width pill button in one of the website's three button styles. */
    @NonNull
    public static Button createButton(
            @NonNull Context context,
            @NonNull CharSequence text,
            @NonNull ButtonStyle style,
            @NonNull View.OnClickListener onClick
    ) {
        AppCompatButton button = new AppCompatButton(context);
        button.setText(text);
        TextViewCompat.setTextAppearance(button, R.style.ToLetButtonText);
        button.setAllCaps(false);
        button.setElevation(0f);
        button.setStateListAnimator(null);
        button.setMinHeight(dp(context, 50));
        button.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        if (style == ButtonStyle.PRIMARY) {
            button.setBackgroundResource(R.drawable.bg_button_primary);
            button.setTextColor(ContextCompat.getColor(context, R.color.navy_primary));
        } else if (style == ButtonStyle.SECONDARY) {
            button.setBackgroundResource(R.drawable.bg_button_ink);
            button.setTextColor(ContextCompat.getColor(context, R.color.white));
        } else {
            button.setBackgroundResource(R.drawable.bg_button_outline);
            button.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        }
        button.setOnClickListener(onClick);
        attachPressScale(button);
        return button;
    }

    /** Pill chip or segment (website filters and tabs). Use {@link #setChipSelected} to show the active one. */
    @NonNull
    public static TextView createChip(
            @NonNull Context context,
            @NonNull CharSequence text,
            @NonNull View.OnClickListener onClick
    ) {
        TextView chip = new TextView(context);
        chip.setText(text);
        TextViewCompat.setTextAppearance(chip, R.style.ToLetChip);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        chip.setOnClickListener(onClick);
        attachPressScale(chip);
        setChipSelected(chip, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(context, 40));
        params.setMarginEnd(dp(context, 8));
        chip.setLayoutParams(params);
        return chip;
    }

    /** Selected chip: teal with ink text (5.4:1). Unselected: white pill with ink text. */
    public static void setChipSelected(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(chip.getContext(), R.color.text_primary));
    }

    /** Marks exactly one chip of a group as the active choice. */
    public static void markSelected(@NonNull TextView active, @NonNull TextView... group) {
        for (TextView chip : group) {
            setChipSelected(chip, chip == active);
        }
    }

    /** Numbered step (How it works, List your home): a badge, a bold title and a body line. */
    public static View createStep(@NonNull Context context, int number, @NonNull String title, @NonNull String body) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(context, 16);
        row.setLayoutParams(rowParams);

        TextView badge = new TextView(context);
        badge.setText(String.valueOf(number));
        badge.setGravity(Gravity.CENTER);
        TextViewCompat.setTextAppearance(badge, R.style.ToLetTextSubheading);
        badge.setBackgroundResource(R.drawable.bg_icon_disc);
        row.addView(badge, new LinearLayout.LayoutParams(dp(context, 36), dp(context, 36)));

        LinearLayout text = new LinearLayout(context);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(dp(context, 12));
        row.addView(text, textParams);

        TextView heading = new TextView(context);
        heading.setText(title);
        TextViewCompat.setTextAppearance(heading, R.style.ToLetTextSectionLabel);
        text.addView(heading);

        TextView detail = new TextView(context);
        detail.setText(body);
        TextViewCompat.setTextAppearance(detail, R.style.ToLetTextBody);
        text.addView(detail);
        return row;
    }

    /** A check-marked line (What we check, neighborhood highlights). */
    public static View createCheckRow(@NonNull Context context, @NonNull String text) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(context, 6), 0, dp(context, 6));

        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.ic_check_circle);
        icon.setImageTintList(ContextCompat.getColorStateList(context, R.color.brand_primary));
        row.addView(icon, new LinearLayout.LayoutParams(dp(context, 20), dp(context, 20)));

        TextView label = new TextView(context);
        TextViewCompat.setTextAppearance(label, R.style.ToLetTextBody);
        label.setText(text);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMarginStart(dp(context, 10));
        row.addView(label, params);
        return row;
    }
}
