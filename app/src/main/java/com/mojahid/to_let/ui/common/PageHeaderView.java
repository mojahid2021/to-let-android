package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.ItemHomeCategoryChipBinding;
import com.mojahid.to_let.databinding.ViewPageHeaderBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.shell.MainShellFragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Unified 3-slot page header with optional clickable search launcher & category filter chips:
 * - Root tabs: minimal menu circle on left, centered title + subtitle, profile circle on right.
 * - Pushed screens: back circle on left, centered title + subtitle, balanced or custom action on right.
 * - Home: clickable search pill below the top row that routes to Explore.
 */
public class PageHeaderView extends FrameLayout {

    public static final class FilterChipItem {
        @Nullable
        public final String key;
        @StringRes
        public final int labelRes;
        @DrawableRes
        public final int iconRes;

        public FilterChipItem(@Nullable String key, @StringRes int labelRes, @DrawableRes int iconRes) {
            this.key = key;
            this.labelRes = labelRes;
            this.iconRes = iconRes;
        }
    }

    public interface OnFilterChipSelectedListener {
        void onFilterChipSelected(@Nullable String key);
    }

    private static final class BoundChip {
        final FilterChipItem item;
        final ItemHomeCategoryChipBinding binding;

        BoundChip(FilterChipItem item, ItemHomeCategoryChipBinding binding) {
            this.item = item;
            this.binding = binding;
        }
    }

    private final ViewPageHeaderBinding binding;
    private final List<BoundChip> headerChips = new ArrayList<>();

    public PageHeaderView(@NonNull Context context) {
        this(context, null);
    }

    public PageHeaderView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PageHeaderView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ViewPageHeaderBinding.inflate(LayoutInflater.from(context), this, true);
        UiKit.attachPressScale(binding.headerMenuBtn);
        UiKit.attachPressScale(binding.headerBackBtn);
        UiKit.attachPressScale(binding.headerAvatarBtn);
        UiKit.attachPressScale(binding.headerRightBtn);
        UiKit.attachPressScale(binding.headerSearchBar);
    }

    public void enableSearchLauncher(@Nullable CharSequence hint, @NonNull OnClickListener onSearchClick) {
        binding.headerSearchBar.setVisibility(View.VISIBLE);
        if (hint != null) {
            binding.tvHeaderSearchHint.setText(hint);
        }
        binding.headerSearchBar.setOnClickListener(onSearchClick);
    }

    public void setFilterChips(
            @NonNull List<FilterChipItem> items,
            @Nullable String selectedKey,
            @NonNull OnFilterChipSelectedListener listener
    ) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        binding.containerHeaderFilterChips.removeAllViews();
        headerChips.clear();
        for (FilterChipItem item : items) {
            ItemHomeCategoryChipBinding chipBinding = ItemHomeCategoryChipBinding.inflate(
                    inflater, binding.containerHeaderFilterChips, false);
            chipBinding.ivCatIcon.setImageResource(item.iconRes);
            chipBinding.tvCatLabel.setText(item.labelRes);
            UiKit.attachPressScale(chipBinding.chipRoot);
            chipBinding.chipRoot.setOnClickListener(v -> listener.onFilterChipSelected(item.key));
            binding.containerHeaderFilterChips.addView(chipBinding.getRoot());
            headerChips.add(new BoundChip(item, chipBinding));
        }
        binding.scrollHeaderFilterChips.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        setSelectedFilterChip(selectedKey);
    }

    public void setSelectedFilterChip(@Nullable String selectedKey) {
        Context ctx = getContext();
        int fgSelected = ContextCompat.getColor(ctx, R.color.home_chip_selected_fg);
        int fgNormalText = ContextCompat.getColor(ctx, R.color.text_primary);
        int fgNormalIcon = ContextCompat.getColor(ctx, R.color.text_secondary);

        for (BoundChip bound : headerChips) {
            boolean isSelected = Objects.equals(bound.item.key, selectedKey);
            bound.binding.chipRoot.setBackgroundResource(isSelected
                    ? R.drawable.bg_home_cat_pill_selected
                    : R.drawable.bg_home_cat_pill_normal);
            bound.binding.tvCatLabel.setTextColor(isSelected ? fgSelected : fgNormalText);
            bound.binding.ivCatIcon.setImageTintList(ColorStateList.valueOf(isSelected ? fgSelected : fgNormalIcon));
        }
    }

    public void showBrandLogo() {
        binding.ivHeaderLogo.setVisibility(View.VISIBLE);
        binding.tvHeaderTitle.setVisibility(View.GONE);
    }

    public void setTitle(@StringRes int titleRes) {
        setTitle(getContext().getString(titleRes));
    }

    public void setTitle(@Nullable CharSequence title) {
        binding.ivHeaderLogo.setVisibility(View.GONE);
        binding.tvHeaderTitle.setVisibility(View.VISIBLE);
        binding.tvHeaderTitle.setText(title != null ? title : "");
    }

    public void setSubtitle(@Nullable CharSequence subtitle) {
        if (subtitle != null && subtitle.length() > 0) {
            binding.tvHeaderSubtitle.setText(subtitle);
            binding.tvHeaderSubtitle.setVisibility(View.VISIBLE);
        } else {
            binding.tvHeaderSubtitle.setText("");
            binding.tvHeaderSubtitle.setVisibility(View.GONE);
        }
    }

    public void setSubtitleLink(@Nullable CharSequence text, @NonNull OnClickListener onClick) {
        setSubtitle(text);
        binding.tvHeaderSubtitle.setTextColor(ContextCompat.getColor(getContext(), R.color.brand_primary));
        binding.tvHeaderSubtitle.setOnClickListener(onClick);
    }

    public void showMenuMode(@NonNull OnClickListener onMenuClick) {
        binding.headerLeftSlot.setVisibility(View.VISIBLE);
        binding.headerMenuBtn.setVisibility(View.VISIBLE);
        binding.headerBackBtn.setVisibility(View.GONE);
        binding.headerMenuBtn.setOnClickListener(onMenuClick);
    }

    public void showBackMode(@NonNull OnClickListener onBackClick) {
        binding.headerLeftSlot.setVisibility(View.VISIBLE);
        binding.headerBackBtn.setVisibility(View.VISIBLE);
        binding.headerMenuBtn.setVisibility(View.GONE);
        binding.headerBackBtn.setOnClickListener(onBackClick);
    }

    public void showProfileAction(@Nullable UserDto user, @NonNull OnClickListener onAvatarClick) {
        binding.headerRightSlot.setVisibility(View.VISIBLE);
        binding.headerAvatarBtn.setVisibility(View.VISIBLE);
        binding.headerRightBtn.setVisibility(View.GONE);
        binding.headerAvatarBtn.setOnClickListener(onAvatarClick);

        if (user != null) {
            binding.ivHeaderAvatarGuest.setVisibility(View.GONE);
            binding.tvHeaderAvatarInitials.setVisibility(View.VISIBLE);
            binding.tvHeaderAvatarInitials.setText(user.getInitials());
        } else {
            binding.ivHeaderAvatarGuest.setVisibility(View.VISIBLE);
            binding.tvHeaderAvatarInitials.setVisibility(View.GONE);
        }
    }

    public void showRightAction(
            @DrawableRes int iconRes,
            @NonNull CharSequence contentDescription,
            @NonNull OnClickListener onClick
    ) {
        binding.headerRightSlot.setVisibility(View.VISIBLE);
        binding.headerRightBtn.setVisibility(View.VISIBLE);
        binding.headerAvatarBtn.setVisibility(View.GONE);
        binding.ivHeaderRightIcon.setImageResource(iconRes);
        binding.headerRightBtn.setContentDescription(contentDescription);
        binding.headerRightBtn.setOnClickListener(onClick);
    }

    public void hideRightAction() {
        binding.headerRightSlot.setVisibility(View.INVISIBLE);
        binding.headerAvatarBtn.setVisibility(View.GONE);
        binding.headerRightBtn.setVisibility(View.GONE);
        binding.headerAvatarBtn.setOnClickListener(null);
        binding.headerRightBtn.setOnClickListener(null);
    }

    @NonNull
    public static String todaySubtitle(@NonNull Context context) {
        String datePart = new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date());
        return context.getString(R.string.header_today_date, datePart);
    }

    @NonNull
    public static String greetingTitle(@NonNull Context context, @Nullable UserDto user) {
        if (user != null && user.getFirstName() != null && !user.getFirstName().trim().isEmpty()) {
            return context.getString(R.string.header_hello_name, user.getFirstName().trim());
        }
        return context.getString(R.string.header_hello_guest);
    }

    /** Configures a root tab header with Menu (left), centered Title/Subtitle, and Profile circle (right). */
    public static void bindTab(
            @NonNull PageHeaderView header,
            @NonNull Fragment fragment,
            @NonNull CharSequence title,
            @Nullable CharSequence subtitle
    ) {
        SessionManager session = ((ToLetApplication) fragment.requireActivity().getApplication()).getSessionManager();
        UserDto user = session.hasToken() ? session.getUser() : null;
        AppNavigator navigator = (AppNavigator) fragment.requireActivity();

        header.showMenuMode(v -> navigator.openDrawerMenu());
        header.setTitle(title);
        header.setSubtitle(subtitle);
        header.showProfileAction(user, v -> navigator.switchShellTab(MainShellFragment.TAB_ACCOUNT));
    }

    /** Configures a pushed sub-page header with circular Back (left), centered Title/Subtitle, and balanced right slot. */
    public static void bindBack(
            @NonNull PageHeaderView header,
            @NonNull Fragment fragment,
            @NonNull CharSequence title,
            @Nullable CharSequence subtitle
    ) {
        AppNavigator navigator = fragment.requireActivity() instanceof AppNavigator
                ? (AppNavigator) fragment.requireActivity()
                : null;
        bindBack(header, title, subtitle, v -> {
            if (navigator != null) {
                navigator.navigateBack();
            } else {
                fragment.requireActivity().getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }

    /** Configures a pushed sub-page header with a custom back click listener (e.g. multi-step auth flows). */
    public static void bindBack(
            @NonNull PageHeaderView header,
            @NonNull CharSequence title,
            @Nullable CharSequence subtitle,
            @NonNull OnClickListener onBackClick
    ) {
        header.showBackMode(onBackClick);
        header.setTitle(title);
        header.setSubtitle(subtitle);
        header.hideRightAction();
    }
}
