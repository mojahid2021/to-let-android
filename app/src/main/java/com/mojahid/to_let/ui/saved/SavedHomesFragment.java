package com.mojahid.to_let.ui.saved;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentSavedHomesBinding;
import com.mojahid.to_let.databinding.ViewSavedHeroBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * Saved / Favourite Homes tab: displays a modern shortlist summary, browsable property cards,
 * quick availability filter, and a side-by-side comparison mode.
 */
public class SavedHomesFragment extends Fragment {

    private static final int LABEL_WIDTH_DP = 112;
    private static final int HOME_WIDTH_DP = 186;

    private FragmentSavedHomesBinding binding;
    private SavedHomesViewModel viewModel;
    private SavedPropertyAdapter adapter;
    private List<PropertyDto> allHomes = Collections.emptyList();
    private boolean loading = false;
    private boolean compareMode = false;
    private boolean availableOnly = false;

    public static SavedHomesFragment newInstance() {
        return new SavedHomesFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentSavedHomesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SavedHomesViewModel.class);

        Context ctx = requireContext();
        Button browse = UiKit.createButton(ctx,
                getString(R.string.saved_btn_browse), UiKit.ButtonStyle.PRIMARY,
                v -> openExplore());
        binding.savedBrowseSlot.addView(browse);

        adapter = new SavedPropertyAdapter(new SavedPropertyAdapter.Listener() {
            @Override
            public void onOpen(@NonNull PropertyDto property) {
                openBuilding(property.getId());
            }

            @Override
            public void onRemove(@NonNull PropertyDto property) {
                if (property.getId() != null) {
                    viewModel.remove(property.getId());
                }
            }
        });
        binding.recyclerSaved.setLayoutManager(new LinearLayoutManager(ctx));
        binding.recyclerSaved.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary, R.color.cta_mint);
        binding.swipeRefresh.setOnRefreshListener(() -> {
            viewModel.clearError();
            binding.alertBanner.hide();
            viewModel.load();
        });

        UiKit.attachPressScale(binding.heroSaved.btnHeroExplore);
        binding.heroSaved.btnHeroExplore.setOnClickListener(v -> openExplore());

        UiKit.attachPressScale(binding.btnTabCards);
        UiKit.attachPressScale(binding.btnTabCompare);
        binding.btnTabCards.setOnClickListener(v -> selectViewMode(false));
        binding.btnTabCompare.setOnClickListener(v -> selectViewMode(true));

        UiKit.attachPressScale(binding.chipAvailableOnly);
        binding.chipAvailableOnly.setOnClickListener(v -> {
            availableOnly = !availableOnly;
            syncFilterChipUi();
            renderContent();
        });

        UiKit.attachPressScale(binding.btnClearAll);
        binding.btnClearAll.setOnClickListener(v -> confirmClearAll());

        UiKit.attachPressScale(binding.btnShowAllSaved);
        binding.btnShowAllSaved.setOnClickListener(v -> {
            availableOnly = false;
            syncFilterChipUi();
            renderContent();
        });

        bindHeader();
        syncSegmentUi();
        syncFilterChipUi();

        viewModel.getHomes().observe(getViewLifecycleOwner(), homes -> {
            allHomes = homes != null ? homes : Collections.emptyList();
            renderContent();
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            loading = Boolean.TRUE.equals(isLoading);
            if (!loading) {
                binding.swipeRefresh.setRefreshing(false);
            }
            boolean showSpinner = loading && allHomes.isEmpty() && !binding.swipeRefresh.isRefreshing();
            binding.progressSaved.setVisibility(showSpinner ? View.VISIBLE : View.GONE);
            updateEmptyVisibility();
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), err -> {
            if (binding == null) return;
            if (err != null && !err.trim().isEmpty()) {
                binding.alertBanner.showError(err);
            } else {
                binding.alertBanner.hide();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        bindHeader();
        if (viewModel != null) {
            viewModel.load();
        }
    }

    private void bindHeader() {
        if (binding == null) return;
        PageHeaderView.bindTab(
                binding.pageHeader,
                this,
                getString(R.string.saved_title),
                getString(R.string.header_saved_subtitle)
        );
    }

    private void selectViewMode(boolean compare) {
        if (compareMode == compare) return;
        compareMode = compare;
        syncSegmentUi();
        renderModePanels(filterHomes());
    }

    private void syncSegmentUi() {
        if (binding == null) return;
        styleSegment(binding.btnTabCards, !compareMode);
        styleSegment(binding.btnTabCompare, compareMode);
    }

    private void styleSegment(@NonNull TextView tab, boolean selected) {
        Context ctx = requireContext();
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_seg_selected);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        } else {
            tab.setBackgroundResource(0);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        }
    }

    private void syncFilterChipUi() {
        if (binding == null) return;
        Context ctx = requireContext();
        if (availableOnly) {
            binding.chipAvailableOnly.setBackgroundResource(R.drawable.bg_chip_selected);
            binding.chipAvailableOnly.setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary));
        } else {
            binding.chipAvailableOnly.setBackgroundResource(R.drawable.bg_bill_chip_outlined);
            binding.chipAvailableOnly.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        }
    }

    private void renderContent() {
        if (binding == null) return;
        boolean hasAny = !allHomes.isEmpty();
        binding.layoutSavedContent.setVisibility(hasAny ? View.VISIBLE : View.GONE);
        updateEmptyVisibility();

        if (!hasAny) {
            adapter.submitList(Collections.emptyList());
            binding.savedTable.removeAllViews();
            return;
        }

        bindHero(allHomes);
        List<PropertyDto> filtered = filterHomes();
        binding.tvFilterCount.setText(getString(R.string.saved_showing_count, filtered.size(), allHomes.size()));
        renderModePanels(filtered);
    }

    private void updateEmptyVisibility() {
        if (binding == null) return;
        boolean empty = !loading && allHomes.isEmpty();
        binding.layoutSavedEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void renderModePanels(@NonNull List<PropertyDto> filtered) {
        if (binding == null) return;
        boolean filterEmpty = !allHomes.isEmpty() && filtered.isEmpty();
        binding.layoutFilterEmpty.setVisibility(filterEmpty ? View.VISIBLE : View.GONE);
        if (filterEmpty) {
            binding.recyclerSaved.setVisibility(View.GONE);
            binding.cardCompareTable.setVisibility(View.GONE);
            return;
        }

        if (compareMode) {
            binding.recyclerSaved.setVisibility(View.GONE);
            binding.cardCompareTable.setVisibility(View.VISIBLE);
            buildTable(filtered);
        } else {
            binding.cardCompareTable.setVisibility(View.GONE);
            binding.recyclerSaved.setVisibility(View.VISIBLE);
            adapter.submitList(filtered);
        }
    }

    @NonNull
    private List<PropertyDto> filterHomes() {
        if (!availableOnly) {
            return allHomes;
        }
        List<PropertyDto> result = new ArrayList<>();
        for (PropertyDto home : allHomes) {
            if (isPropertyAvailable(home)) {
                result.add(home);
            }
        }
        return result;
    }

    private void bindHero(@NonNull List<PropertyDto> homes) {
        ViewSavedHeroBinding h = binding.heroSaved;
        Context ctx = requireContext();

        int count = homes.size();
        h.tvHeroMetricValue.setText(getResources().getQuantityString(R.plurals.saved_hero_count, count, count));

        int availableFlats = 0;
        double lowestRent = Double.POSITIVE_INFINITY;
        String lowestCurrency = null;
        Set<String> areas = new LinkedHashSet<>();

        for (PropertyDto home : homes) {
            availableFlats += home.getAvailableFlatCount();

            String area = nonEmpty(home.getArea());
            String city = nonEmpty(home.getCity());
            if (area != null) {
                areas.add(area);
            } else if (city != null) {
                areas.add(city);
            }

            if (home.getFlats() != null) {
                for (FlatDto flat : home.getFlats()) {
                    if (flat.getRentAmount() > 0 && flat.getRentAmount() < lowestRent) {
                        lowestRent = flat.getRentAmount();
                        lowestCurrency = nonEmpty(flat.getCurrency()) != null
                                ? flat.getCurrency() : home.getCurrency();
                    }
                }
            }
            if (home.getMinRent() != null && home.getMinRent() > 0 && home.getMinRent() < lowestRent) {
                lowestRent = home.getMinRent();
                lowestCurrency = home.getCurrency();
            }
        }

        if (!areas.isEmpty()) {
            List<String> areaList = new ArrayList<>(areas);
            List<String> preview = areaList.size() > 3 ? areaList.subList(0, 3) : areaList;
            h.tvHeroMetricSub.setText(getString(R.string.saved_hero_sub_areas, TextUtils.join(", ", preview)));
        } else {
            h.tvHeroMetricSub.setText(R.string.saved_hero_sub_default);
        }

        h.tvStatAvailable.setText(String.valueOf(availableFlats));
        h.tvStatLowest.setText(lowestRent == Double.POSITIVE_INFINITY
                ? getString(R.string.dashboard_figure_empty)
                : getString(R.string.saved_rent_per_month, DateTimeUtils.formatCurrency(lowestRent, lowestCurrency)));
        int areaCount = areas.size();
        h.tvStatAreas.setText(areaCount > 0
                ? ctx.getResources().getQuantityString(R.plurals.saved_areas_count, areaCount, areaCount)
                : getString(R.string.dashboard_figure_empty));
    }

    private void confirmClearAll() {
        if (allHomes.isEmpty()) return;
        new AlertDialog.Builder(requireContext(), R.style.ToLetAlertDialog)
                .setTitle(R.string.saved_clear_title)
                .setMessage(getString(R.string.saved_clear_message, allHomes.size()))
                .setNegativeButton(R.string.common_cancel_dialog, null)
                .setPositiveButton(R.string.saved_clear_confirm, (d, which) -> {
                    availableOnly = false;
                    syncFilterChipUi();
                    viewModel.clearAll();
                })
                .show();
    }

    private void buildTable(@NonNull List<PropertyDto> homes) {
        LinearLayout table = binding.savedTable;
        table.removeAllViews();
        Context ctx = requireContext();

        LinearLayout header = tableRow();
        header.addView(labelCell(""));
        for (PropertyDto home : homes) {
            header.addView(homeHeaderCell(home));
        }
        table.addView(header);

        addComparisonRow(table, R.string.saved_row_status, homes,
                p -> isPropertyAvailable(p) ? getString(R.string.status_available) : getString(R.string.status_unavailable));
        addComparisonRow(table, R.string.saved_row_type, homes,
                p -> PropertyCardBinder.formatPropertyType(ctx, p.getPropertyType()));
        addComparisonRow(table, R.string.saved_row_city, homes,
                p -> valueOrDash(ctx, p.getCity()));
        addComparisonRow(table, R.string.saved_row_address, homes,
                p -> valueOrDash(ctx, p.getAddress()));
        addComparisonRow(table, R.string.saved_row_floors, homes,
                p -> p.getTotalFloors() > 0 ? String.valueOf(p.getTotalFloors()) : ctx.getString(R.string.dashboard_figure_empty));
        addComparisonRow(table, R.string.saved_row_available, homes,
                p -> String.valueOf(p.getAvailableFlatCount()));
        addComparisonRow(table, R.string.saved_row_rent, homes,
                p -> rentText(ctx, p));
        addComparisonRow(table, R.string.saved_row_furnishing, homes,
                p -> formatFurnishingOrDash(ctx, p.getFurnishing()));

        table.addView(divider(ctx));
        LinearLayout linkRow = tableRow();
        linkRow.setGravity(Gravity.CENTER_VERTICAL);
        linkRow.addView(labelCell(getString(R.string.saved_row_book)));
        for (PropertyDto home : homes) {
            FrameLayout wrap = new FrameLayout(ctx);
            wrap.setLayoutParams(new LinearLayout.LayoutParams(
                    UiKit.dp(ctx, HOME_WIDTH_DP), LinearLayout.LayoutParams.WRAP_CONTENT));
            int pad = UiKit.dp(ctx, 10);
            wrap.setPadding(pad, UiKit.dp(ctx, 12), pad, UiKit.dp(ctx, 4));

            TextView pill = new TextView(ctx);
            pill.setText(R.string.saved_card_view_book);
            pill.setBackgroundResource(R.drawable.bg_pill_blue);
            pill.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
            pill.setTypeface(ResourcesCompat.getFont(ctx, R.font.archivo_bold));
            pill.setTextSize(12f);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 8), UiKit.dp(ctx, 14), UiKit.dp(ctx, 8));
            pill.setClickable(true);
            pill.setFocusable(true);
            UiKit.attachPressScale(pill);
            pill.setOnClickListener(v -> openBuilding(home.getId()));

            wrap.addView(pill, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
            linkRow.addView(wrap);
        }
        table.addView(linkRow);
    }

    private void addComparisonRow(
            @NonNull LinearLayout table,
            int labelRes,
            @NonNull List<PropertyDto> homes,
            @NonNull Function<PropertyDto, String> value
    ) {
        table.addView(divider(requireContext()));
        LinearLayout row = tableRow();
        row.addView(labelCell(getString(labelRes)));
        for (PropertyDto home : homes) {
            row.addView(valueCell(value.apply(home)));
        }
        table.addView(row);
    }

    private LinearLayout tableRow() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        return row;
    }

    private TextView labelCell(@NonNull String text) {
        Context ctx = requireContext();
        TextView cell = new TextView(ctx);
        cell.setText(text);
        TextViewCompat.setTextAppearance(cell, R.style.ToLetTextCaption);
        cell.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                UiKit.dp(ctx, LABEL_WIDTH_DP), LinearLayout.LayoutParams.WRAP_CONTENT));
        cell.setPadding(0, UiKit.dp(ctx, 11), UiKit.dp(ctx, 10), UiKit.dp(ctx, 11));
        return cell;
    }

    private TextView valueCell(@NonNull String text) {
        Context ctx = requireContext();
        TextView cell = new TextView(ctx);
        cell.setText(text);
        TextViewCompat.setTextAppearance(cell, R.style.ToLetTextBody);
        cell.setTextSize(13f);
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                UiKit.dp(ctx, HOME_WIDTH_DP), LinearLayout.LayoutParams.WRAP_CONTENT));
        int padH = UiKit.dp(ctx, 10);
        int padV = UiKit.dp(ctx, 11);
        cell.setPadding(padH, padV, padH, padV);
        return cell;
    }

    private View homeHeaderCell(@NonNull PropertyDto home) {
        Context ctx = requireContext();
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                UiKit.dp(ctx, HOME_WIDTH_DP), LinearLayout.LayoutParams.WRAP_CONTENT));
        int pad = UiKit.dp(ctx, 10);
        cell.setPadding(pad, 0, pad, UiKit.dp(ctx, 12));

        FrameLayout photo = new FrameLayout(ctx);
        photo.setBackgroundResource(R.drawable.bg_search_card_photo);
        photo.setClipToOutline(true);
        LinearLayout.LayoutParams photoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 112));
        cell.addView(photo, photoParams);

        ImageView image = new ImageView(ctx);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (home.getImages() != null && !home.getImages().isEmpty()) {
            ImageLoader.loadMediaKey(image, home.getImages().get(0));
        }
        photo.addView(image, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ImageButton heart = new ImageButton(ctx);
        heart.setImageResource(R.drawable.ic_heart_filled);
        heart.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.home_heart_saved));
        heart.setBackgroundResource(R.drawable.bg_heart_glass_circle);
        int hp = UiKit.dp(ctx, 7);
        heart.setPadding(hp, hp, hp, hp);
        heart.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        heart.setContentDescription(getString(R.string.saved_remove, home.getTitle()));
        UiKit.attachPressScale(heart);
        heart.setOnClickListener(v -> {
            if (home.getId() != null) {
                viewModel.remove(home.getId());
            }
        });
        FrameLayout.LayoutParams heartParams = new FrameLayout.LayoutParams(
                UiKit.dp(ctx, 32), UiKit.dp(ctx, 32), Gravity.TOP | Gravity.END);
        heartParams.setMargins(0, UiKit.dp(ctx, 7), UiKit.dp(ctx, 7), 0);
        photo.addView(heart, heartParams);

        TextView title = new TextView(ctx);
        title.setText(home.getTitle());
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextViewCompat.setTextAppearance(title, R.style.ToLetTextSectionLabel);
        title.setTextSize(13.5f);
        title.setOnClickListener(v -> openBuilding(home.getId()));
        title.setPadding(0, UiKit.dp(ctx, 8), 0, 0);
        cell.addView(title);
        return cell;
    }

    private View divider(@NonNull Context ctx) {
        View line = new View(ctx);
        line.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 1)));
        return line;
    }

    private void openExplore() {
        if (getActivity() instanceof AppNavigator) {
            ((AppNavigator) getActivity()).switchShellTab(MainShellFragment.TAB_EXPLORE);
        }
    }

    private void openBuilding(@Nullable String propertyId) {
        if (propertyId != null && getActivity() instanceof AppNavigator) {
            ((AppNavigator) getActivity()).openBuildingDetail(propertyId);
        }
    }

    private static boolean isPropertyAvailable(@NonNull PropertyDto item) {
        if (item.getAvailableFlatCount() > 0) {
            return true;
        }
        String status = item.getStatus();
        if (status != null && !status.trim().isEmpty()) {
            return "AVAILABLE".equalsIgnoreCase(status.trim());
        }
        return item.isAvailable();
    }

    @Nullable
    private static String nonEmpty(@Nullable String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @NonNull
    private static String valueOrDash(@NonNull Context ctx, @Nullable String value) {
        String clean = nonEmpty(value);
        return clean != null ? clean : ctx.getString(R.string.dashboard_figure_empty);
    }

    @NonNull
    private static String formatFurnishingOrDash(@NonNull Context ctx, @Nullable String raw) {
        String clean = nonEmpty(raw);
        if (clean == null) return ctx.getString(R.string.dashboard_figure_empty);
        String[] tokens = clean.replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(token.charAt(0)));
            if (token.length() > 1) {
                sb.append(token.substring(1).toLowerCase(Locale.US));
            }
        }
        return sb.length() > 0 ? sb.toString() : ctx.getString(R.string.dashboard_figure_empty);
    }

    @NonNull
    private static String rentText(@NonNull Context ctx, @NonNull PropertyDto home) {
        double min = Double.POSITIVE_INFINITY;
        String currency = home.getCurrency();
        if (home.getFlats() != null) {
            for (FlatDto flat : home.getFlats()) {
                if (flat.getRentAmount() > 0 && flat.getRentAmount() < min) {
                    min = flat.getRentAmount();
                    if (flat.getCurrency() != null && !flat.getCurrency().trim().isEmpty()) {
                        currency = flat.getCurrency();
                    }
                }
            }
        }
        if (min == Double.POSITIVE_INFINITY && home.getMinRent() != null && home.getMinRent() > 0) {
            min = home.getMinRent();
        }
        if (min == Double.POSITIVE_INFINITY) {
            return ctx.getString(R.string.dashboard_figure_empty);
        }
        return ctx.getString(R.string.saved_rent_per_month, DateTimeUtils.formatCurrency(min, currency));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
