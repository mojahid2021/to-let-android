package com.mojahid.to_let.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;

import java.util.WeakHashMap;

/**
 * Custom-designed floating toast notification matching the To-Let design system.
 * Uses solid surface/semantic colors (zero gradients, zero Material 3), supports Light & Dark mode,
 * survives Fragment transitions via the Activity overlay container, and works reliably across API 24-37.
 */
public final class CustomToast {

    public enum Type {
        SUCCESS,
        ERROR,
        INFO,
        WARNING
    }

    public static final long DURATION_SHORT = 2600L;
    public static final long DURATION_LONG = 4200L;

    private static final long ANIM_IN_MS = 220L;
    private static final long ANIM_OUT_MS = 180L;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final WeakHashMap<ViewGroup, ToastEntry> ACTIVE_TOASTS = new WeakHashMap<>();

    private static final class ToastEntry {
        final View view;
        final Runnable dismissRunnable;
        boolean dismissing = false;

        ToastEntry(@NonNull View view, @NonNull Runnable dismissRunnable) {
            this.view = view;
            this.dismissRunnable = dismissRunnable;
        }
    }

    private CustomToast() {
    }

    public static void showSuccess(@NonNull Context context, @NonNull String message) {
        show(context, Type.SUCCESS, null, message, DURATION_SHORT);
    }

    public static void showSuccess(@NonNull Context context, @Nullable String title, @NonNull String message) {
        show(context, Type.SUCCESS, title, message, DURATION_SHORT);
    }

    public static void showError(@NonNull Context context, @NonNull String message) {
        show(context, Type.ERROR, null, message, DURATION_LONG);
    }

    public static void showError(@NonNull Context context, @Nullable String title, @NonNull String message) {
        show(context, Type.ERROR, title, message, DURATION_LONG);
    }

    public static void showInfo(@NonNull Context context, @NonNull String message) {
        show(context, Type.INFO, null, message, DURATION_SHORT);
    }

    public static void showInfo(@NonNull Context context, @Nullable String title, @NonNull String message) {
        show(context, Type.INFO, title, message, DURATION_SHORT);
    }

    public static void showWarning(@NonNull Context context, @NonNull String message) {
        show(context, Type.WARNING, null, message, DURATION_LONG);
    }

    public static void showWarning(@NonNull Context context, @Nullable String title, @NonNull String message) {
        show(context, Type.WARNING, title, message, DURATION_LONG);
    }

    public static void show(
            @NonNull Context context,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message,
            long durationMs
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN_HANDLER.post(() -> show(context, type, title, message, durationMs));
            return;
        }

        Activity activity = findActivity(context);
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
            return;
        }

        ViewGroup container = findOverlayContainer(activity);
        if (container == null) {
            Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
            return;
        }

        showInContainer(container, type, title, message, durationMs);
    }

    public static void dismiss(@NonNull Context context) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN_HANDLER.post(() -> dismiss(context));
            return;
        }
        Activity activity = findActivity(context);
        if (activity == null) return;
        ViewGroup container = findOverlayContainer(activity);
        if (container != null) {
            dismissImmediate(container);
        }
    }

    private static void showInContainer(
            @NonNull ViewGroup container,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message,
            long durationMs
    ) {
        dismissImmediate(container);

        Context context = container.getContext();
        View toastView = LayoutInflater.from(context).inflate(R.layout.view_custom_toast, container, false);
        bindToastView(context, toastView, type, title, message);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
        );
        int marginH = dpToPx(context, 16);
        int marginTop = dpToPx(context, 12);
        lp.setMargins(marginH, marginTop, marginH, 0);

        toastView.setAlpha(0f);
        toastView.setTranslationY(-dpToPx(context, 28));
        container.addView(toastView, lp);

        Runnable autoDismiss = () -> dismissAnimated(container, toastView);
        ToastEntry entry = new ToastEntry(toastView, autoDismiss);
        ACTIVE_TOASTS.put(container, entry);

        View closeButton = toastView.findViewById(R.id.btn_toast_close);
        closeButton.setOnClickListener(v -> dismissAnimated(container, toastView));

        attachSwipeUpToDismiss(container, toastView);

        toastView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(ANIM_IN_MS)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        long safeDuration = Math.max(1200L, durationMs);
        MAIN_HANDLER.postDelayed(autoDismiss, safeDuration);
    }

    private static void bindToastView(
            @NonNull Context context,
            @NonNull View toastView,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message
    ) {
        View card = toastView.findViewById(R.id.toast_card);
        View iconBadge = toastView.findViewById(R.id.fl_toast_icon_badge);
        ImageView ivIcon = toastView.findViewById(R.id.iv_toast_icon);
        TextView tvTitle = toastView.findViewById(R.id.tv_toast_title);
        TextView tvMessage = toastView.findViewById(R.id.tv_toast_message);

        switch (type) {
            case SUCCESS:
                card.setBackgroundResource(R.drawable.bg_toast_success);
                iconBadge.setBackgroundResource(R.drawable.bg_toast_icon_success);
                ivIcon.setImageResource(R.drawable.ic_check_circle);
                break;
            case ERROR:
                card.setBackgroundResource(R.drawable.bg_toast_error);
                iconBadge.setBackgroundResource(R.drawable.bg_toast_icon_error);
                ivIcon.setImageResource(R.drawable.ic_error_circle);
                break;
            case WARNING:
                card.setBackgroundResource(R.drawable.bg_toast_warning);
                iconBadge.setBackgroundResource(R.drawable.bg_toast_icon_warning);
                ivIcon.setImageResource(R.drawable.ic_warning_circle);
                break;
            case INFO:
            default:
                card.setBackgroundResource(R.drawable.bg_toast_info);
                iconBadge.setBackgroundResource(R.drawable.bg_toast_icon_info);
                ivIcon.setImageResource(R.drawable.ic_info_circle);
                break;
        }

        boolean hasTitle = title != null && !title.trim().isEmpty();
        if (hasTitle) {
            tvTitle.setText(title.trim());
            tvTitle.setVisibility(View.VISIBLE);
            tvMessage.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        } else {
            tvTitle.setVisibility(View.GONE);
            tvMessage.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        }
        tvMessage.setText(message);
    }

    private static void attachSwipeUpToDismiss(@NonNull ViewGroup container, @NonNull View toastView) {
        final float dismissThreshold = dpToPx(container.getContext(), 28);
        final float tapSlop = dpToPx(container.getContext(), 6);
        toastView.setOnClickListener(v -> dismissAnimated(container, toastView));
        toastView.setOnTouchListener(new View.OnTouchListener() {
            private float startY = 0f;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float deltaY = event.getRawY() - startY;
                        if (deltaY < 0f) {
                            v.setTranslationY(deltaY);
                            float progress = Math.min(1f, Math.abs(deltaY) / (dismissThreshold * 2f));
                            v.setAlpha(1f - progress * 0.6f);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        float totalDelta = event.getRawY() - startY;
                        if (totalDelta < -dismissThreshold) {
                            dismissAnimated(container, toastView);
                        } else if (Math.abs(totalDelta) <= tapSlop) {
                            v.performClick();
                        } else {
                            v.animate()
                                    .translationY(0f)
                                    .alpha(1f)
                                    .setDuration(140L)
                                    .start();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        v.animate()
                                .translationY(0f)
                                .alpha(1f)
                                .setDuration(140L)
                                .start();
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private static void dismissAnimated(@NonNull ViewGroup container, @NonNull View toastView) {
        ToastEntry entry = ACTIVE_TOASTS.get(container);
        if (entry == null || entry.view != toastView || entry.dismissing) {
            return;
        }
        entry.dismissing = true;
        MAIN_HANDLER.removeCallbacks(entry.dismissRunnable);

        if (!toastView.isAttachedToWindow()) {
            container.removeView(toastView);
            ACTIVE_TOASTS.remove(container);
            return;
        }

        toastView.animate().cancel();
        toastView.animate()
                .alpha(0f)
                .translationY(-dpToPx(container.getContext(), 24))
                .setDuration(ANIM_OUT_MS)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    container.removeView(toastView);
                    ToastEntry current = ACTIVE_TOASTS.get(container);
                    if (current != null && current.view == toastView) {
                        ACTIVE_TOASTS.remove(container);
                    }
                })
                .start();
    }

    private static void dismissImmediate(@NonNull ViewGroup container) {
        ToastEntry existing = ACTIVE_TOASTS.remove(container);
        if (existing != null) {
            MAIN_HANDLER.removeCallbacks(existing.dismissRunnable);
            existing.view.animate().cancel();
            container.removeView(existing.view);
        }
    }

    @Nullable
    private static ViewGroup findOverlayContainer(@NonNull Activity activity) {
        View overlay = activity.findViewById(R.id.toast_overlay_container);
        if (overlay instanceof ViewGroup) {
            return (ViewGroup) overlay;
        }
        View content = activity.findViewById(android.R.id.content);
        if (content instanceof ViewGroup) {
            return (ViewGroup) content;
        }
        return null;
    }

    @Nullable
    private static Activity findActivity(@Nullable Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }

    private static int dpToPx(@NonNull Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
