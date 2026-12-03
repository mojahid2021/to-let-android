package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;

public class AlertBannerView extends LinearLayout {

    private ImageView ivIcon;
    private TextView tvMessage;

    public AlertBannerView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public AlertBannerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public AlertBannerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        setOrientation(HORIZONTAL);
        int padH = dpToPx(14);
        int padV = dpToPx(13);
        setPadding(padH, padV, padH, padV);
        LayoutInflater.from(context).inflate(R.layout.view_alert_banner, this, true);
        ivIcon = findViewById(R.id.iv_banner_icon);
        tvMessage = findViewById(R.id.tv_banner_message);
        setVisibility(View.GONE);
    }

    public void showError(@NonNull String message) {
        setBackgroundResource(R.drawable.bg_banner_error);
        ivIcon.setImageResource(R.drawable.ic_error_circle);
        tvMessage.setTextColor(ContextCompat.getColor(getContext(), R.color.status_error));
        tvMessage.setText(message);
        setVisibility(View.VISIBLE);
    }

    public void showInfo(@NonNull String message) {
        setBackgroundResource(R.drawable.bg_banner_info);
        ivIcon.setImageResource(R.drawable.ic_info_circle);
        tvMessage.setTextColor(ContextCompat.getColor(getContext(), R.color.status_info));
        tvMessage.setText(message);
        setVisibility(View.VISIBLE);
    }

    public void showSuccess(@NonNull String message) {
        setBackgroundResource(R.drawable.bg_banner_success);
        ivIcon.setImageResource(R.drawable.ic_check_circle);
        tvMessage.setTextColor(ContextCompat.getColor(getContext(), R.color.status_success));
        tvMessage.setText(message);
        setVisibility(View.VISIBLE);
    }

    public void hide() {
        setVisibility(View.GONE);
        tvMessage.setText("");
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
