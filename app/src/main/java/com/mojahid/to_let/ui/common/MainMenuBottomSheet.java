package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.databinding.DialogMainMenuBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.info.InfoPage;
import com.mojahid.to_let.ui.shell.MainShellFragment;

/** Quick navigation menu opened from the top-left menu circle on root tabs. */
public class MainMenuBottomSheet extends DialogFragment {

    private DialogMainMenuBinding binding;

    public static MainMenuBottomSheet newInstance() {
        return new MainMenuBottomSheet();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.ToLetBottomSheetDialog);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = DialogMainMenuBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window window = getDialog().getWindow();
            WindowCompat.setDecorFitsSystemWindows(window, false);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.42f);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final int baseBottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + bars.bottom);
            return insets;
        });

        binding.btnCloseMenu.setOnClickListener(v -> dismissAllowingStateLoss());

        if (!(requireActivity() instanceof AppNavigator)) return;
        AppNavigator navigator = (AppNavigator) requireActivity();
        SessionManager session = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();

        LinearLayout list = binding.menuRowsContainer;
        addItem(list, R.drawable.ic_search, R.string.account_row_explore,
                () -> navigator.switchShellTab(MainShellFragment.TAB_EXPLORE), true);
        addItem(list, R.drawable.ic_location_pin_outline, R.string.account_row_neighborhoods,
                navigator::openNeighborhoods, true);
        addItem(list, R.drawable.ic_buildings, R.string.account_row_list_home,
                navigator::openListYourHome, true);

        if (session.hasToken()) {
            addItem(list, R.drawable.ic_calendar_outline, R.string.dashboard_tile_tours,
                    navigator::openTourRequests, true);
            addItem(list, R.drawable.ic_document, R.string.dashboard_tile_applications,
                    navigator::openApplications, true);
            addItem(list, R.drawable.ic_messages, R.string.dashboard_tile_inquiries,
                    navigator::openInquiries, true);
            addItem(list, R.drawable.ic_document_check, R.string.dashboard_tile_bills,
                    navigator::openBills, true);
        }

        addItem(list, R.drawable.ic_info_circle, R.string.account_row_how,
                () -> navigator.openInfoPage(InfoPage.HOW_IT_WORKS), true);
        addItem(list, R.drawable.ic_email, R.string.account_row_contact,
                navigator::openContact, false);
    }

    private void addItem(
            @NonNull LinearLayout container,
            @DrawableRes int iconRes,
            @StringRes int labelRes,
            @NonNull Runnable action,
            boolean showDivider
    ) {
        Context ctx = requireContext();
        float d = getResources().getDisplayMetrics().density;

        LinearLayout row = new LinearLayout(ctx);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(52 * d)
        ));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Math.round(14 * d), 0, Math.round(14 * d), 0);
        row.setBackgroundResource(R.drawable.bg_link_ripple);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            dismissAllowingStateLoss();
            action.run();
        });

        ImageView icon = new ImageView(ctx);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(Math.round(20 * d), Math.round(20 * d));
        icon.setLayoutParams(iconLp);
        icon.setImageResource(iconRes);
        icon.setColorFilter(ContextCompat.getColor(ctx, R.color.brand_primary));
        row.addView(icon);

        TextView label = new TextView(ctx);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelLp.setMarginStart(Math.round(14 * d));
        label.setLayoutParams(labelLp);
        label.setText(labelRes);
        label.setTextSize(15);
        label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        label.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
        row.addView(label);

        ImageView chevron = new ImageView(ctx);
        chevron.setLayoutParams(new LinearLayout.LayoutParams(Math.round(18 * d), Math.round(18 * d)));
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(ContextCompat.getColor(ctx, R.color.text_muted));
        row.addView(chevron);

        container.addView(row);

        if (showDivider) {
            View divider = new View(ctx);
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.max(1, Math.round(d))
            );
            divLp.setMarginStart(Math.round(48 * d));
            divLp.setMarginEnd(Math.round(14 * d));
            divider.setLayoutParams(divLp);
            divider.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle));
            container.addView(divider);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
