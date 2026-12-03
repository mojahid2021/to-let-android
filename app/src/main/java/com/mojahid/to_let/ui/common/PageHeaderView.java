package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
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
 * Unified 3-slot page header with optional integrated search & filter bar:
 * - Root tabs: minimal menu circle on left, centered title + subtitle, profile circle on right.
 * - Pushed screens: back circle on left, centered title + subtitle, balanced or custom action on right.
 * - Home / Explore: optional search bar below the top row.
 */
public class PageHeaderView extends FrameLayout {

    private static final long SEARCH_DEBOUNCE_MS = 350L;

    public interface OnSearchListener {
        void onSearchQueryChanged(@NonNull String query);

        void onSearchSubmitted(@NonNull String query);

        void onFilterClicked();
    }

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
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private final List<BoundChip> headerChips = new ArrayList<>();
    @Nullable
    private Runnable pendingSearchRunnable;
    @Nullable
    private OnSearchListener searchListener;
    private boolean suppressSearchWatcher = false;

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
        UiKit.attachPressScale(binding.btnHeaderSearchFilter);
        initSearchControls();
    }

    private void initSearchControls() {
        binding.etHeaderSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressSearchWatcher) return;
                String text = s != null ? s.toString() : "";
                binding.btnHeaderClearSearch.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
                cancelPendingSearch();
                if (searchListener != null) {
                    pendingSearchRunnable = () -> {
                        if (searchListener != null) {
                            searchListener.onSearchQueryChanged(text);
                        }
                    };
                    searchHandler.postDelayed(pendingSearchRunnable, SEARCH_DEBOUNCE_MS);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etHeaderSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                cancelPendingSearch();
                String text = v.getText() != null ? v.getText().toString() : "";
                clearSearchFocus();
                if (searchListener != null) {
                    searchListener.onSearchSubmitted(text);
                }
                return true;
            }
            return false;
        });

        binding.btnHeaderClearSearch.setOnClickListener(v -> {
            cancelPendingSearch();
            suppressSearchWatcher = true;
            binding.etHeaderSearch.setText("");
            suppressSearchWatcher = false;
            binding.btnHeaderClearSearch.setVisibility(View.GONE);
            clearSearchFocus();
            if (searchListener != null) {
                searchListener.onSearchSubmitted("");
            }
        });

        binding.btnHeaderSearchFilter.setOnClickListener(v -> {
            clearSearchFocus();
            if (searchListener != null) {
                searchListener.onFilterClicked();
            }
        });
    }

    public void enableSearch(@Nullable CharSequence hint, @NonNull OnSearchListener listener) {
        this.searchListener = listener;
        binding.headerSearchBar.setVisibility(View.VISIBLE);
        if (hint != null) {
            binding.etHeaderSearch.setHint(hint);
        }
    }

    public void setSearchQuery(@Nullable CharSequence query) {
        cancelPendingSearch();
        String text = query != null ? query.toString() : "";
        suppressSearchWatcher = true;
        binding.etHeaderSearch.setText(text);
        if (!text.isEmpty()) {
            binding.etHeaderSearch.setSelection(text.length());
        }
        suppressSearchWatcher = false;
        binding.btnHeaderClearSearch.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
    }

    @NonNull
    public String getSearchQuery() {
        Editable editable = binding.etHeaderSearch.getText();
        return editable != null ? editable.toString() : "";
    }

    public void setFilterActive(boolean active) {
        binding.viewHeaderFilterActiveDot.setVisibility(active ? View.VISIBLE : View.GONE);
    }

    public void clearSearchFocus() {
        Context ctx = getContext();
        if (ctx != null) {
            InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(binding.etHeaderSearch.getWindowToken(), 0);
            }
        }
        binding.etHeaderSearch.clearFocus();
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

    private void cancelPendingSearch() {
        if (pendingSearchRunnable != null) {
            searchHandler.removeCallbacks(pendingSearchRunnable);
            pendingSearchRunnable = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelPendingSearch();
        super.onDetachedFromWindow();
    }

    public void setTitle(@StringRes int titleRes) {
        setTitle(getContext().getString(titleRes));
    }

    public void setTitle(@Nullable CharSequence title) {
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
