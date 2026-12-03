package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.R;

public class PrimaryButton extends FrameLayout {

    private TextView tvLabel;
    private ProgressBar progressBar;
    private boolean isLoading = false;

    public PrimaryButton(@NonNull Context context) {
        super(context);
        init(context, null);
    }

    public PrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public PrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs) {
        setBackgroundResource(R.drawable.bg_button_primary);
        setClickable(true);
        setFocusable(true);
        LayoutInflater.from(context).inflate(R.layout.view_primary_button, this, true);

        tvLabel = findViewById(R.id.tv_button_label);
        progressBar = findViewById(R.id.pb_button_loading);

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.PrimaryButton);
            try {
                String text = a.getString(R.styleable.PrimaryButton_buttonText);
                if (text != null) {
                    tvLabel.setText(text);
                }
            } finally {
                a.recycle();
            }
        }
    }

    public void setText(@NonNull String text) {
        tvLabel.setText(text);
    }

    public void setLoading(boolean loading) {
        this.isLoading = loading;
        setEnabled(!loading);
        tvLabel.setVisibility(loading ? View.INVISIBLE : View.VISIBLE);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    public boolean isLoading() {
        return isLoading;
    }
}
