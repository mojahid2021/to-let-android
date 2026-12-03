package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.R;

/**
 * Flat white surface sheet sitting below {@link PageHeaderView} on every screen.
 * Uses 12dp rounded top and bottom corners above the shell bottom navigation bar,
 * and 12dp rounded top corners on full-height pushed screens.
 */
public class MainSheetView extends FrameLayout {

    public MainSheetView(@NonNull Context context) {
        this(context, null);
    }

    public MainSheetView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public MainSheetView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundResource(R.drawable.bg_main_sheet);
        setClipToOutline(true);
        setElevation(0f);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setElevation(0f);
        if (hasShellParent()) {
            setBackgroundResource(R.drawable.bg_main_sheet_floating);
        } else {
            setBackgroundResource(R.drawable.bg_main_sheet);
        }
    }

    private boolean hasShellParent() {
        for (ViewParent p = getParent(); p instanceof View; p = p.getParent()) {
            if (((View) p).getId() == R.id.shell_content_container) {
                return true;
            }
        }
        return false;
    }
}
