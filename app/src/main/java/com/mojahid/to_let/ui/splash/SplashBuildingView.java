package com.mojahid.to_let.ui.splash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mojahid.to_let.R;

/**
 * Custom Canvas-rendered architectural brand mark for the To-Let app-open splash.
 * Uses strictly crisp solid vector fills and strokes (no gradients) with lively
 * multi-part kinetic animations: concentric pulse rings, modular wing bounce,
 * staggered pop-in apartment lights, swinging coral signboard, flat sheen sweep,
 * and floating skyline sparkles.
 */
public class SplashBuildingView extends View {

    private static final float LOGICAL_SIZE = 460f;
    private static final float CENTER_X = 257f;
    private static final float CENTER_Y = 254f;

    // Exact brand palette from ic_launcher_foreground / to_let_logo
    private static final int COLOR_LEFT_WING = 0xFF00AFB9;
    private static final int COLOR_CENTER_TOWER = 0xFF0081A7;
    private static final int COLOR_RIGHT_WING = 0xFFFED9B7;
    private static final int COLOR_SIGN_CORAL = 0xFFF07167;
    private static final int COLOR_SIGN_STROKE = 0xFF00AFB9;
    private static final int COLOR_WINDOW_WARM = 0xFFFDFCDC;
    private static final int COLOR_WINDOW_COOL = 0xFF005E7C;
    private static final int COLOR_DOOR_DIM = 0xFFD9B290;
    private static final int COLOR_DOOR_LIT = 0xFFFED9B7;
    private static final int COLOR_RING_TEAL = 0xFF00AFB9;
    private static final int COLOR_RING_PEACH = 0xFFFED9B7;
    private static final int COLOR_FLAT_SHEEN = 0x52FFFFFF;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint windowGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path rightWingUpperPath = new Path();
    private final Path signClipPath = new Path();
    private final Path sparklePath = new Path();
    private final Path sheenPath = new Path();
    private final RectF tempRect = new RectF();
    private final RectF signRect = new RectF(316f, 307f, 422f, 349f);

    private int unlitWindowColor;
    private float viewScale = 1f;
    private float viewHalfW = 0f;
    private float viewHalfH = 0f;

    // Animated state
    private float ring1Progress = 0f;
    private float ring2Progress = 0f;
    private float groundProgress = 0f;
    private float buildingScale = 0.88f;
    private float towerScaleY = 1f;
    private float wingSpread = 0f; // 0 -> settled outward with overshoot
    private float floor1ColorProgress = 0f;
    private float floor2ColorProgress = 0f;
    private float floor3ColorProgress = 0f;
    private float floor1Scale = 1f;
    private float floor2Scale = 1f;
    private float floor3Scale = 1f;
    private float signScale = 0.90f;
    private float signRotationDeg = 0f;
    private float sheenProgress = -0.4f;
    private float sparkleProgress = 0f;
    private float sparkleDrift = 0f;

    @Nullable
    private AnimatorSet activeAnimatorSet;

    public SplashBuildingView(Context context) {
        super(context);
        init(context);
    }

    public SplashBuildingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SplashBuildingView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        unlitWindowColor = ContextCompat.getColor(context, R.color.splash_window_unlit);

        fillPaint.setStyle(Paint.Style.FILL);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(3.5f);
        strokePaint.setColor(COLOR_SIGN_STROKE);

        ringPaint.setStyle(Paint.Style.STROKE);

        windowGlowPaint.setStyle(Paint.Style.FILL);

        groundPaint.setStyle(Paint.Style.STROKE);
        groundPaint.setStrokeCap(Paint.Cap.ROUND);
        groundPaint.setStrokeWidth(3.6f);

        sheenPaint.setStyle(Paint.Style.FILL);
        sheenPaint.setColor(COLOR_FLAT_SHEEN);

        sparklePaint.setStyle(Paint.Style.FILL);

        Typeface boldTypeface = ResourcesCompat.getFont(context, R.font.archivo_bold);
        signTextPaint.setColor(COLOR_WINDOW_WARM);
        signTextPaint.setTextSize(17.5f);
        signTextPaint.setTextAlign(Paint.Align.CENTER);
        signTextPaint.setLetterSpacing(0.06f);
        if (boldTypeface != null) {
            signTextPaint.setTypeface(boldTypeface);
        } else {
            signTextPaint.setFakeBoldText(true);
        }

        rightWingUpperPath.moveTo(304f, 84f);
        rightWingUpperPath.lineTo(404f, 122f);
        rightWingUpperPath.lineTo(404f, 300f);
        rightWingUpperPath.lineTo(304f, 300f);
        rightWingUpperPath.close();

        signClipPath.addRoundRect(signRect, 6f, 6f, Path.Direction.CW);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewHalfW = w / 2f;
        viewHalfH = h / 2f;
        viewScale = Math.min(w, h) / LOGICAL_SIZE;
    }

    /**
     * Jumps immediately to the completed state (e.g. when system animations are disabled).
     */
    public void showFinalState() {
        cancelAnimation();
        ring1Progress = 1f;
        ring2Progress = 1f;
        groundProgress = 1f;
        buildingScale = 1f;
        towerScaleY = 1f;
        wingSpread = 1f;
        floor1ColorProgress = 1f;
        floor2ColorProgress = 1f;
        floor3ColorProgress = 1f;
        floor1Scale = 1f;
        floor2Scale = 1f;
        floor3Scale = 1f;
        signScale = 1f;
        signRotationDeg = 0f;
        sheenProgress = 1.5f;
        sparkleProgress = 1f;
        sparkleDrift = 1f;
        invalidate();
    }

    /**
     * Starts the choreographed architectural entrance animation.
     */
    public void startEntranceAnimation() {
        cancelAnimation();

        ring1Progress = 0f;
        ring2Progress = 0f;
        groundProgress = 0f;
        buildingScale = 0.88f;
        towerScaleY = 0.90f;
        wingSpread = 0f;
        floor1ColorProgress = 0f;
        floor2ColorProgress = 0f;
        floor3ColorProgress = 0f;
        floor1Scale = 0.85f;
        floor2Scale = 0.85f;
        floor3Scale = 0.85f;
        signScale = 0.88f;
        signRotationDeg = 0f;
        sheenProgress = -0.4f;
        sparkleProgress = 0f;
        sparkleDrift = 0f;
        invalidate();

        // Expanding crisp solid pulse ring 1
        ValueAnimator ring1Anim = ValueAnimator.ofFloat(0f, 1f);
        ring1Anim.setStartDelay(60L);
        ring1Anim.setDuration(720L);
        ring1Anim.setInterpolator(new DecelerateInterpolator(1.5f));
        ring1Anim.addUpdateListener(a -> {
            ring1Progress = (float) a.getAnimatedValue();
            invalidate();
        });

        // Expanding crisp solid pulse ring 2
        ValueAnimator ring2Anim = ValueAnimator.ofFloat(0f, 1f);
        ring2Anim.setStartDelay(220L);
        ring2Anim.setDuration(720L);
        ring2Anim.setInterpolator(new DecelerateInterpolator(1.5f));
        ring2Anim.addUpdateListener(a -> {
            ring2Progress = (float) a.getAnimatedValue();
            invalidate();
        });

        // Ground baseline + flanking accent ticks
        ValueAnimator groundAnim = ValueAnimator.ofFloat(0f, 1f);
        groundAnim.setStartDelay(40L);
        groundAnim.setDuration(420L);
        groundAnim.setInterpolator(new OvershootInterpolator(1.3f));
        groundAnim.addUpdateListener(a -> {
            groundProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        // Overall building spring pop
        ValueAnimator scaleAnim = ValueAnimator.ofFloat(0.88f, 1.0f);
        scaleAnim.setDuration(480L);
        scaleAnim.setInterpolator(new OvershootInterpolator(1.45f));
        scaleAnim.addUpdateListener(a -> {
            buildingScale = (float) a.getAnimatedValue();
            invalidate();
        });

        // Center tower vertical architectural spring
        ValueAnimator towerAnim = ValueAnimator.ofFloat(0.90f, 1.0f);
        towerAnim.setStartDelay(50L);
        towerAnim.setDuration(460L);
        towerAnim.setInterpolator(new OvershootInterpolator(1.6f));
        towerAnim.addUpdateListener(a -> {
            towerScaleY = (float) a.getAnimatedValue();
            invalidate();
        });

        // Left & right wings elastic unfold
        ValueAnimator wingAnim = ValueAnimator.ofFloat(0f, 1f);
        wingAnim.setStartDelay(90L);
        wingAnim.setDuration(480L);
        wingAnim.setInterpolator(new OvershootInterpolator(1.75f));
        wingAnim.addUpdateListener(a -> {
            wingSpread = (float) a.getAnimatedValue();
            invalidate();
        });

        // Staggered floor window illumination + elastic pop
        ValueAnimator floor1Color = ValueAnimator.ofFloat(0f, 1f);
        floor1Color.setStartDelay(200L);
        floor1Color.setDuration(240L);
        floor1Color.addUpdateListener(a -> {
            floor1ColorProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator floor1Pop = ValueAnimator.ofFloat(0.75f, 1f);
        floor1Pop.setStartDelay(200L);
        floor1Pop.setDuration(300L);
        floor1Pop.setInterpolator(new OvershootInterpolator(2.2f));
        floor1Pop.addUpdateListener(a -> floor1Scale = (float) a.getAnimatedValue());

        ValueAnimator floor2Color = ValueAnimator.ofFloat(0f, 1f);
        floor2Color.setStartDelay(310L);
        floor2Color.setDuration(240L);
        floor2Color.addUpdateListener(a -> {
            floor2ColorProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator floor2Pop = ValueAnimator.ofFloat(0.75f, 1f);
        floor2Pop.setStartDelay(310L);
        floor2Pop.setDuration(300L);
        floor2Pop.setInterpolator(new OvershootInterpolator(2.2f));
        floor2Pop.addUpdateListener(a -> floor2Scale = (float) a.getAnimatedValue());

        ValueAnimator floor3Color = ValueAnimator.ofFloat(0f, 1f);
        floor3Color.setStartDelay(420L);
        floor3Color.setDuration(240L);
        floor3Color.addUpdateListener(a -> {
            floor3ColorProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator floor3Pop = ValueAnimator.ofFloat(0.75f, 1f);
        floor3Pop.setStartDelay(420L);
        floor3Pop.setDuration(300L);
        floor3Pop.setInterpolator(new OvershootInterpolator(2.2f));
        floor3Pop.addUpdateListener(a -> floor3Scale = (float) a.getAnimatedValue());

        // Coral signboard scale pop + damped pendulum swing
        ValueAnimator signPopAnim = ValueAnimator.ofFloat(0f, 1f);
        signPopAnim.setStartDelay(400L);
        signPopAnim.setDuration(420L);
        signPopAnim.setInterpolator(new OvershootInterpolator(2.1f));
        signPopAnim.addUpdateListener(a -> {
            signScale = 0.88f + 0.12f * (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator signSwingAnim = ValueAnimator.ofFloat(0f, 1f);
        signSwingAnim.setStartDelay(400L);
        signSwingAnim.setDuration(720L);
        signSwingAnim.setInterpolator(new LinearInterpolator());
        signSwingAnim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            double swing = Math.sin(t * Math.PI * 2.5) * Math.exp(-3.4 * t) * -13.0;
            signRotationDeg = (float) swing;
            invalidate();
        });

        // Flat solid diagonal highlight sweep across signboard
        ValueAnimator sheenAnim = ValueAnimator.ofFloat(-0.4f, 1.45f);
        sheenAnim.setStartDelay(680L);
        sheenAnim.setDuration(380L);
        sheenAnim.setInterpolator(new DecelerateInterpolator(1.2f));
        sheenAnim.addUpdateListener(a -> {
            sheenProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        // Joyful floating skyline sparkles
        ValueAnimator sparklePop = ValueAnimator.ofFloat(0f, 1f);
        sparklePop.setStartDelay(340L);
        sparklePop.setDuration(520L);
        sparklePop.setInterpolator(new OvershootInterpolator(1.9f));
        sparklePop.addUpdateListener(a -> {
            sparkleProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator sparkleFloat = ValueAnimator.ofFloat(0f, 1f);
        sparkleFloat.setStartDelay(340L);
        sparkleFloat.setDuration(1050L);
        sparkleFloat.setInterpolator(new DecelerateInterpolator(1.1f));
        sparkleFloat.addUpdateListener(a -> {
            sparkleDrift = (float) a.getAnimatedValue();
            invalidate();
        });

        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ring1Anim,
                ring2Anim,
                groundAnim,
                scaleAnim,
                towerAnim,
                wingAnim,
                floor1Color,
                floor1Pop,
                floor2Color,
                floor2Pop,
                floor3Color,
                floor3Pop,
                signPopAnim,
                signSwingAnim,
                sheenAnim,
                sparklePop,
                sparkleFloat
        );
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                activeAnimatorSet = null;
            }
        });
        activeAnimatorSet = set;
        set.start();
    }

    public void cancelAnimation() {
        if (activeAnimatorSet != null) {
            activeAnimatorSet.cancel();
            activeAnimatorSet = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (viewScale <= 0f) return;

        // 1. Crisp solid-stroke expanding concentric pulse rings (no gradients)
        drawPulseRing(canvas, ring1Progress, COLOR_RING_TEAL, 68, 3.2f);
        drawPulseRing(canvas, ring2Progress, COLOR_RING_PEACH, 52, 2.4f);

        // Map logical building coordinate space to view center
        canvas.save();
        canvas.translate(viewHalfW, viewHalfH);
        canvas.scale(viewScale * buildingScale, viewScale * buildingScale);
        canvas.translate(-CENTER_X, -CENTER_Y);

        // 2. Floating skyline geometric sparkles & dots
        drawSkylineSparkles(canvas);

        // 3. Solid architectural ground horizon line + flanking accent ticks
        if (groundProgress > 0.01f) {
            float clamped = Math.min(1.15f, Math.max(0f, groundProgress));
            float halfSpan = 192f * clamped;
            groundPaint.setColor(COLOR_LEFT_WING);
            groundPaint.setAlpha((int) (210 * Math.min(1f, groundProgress)));
            canvas.drawLine(CENTER_X - halfSpan, 426f, CENTER_X + halfSpan, 426f, groundPaint);

            if (groundProgress > 0.45f) {
                float tickAlpha = Math.min(1f, (groundProgress - 0.45f) / 0.55f);
                groundPaint.setColor(COLOR_RIGHT_WING);
                groundPaint.setAlpha((int) (220 * tickAlpha));
                canvas.drawLine(CENTER_X - halfSpan - 18f, 426f, CENTER_X - halfSpan - 10f, 426f, groundPaint);

                groundPaint.setColor(COLOR_SIGN_CORAL);
                groundPaint.setAlpha((int) (220 * tickAlpha));
                canvas.drawLine(CENTER_X + halfSpan + 10f, 426f, CENTER_X + halfSpan + 18f, 426f, groundPaint);
            }
        }

        float wingSlideOffset = (1f - wingSpread) * 20f;

        // 4. Left Wing (Turquoise #00AFB9)
        canvas.save();
        canvas.translate(wingSlideOffset, 0f);
        fillPaint.setColor(COLOR_LEFT_WING);
        canvas.drawRect(92f, 132f, 184f, 196f, fillPaint);
        canvas.drawRect(92f, 210f, 184f, 300f, fillPaint);
        canvas.drawRect(92f, 314f, 184f, 424f, fillPaint);

        int leftCoolTop = lerpColor(unlitWindowColor, COLOR_WINDOW_COOL, floor3ColorProgress);
        drawPopWindow(canvas, 110f, 152f, 134f, 176f, leftCoolTop, floor3Scale, 0f);
        drawPopWindow(canvas, 142f, 152f, 166f, 176f, leftCoolTop, floor3Scale, 0f);

        int leftCoolMid = lerpColor(unlitWindowColor, COLOR_WINDOW_COOL, floor2ColorProgress);
        drawPopWindow(canvas, 110f, 226f, 134f, 250f, leftCoolMid, floor2Scale, 0f);
        drawPopWindow(canvas, 142f, 226f, 166f, 250f, leftCoolMid, floor2Scale, 0f);
        drawPopWindow(canvas, 110f, 258f, 134f, 282f, leftCoolMid, floor2Scale, 0f);
        drawPopWindow(canvas, 142f, 258f, 166f, 282f, leftCoolMid, floor2Scale, 0f);

        int warmFloor1 = lerpColor(unlitWindowColor, COLOR_WINDOW_WARM, floor1ColorProgress);
        drawPopWindow(canvas, 110f, 330f, 134f, 354f, warmFloor1, floor1Scale, floor1ColorProgress);
        drawPopWindow(canvas, 142f, 330f, 166f, 354f, warmFloor1, floor1Scale, floor1ColorProgress);
        drawPopWindow(canvas, 110f, 362f, 134f, 386f, warmFloor1, floor1Scale, floor1ColorProgress);
        drawPopWindow(canvas, 142f, 362f, 166f, 386f, warmFloor1, floor1Scale, floor1ColorProgress);
        canvas.restore();

        // 5. Right Wing (Warm Peach #FED9B7)
        canvas.save();
        canvas.translate(-wingSlideOffset, 0f);
        fillPaint.setColor(COLOR_RIGHT_WING);
        canvas.drawPath(rightWingUpperPath, fillPaint);
        canvas.drawRect(304f, 356f, 404f, 424f, fillPaint);
        canvas.restore();

        // 6. Center Tower (Cerulean #0081A7) - anchored at ground y=424 for vertical bounce
        canvas.save();
        canvas.scale(1f, towerScaleY, 250f, 424f);
        fillPaint.setColor(COLOR_CENTER_TOWER);
        canvas.drawRect(196f, 84f, 304f, 196f, fillPaint);
        canvas.drawRect(196f, 210f, 304f, 300f, fillPaint);
        canvas.drawRect(196f, 314f, 304f, 424f, fillPaint);

        int warmFloor3 = lerpColor(unlitWindowColor, COLOR_WINDOW_WARM, floor3ColorProgress);
        drawPopWindow(canvas, 220f, 118f, 246f, 144f, warmFloor3, floor3Scale, floor3ColorProgress);
        drawPopWindow(canvas, 254f, 118f, 280f, 144f, warmFloor3, floor3Scale, floor3ColorProgress);
        drawPopWindow(canvas, 220f, 152f, 246f, 178f, warmFloor3, floor3Scale, floor3ColorProgress);
        drawPopWindow(canvas, 254f, 152f, 280f, 178f, warmFloor3, floor3Scale, floor3ColorProgress);

        int warmFloor2 = lerpColor(unlitWindowColor, COLOR_WINDOW_WARM, floor2ColorProgress);
        drawPopWindow(canvas, 220f, 225f, 246f, 251f, warmFloor2, floor2Scale, floor2ColorProgress);
        drawPopWindow(canvas, 254f, 225f, 280f, 251f, warmFloor2, floor2Scale, floor2ColorProgress);
        drawPopWindow(canvas, 220f, 259f, 246f, 285f, warmFloor2, floor2Scale, floor2ColorProgress);
        drawPopWindow(canvas, 254f, 259f, 280f, 285f, warmFloor2, floor2Scale, floor2ColorProgress);

        // Center Tower Doorway
        fillPaint.setColor(lerpColor(COLOR_DOOR_DIM, COLOR_DOOR_LIT, floor1ColorProgress));
        tempRect.set(221f, 334f, 279f, 424f);
        canvas.drawRoundRect(tempRect, 2f, 2f, fillPaint);
        canvas.restore();

        // 7. Coral "TO-LET" Signboard with damped pendulum swing & flat highlight sweep
        canvas.save();
        canvas.translate(316f - wingSlideOffset, 328f);
        canvas.scale(signScale, signScale);
        canvas.rotate(signRotationDeg);
        canvas.translate(-316f, -328f);

        fillPaint.setColor(COLOR_SIGN_CORAL);
        canvas.drawRoundRect(signRect, 6f, 6f, fillPaint);

        // Crisp flat solid diagonal highlight polygon (no gradient)
        if (sheenProgress > -0.39f && sheenProgress < 1.44f) {
            canvas.save();
            canvas.clipPath(signClipPath);
            float x = signRect.left + sheenProgress * signRect.width();
            sheenPath.reset();
            sheenPath.moveTo(x - 14f, signRect.bottom + 2f);
            sheenPath.lineTo(x + 4f, signRect.bottom + 2f);
            sheenPath.lineTo(x + 22f, signRect.top - 2f);
            sheenPath.lineTo(x + 4f, signRect.top - 2f);
            sheenPath.close();
            canvas.drawPath(sheenPath, sheenPaint);
            canvas.restore();
        }

        canvas.drawRoundRect(signRect, 6f, 6f, strokePaint);

        Paint.FontMetrics fm = signTextPaint.getFontMetrics();
        float textBaseline = signRect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("TO-LET", signRect.centerX(), textBaseline, signTextPaint);

        canvas.restore();
        canvas.restore();
    }

    private void drawPulseRing(
            @NonNull Canvas canvas,
            float progress,
            int color,
            int maxAlpha,
            float strokeWidthDp
    ) {
        if (progress <= 0.01f || progress >= 0.99f) return;
        float minR = Math.min(viewHalfW, viewHalfH) * 0.42f;
        float maxR = Math.min(viewHalfW, viewHalfH) * 0.96f;
        float radius = minR + (maxR - minR) * progress;
        float fade = (float) Math.sin(progress * Math.PI);
        ringPaint.setColor(color);
        ringPaint.setAlpha((int) (maxAlpha * fade));
        ringPaint.setStrokeWidth(strokeWidthDp * getResources().getDisplayMetrics().density * (1.15f - 0.45f * progress));
        canvas.drawCircle(viewHalfW, viewHalfH, radius, ringPaint);
    }

    private void drawSkylineSparkles(@NonNull Canvas canvas) {
        if (sparkleProgress <= 0.01f) return;
        float scale = Math.max(0f, sparkleProgress);
        float driftY = -14f * sparkleDrift;
        float rot = 22f * sparkleDrift;

        // 4-point warm star top-left
        drawFourPointStar(canvas, 122f, 94f + driftY, 10.5f * scale, rot, COLOR_WINDOW_WARM, 235);
        // Teal circle top-right
        sparklePaint.setColor(COLOR_LEFT_WING);
        sparklePaint.setAlpha(210);
        canvas.drawCircle(396f, 88f + driftY * 0.8f, 5.5f * scale, sparklePaint);
        // Warm peach 4-point star mid-right
        drawFourPointStar(canvas, 434f, 206f + driftY * 0.9f, 9f * scale, -rot, COLOR_RIGHT_WING, 230);
        // Coral rounded diamond mid-left
        canvas.save();
        canvas.translate(64f, 224f + driftY * 0.7f);
        canvas.rotate(45f + rot);
        canvas.scale(scale, scale);
        sparklePaint.setColor(COLOR_SIGN_CORAL);
        sparklePaint.setAlpha(220);
        tempRect.set(-5.5f, -5.5f, 5.5f, 5.5f);
        canvas.drawRoundRect(tempRect, 2f, 2f, sparklePaint);
        canvas.restore();
        // Tiny warm star above center spire
        drawFourPointStar(canvas, 250f, 44f + driftY * 1.1f, 7.5f * scale, rot * 0.7f, COLOR_WINDOW_WARM, 210);
    }

    private void drawFourPointStar(
            @NonNull Canvas canvas,
            float cx,
            float cy,
            float radius,
            float rotationDeg,
            int color,
            int alpha
    ) {
        if (radius <= 0.4f) return;
        float inner = radius * 0.34f;
        sparklePath.reset();
        sparklePath.moveTo(0f, -radius);
        sparklePath.lineTo(inner, -inner);
        sparklePath.lineTo(radius, 0f);
        sparklePath.lineTo(inner, inner);
        sparklePath.lineTo(0f, radius);
        sparklePath.lineTo(-inner, inner);
        sparklePath.lineTo(-radius, 0f);
        sparklePath.lineTo(-inner, -inner);
        sparklePath.close();

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(rotationDeg);
        sparklePaint.setColor(color);
        sparklePaint.setAlpha(alpha);
        canvas.drawPath(sparklePath, sparklePaint);
        canvas.restore();
    }

    private void drawPopWindow(
            @NonNull Canvas canvas,
            float left,
            float top,
            float right,
            float bottom,
            int color,
            float scale,
            float warmGlowAmount
    ) {
        float cx = (left + right) * 0.5f;
        float cy = (top + bottom) * 0.5f;
        canvas.save();
        canvas.scale(scale, scale, cx, cy);
        if (warmGlowAmount > 0.05f) {
            windowGlowPaint.setColor(COLOR_WINDOW_WARM);
            windowGlowPaint.setAlpha((int) (42 * warmGlowAmount));
            tempRect.set(left - 2.5f, top - 2.5f, right + 2.5f, bottom + 2.5f);
            canvas.drawRoundRect(tempRect, 4f, 4f, windowGlowPaint);
        }
        fillPaint.setColor(color);
        tempRect.set(left, top, right, bottom);
        canvas.drawRoundRect(tempRect, 2f, 2f, fillPaint);
        canvas.restore();
    }

    private static int lerpColor(int startColor, int endColor, float fraction) {
        float t = Math.max(0f, Math.min(1f, fraction));
        int a1 = Color.alpha(startColor);
        int r1 = Color.red(startColor);
        int g1 = Color.green(startColor);
        int b1 = Color.blue(startColor);

        int a2 = Color.alpha(endColor);
        int r2 = Color.red(endColor);
        int g2 = Color.green(endColor);
        int b2 = Color.blue(endColor);

        return Color.argb(
                (int) (a1 + (a2 - a1) * t),
                (int) (r1 + (r2 - r1) * t),
                (int) (g1 + (g2 - g1) * t),
                (int) (b1 + (b2 - b1) * t)
        );
    }
}
