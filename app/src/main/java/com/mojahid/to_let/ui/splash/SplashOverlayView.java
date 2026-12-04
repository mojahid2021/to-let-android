package com.mojahid.to_let.ui.splash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.mojahid.to_let.R;

/**
 * Full-screen choreographed app-open splash overlay that hands off seamlessly
 * from Android's cold-start SplashScreen into a lively, flat-color architectural reveal
 * and smoothly exits into the Home shell.
 */
public class SplashOverlayView extends FrameLayout {

    public interface Listener {
        void onSplashExitStarted();
        void onSplashFinished();
    }

    private static final long HOLD_BEFORE_EXIT_MS = 1420L;
    private static final long EXIT_DURATION_MS = 320L;

    private SplashBuildingView buildingView;
    private View centerStack;
    private TextView titleView;
    private View accentPillView;
    private View accentDotView;
    private TextView taglineView;
    private View footerDotsContainer;
    private View dot1;
    private View dot2;
    private View dot3;

    private boolean sequenceStarted = false;
    private boolean exitStarted = false;
    private int baseFooterBottomMargin = 0;

    @Nullable
    private AnimatorSet masterAnimatorSet;
    @Nullable
    private Listener listener;

    private final Runnable triggerExitRunnable = this::startExitTransition;

    public SplashOverlayView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public SplashOverlayView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SplashOverlayView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        LayoutInflater.from(context).inflate(R.layout.view_splash_overlay, this, true);
        buildingView = findViewById(R.id.splash_building_view);
        centerStack = findViewById(R.id.ll_splash_center_stack);
        titleView = findViewById(R.id.tv_splash_title);
        accentPillView = findViewById(R.id.view_splash_accent_pill);
        accentDotView = findViewById(R.id.view_splash_accent_dot);
        taglineView = findViewById(R.id.tv_splash_tagline);
        footerDotsContainer = findViewById(R.id.splash_footer_dots);
        dot1 = findViewById(R.id.splash_dot_1);
        dot2 = findViewById(R.id.splash_dot_2);
        dot3 = findViewById(R.id.splash_dot_3);

        LayoutParams footerLp = (LayoutParams) footerDotsContainer.getLayoutParams();
        baseFooterBottomMargin = footerLp.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(this, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            LayoutParams lp = (LayoutParams) footerDotsContainer.getLayoutParams();
            if (lp.bottomMargin != baseFooterBottomMargin + bottomInset) {
                lp.bottomMargin = baseFooterBottomMargin + bottomInset;
                footerDotsContainer.setLayoutParams(lp);
            }
            return insets;
        });

        prepareInitialState();
    }

    private void prepareInitialState() {
        // Position the building mark at the exact center of the viewport initially,
        // matching the OS cold-start icon before gliding upward to reveal the brand lockup.
        buildingView.setTranslationY(dpToPx(54f));

        titleView.setAlpha(0f);
        titleView.setTranslationY(dpToPx(22f));
        titleView.setScaleX(0.90f);
        titleView.setScaleY(0.90f);

        accentPillView.setAlpha(0f);
        accentPillView.setScaleX(0f);

        accentDotView.setAlpha(0f);
        accentDotView.setScaleX(0f);
        accentDotView.setScaleY(0f);

        taglineView.setAlpha(0f);
        taglineView.setTranslationY(dpToPx(14f));

        footerDotsContainer.setAlpha(0f);
        dot1.setScaleX(0.4f);
        dot1.setScaleY(0.4f);
        dot2.setScaleX(0.4f);
        dot2.setScaleY(0.4f);
        dot3.setScaleX(0.4f);
        dot3.setScaleY(0.4f);
    }

    public void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    public void startIfNotStarted() {
        if (sequenceStarted || getVisibility() != VISIBLE) return;
        sequenceStarted = true;

        if (areAnimationsDisabled()) {
            buildingView.setTranslationY(0f);
            buildingView.showFinalState();
            titleView.setAlpha(1f);
            titleView.setTranslationY(0f);
            titleView.setScaleX(1f);
            titleView.setScaleY(1f);
            accentPillView.setAlpha(1f);
            accentPillView.setScaleX(1f);
            accentDotView.setAlpha(1f);
            accentDotView.setScaleX(1f);
            accentDotView.setScaleY(1f);
            taglineView.setAlpha(1f);
            taglineView.setTranslationY(0f);
            footerDotsContainer.setAlpha(0f);
            postDelayed(triggerExitRunnable, 220L);
            return;
        }

        // 1. Start architectural building canvas choreography
        buildingView.startEntranceAnimation();

        // 2. Smoothly glide building upward with lively spring settle
        ObjectAnimator buildingLift = ObjectAnimator.ofFloat(
                buildingView, View.TRANSLATION_Y, dpToPx(54f), 0f);
        buildingLift.setStartDelay(210L);
        buildingLift.setDuration(480L);
        buildingLift.setInterpolator(new FastOutSlowInInterpolator());

        // 3. Spring-pop "To-Let" wordmark
        ObjectAnimator titleAlpha = ObjectAnimator.ofFloat(titleView, View.ALPHA, 0f, 1f);
        titleAlpha.setStartDelay(290L);
        titleAlpha.setDuration(300L);
        titleAlpha.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator titleMove = ObjectAnimator.ofFloat(
                titleView, View.TRANSLATION_Y, dpToPx(22f), 0f);
        titleMove.setStartDelay(290L);
        titleMove.setDuration(460L);
        titleMove.setInterpolator(new OvershootInterpolator(1.35f));

        ObjectAnimator titleScaleX = ObjectAnimator.ofFloat(titleView, View.SCALE_X, 0.90f, 1f);
        titleScaleX.setStartDelay(290L);
        titleScaleX.setDuration(460L);
        titleScaleX.setInterpolator(new OvershootInterpolator(1.35f));

        ObjectAnimator titleScaleY = ObjectAnimator.ofFloat(titleView, View.SCALE_Y, 0.90f, 1f);
        titleScaleY.setStartDelay(290L);
        titleScaleY.setDuration(460L);
        titleScaleY.setInterpolator(new OvershootInterpolator(1.35f));

        // 4. Two-piece solid accent divider (teal pill + coral dot)
        ObjectAnimator pillAlpha = ObjectAnimator.ofFloat(accentPillView, View.ALPHA, 0f, 1f);
        pillAlpha.setStartDelay(410L);
        pillAlpha.setDuration(220L);

        ObjectAnimator pillScale = ObjectAnimator.ofFloat(accentPillView, View.SCALE_X, 0f, 1f);
        pillScale.setStartDelay(410L);
        pillScale.setDuration(360L);
        pillScale.setInterpolator(new OvershootInterpolator(1.5f));

        ObjectAnimator accentDotAlpha = ObjectAnimator.ofFloat(accentDotView, View.ALPHA, 0f, 1f);
        accentDotAlpha.setStartDelay(490L);
        accentDotAlpha.setDuration(180L);

        ObjectAnimator accentDotScaleX = ObjectAnimator.ofFloat(accentDotView, View.SCALE_X, 0f, 1f);
        accentDotScaleX.setStartDelay(490L);
        accentDotScaleX.setDuration(320L);
        accentDotScaleX.setInterpolator(new OvershootInterpolator(2.4f));

        ObjectAnimator accentDotScaleY = ObjectAnimator.ofFloat(accentDotView, View.SCALE_Y, 0f, 1f);
        accentDotScaleY.setStartDelay(490L);
        accentDotScaleY.setDuration(320L);
        accentDotScaleY.setInterpolator(new OvershootInterpolator(2.4f));

        // 5. Reveal tagline
        ObjectAnimator taglineAlpha = ObjectAnimator.ofFloat(taglineView, View.ALPHA, 0f, 1f);
        taglineAlpha.setStartDelay(480L);
        taglineAlpha.setDuration(320L);
        taglineAlpha.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator taglineMove = ObjectAnimator.ofFloat(
                taglineView, View.TRANSLATION_Y, dpToPx(14f), 0f);
        taglineMove.setStartDelay(480L);
        taglineMove.setDuration(400L);
        taglineMove.setInterpolator(new FastOutSlowInInterpolator());

        // 6. Three staggered bouncing brand dots at the bottom
        ObjectAnimator footerAlpha = ObjectAnimator.ofFloat(footerDotsContainer, View.ALPHA, 0f, 1f);
        footerAlpha.setStartDelay(520L);
        footerAlpha.setDuration(240L);

        AnimatorSet dot1Anim = createDotBounceAnimator(dot1, 520L);
        AnimatorSet dot2Anim = createDotBounceAnimator(dot2, 630L);
        AnimatorSet dot3Anim = createDotBounceAnimator(dot3, 740L);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                buildingLift,
                titleAlpha,
                titleMove,
                titleScaleX,
                titleScaleY,
                pillAlpha,
                pillScale,
                accentDotAlpha,
                accentDotScaleX,
                accentDotScaleY,
                taglineAlpha,
                taglineMove,
                footerAlpha,
                dot1Anim,
                dot2Anim,
                dot3Anim
        );
        masterAnimatorSet = set;
        set.start();

        postDelayed(triggerExitRunnable, HOLD_BEFORE_EXIT_MS);
    }

    @NonNull
    private AnimatorSet createDotBounceAnimator(@NonNull View dot, long startDelayMs) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(dot, View.SCALE_X, 0.4f, 1.15f, 1f);
        scaleX.setStartDelay(startDelayMs);
        scaleX.setDuration(340L);
        scaleX.setInterpolator(new OvershootInterpolator(2.0f));

        ObjectAnimator scaleY = ObjectAnimator.ofFloat(dot, View.SCALE_Y, 0.4f, 1.15f, 1f);
        scaleY.setStartDelay(startDelayMs);
        scaleY.setDuration(340L);
        scaleY.setInterpolator(new OvershootInterpolator(2.0f));

        ObjectAnimator wave = ObjectAnimator.ofFloat(
                dot, View.TRANSLATION_Y, 0f, -dpToPx(7f), 0f);
        wave.setStartDelay(startDelayMs + 120L);
        wave.setDuration(440L);
        wave.setInterpolator(new AccelerateDecelerateInterpolator());

        AnimatorSet dotSet = new AnimatorSet();
        dotSet.playTogether(scaleX, scaleY, wave);
        return dotSet;
    }

    private void startExitTransition() {
        if (exitStarted || getVisibility() != VISIBLE) return;
        exitStarted = true;

        if (listener != null) {
            listener.onSplashExitStarted();
        }

        if (areAnimationsDisabled()) {
            finishAndHide();
            return;
        }

        ObjectAnimator rootFade = ObjectAnimator.ofFloat(this, View.ALPHA, 1f, 0f);
        rootFade.setDuration(EXIT_DURATION_MS);
        rootFade.setInterpolator(new FastOutSlowInInterpolator());

        ObjectAnimator stackScaleX = ObjectAnimator.ofFloat(centerStack, View.SCALE_X, 1f, 1.06f);
        stackScaleX.setDuration(EXIT_DURATION_MS);
        stackScaleX.setInterpolator(new FastOutSlowInInterpolator());

        ObjectAnimator stackScaleY = ObjectAnimator.ofFloat(centerStack, View.SCALE_Y, 1f, 1.06f);
        stackScaleY.setDuration(EXIT_DURATION_MS);
        stackScaleY.setInterpolator(new FastOutSlowInInterpolator());

        ObjectAnimator stackLift = ObjectAnimator.ofFloat(centerStack, View.TRANSLATION_Y, 0f, -dpToPx(16f));
        stackLift.setDuration(EXIT_DURATION_MS);
        stackLift.setInterpolator(new FastOutSlowInInterpolator());

        AnimatorSet exitSet = new AnimatorSet();
        exitSet.playTogether(rootFade, stackScaleX, stackScaleY, stackLift);
        exitSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                finishAndHide();
            }
        });
        masterAnimatorSet = exitSet;
        exitSet.start();
    }

    private void finishAndHide() {
        setVisibility(GONE);
        buildingView.cancelAnimation();
        if (listener != null) {
            listener.onSplashFinished();
            listener = null;
        }
    }

    public void cancelAndHideImmediately() {
        removeCallbacks(triggerExitRunnable);
        if (masterAnimatorSet != null) {
            masterAnimatorSet.cancel();
            masterAnimatorSet = null;
        }
        buildingView.cancelAnimation();
        setVisibility(GONE);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(triggerExitRunnable);
        if (masterAnimatorSet != null) {
            masterAnimatorSet.cancel();
            masterAnimatorSet = null;
        }
        super.onDetachedFromWindow();
    }

    private boolean areAnimationsDisabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return !ValueAnimator.areAnimatorsEnabled();
        }
        return Settings.Global.getFloat(
                getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
        ) == 0f;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
