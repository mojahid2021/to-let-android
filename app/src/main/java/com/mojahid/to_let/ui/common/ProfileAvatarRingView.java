package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;

/**
 * Draws a circular completion track and progress arc around the profile avatar.
 */
public class ProfileAvatarRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private final float strokeWidthPx;
    private int progressPercent = 0;

    public ProfileAvatarRingView(@NonNull Context context) {
        this(context, null);
    }

    public ProfileAvatarRingView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ProfileAvatarRingView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        strokeWidthPx = 3.5f * getResources().getDisplayMetrics().density;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidthPx);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.brand_primary_soft));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidthPx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(ContextCompat.getColor(context, R.color.cta_mint));
    }

    public void setProgressPercent(int percent) {
        int clamped = Math.max(0, Math.min(100, percent));
        if (this.progressPercent != clamped) {
            this.progressPercent = clamped;
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float half = strokeWidthPx / 2f;
        arcBounds.set(half, half, w - half, h - half);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawOval(arcBounds, trackPaint);
        if (progressPercent > 0) {
            float sweep = 360f * (progressPercent / 100f);
            canvas.drawArc(arcBounds, -90f, sweep, false, progressPaint);
        }
    }
}
