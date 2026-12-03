package com.mojahid.to_let.ui.saved;

import android.widget.Button;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentSavedHomesBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.List;
import java.util.function.Function;

/**
 * Saved tab (website /saved): the homes the user has hearted, compared side by side. Saved ids stay on this
 * device; the details come from the API.
 */
public class SavedHomesFragment extends Fragment {

    private static final int LABEL_WIDTH_DP = 120;
    private static final int HOME_WIDTH_DP = 200;

    private FragmentSavedHomesBinding binding;
    private SavedHomesViewModel viewModel;
    private boolean loading = false;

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

        Button browse = UiKit.createButton(requireContext(),
                getString(R.string.saved_btn_browse), UiKit.ButtonStyle.PRIMARY,
                v -> ((AppNavigator) requireActivity()).switchShellTab(MainShellFragment.TAB_EXPLORE));
        binding.savedBrowseSlot.addView(browse);
        bindHeader();

        viewModel.getHomes().observe(getViewLifecycleOwner(), this::renderHomes);
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            loading = Boolean.TRUE.equals(isLoading);
            binding.progressSaved.setVisibility(loading ? View.VISIBLE : View.GONE);
            updateEmptyState(viewModel.getHomes().getValue());
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        bindHeader();
        // Saved ids can change on another tab (heart on a building); reload each time the tab shows.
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

    private void renderHomes(@Nullable List<PropertyDto> homes) {
        if (binding == null) return;
        boolean hasHomes = homes != null && !homes.isEmpty();
        binding.scrollSavedTable.setVisibility(hasHomes ? View.VISIBLE : View.GONE);
        if (hasHomes) {
            buildTable(homes);
        } else {
            binding.savedTable.removeAllViews();
        }
        updateEmptyState(homes);
    }

    private void updateEmptyState(@Nullable List<PropertyDto> homes) {
        if (binding == null) return;
        boolean empty = !loading && (homes == null || homes.isEmpty());
        binding.layoutSavedEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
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

        addComparisonRow(table, R.string.saved_row_type, homes, PropertyDto::getPropertyType);
        addComparisonRow(table, R.string.saved_row_city, homes, PropertyDto::getCity);
        addComparisonRow(table, R.string.saved_row_address, homes, PropertyDto::getAddress);
        addComparisonRow(table, R.string.saved_row_floors, homes,
                p -> String.valueOf(p.getTotalFloors()));
        addComparisonRow(table, R.string.saved_row_available, homes,
                p -> String.valueOf(p.getAvailableFlatCount()));
        addComparisonRow(table, R.string.saved_row_rent, homes, p -> rentText(ctx, p));

        // Last row: a link into each home (website "View & book").
        table.addView(divider(ctx));
        LinearLayout linkRow = tableRow();
        linkRow.addView(labelCell(getString(R.string.saved_row_book)));
        for (PropertyDto home : homes) {
            TextView link = valueCell(getString(R.string.saved_row_view));
            TextViewCompat.setTextAppearance(link, R.style.ToLetTextLink);
            link.setOnClickListener(v -> ((AppNavigator) requireActivity()).openBuildingDetail(home.getId()));
            linkRow.addView(link);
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
        TextView cell = new TextView(requireContext());
        cell.setText(text);
        TextViewCompat.setTextAppearance(cell, R.style.ToLetTextCaption);
        cell.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(requireContext(), LABEL_WIDTH_DP),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        cell.setPadding(0, UiKit.dp(requireContext(), 12), UiKit.dp(requireContext(), 12), UiKit.dp(requireContext(), 12));
        return cell;
    }

    private TextView valueCell(@NonNull String text) {
        TextView cell = new TextView(requireContext());
        cell.setText(text);
        TextViewCompat.setTextAppearance(cell, R.style.ToLetTextBody);
        cell.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(requireContext(), HOME_WIDTH_DP),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        int pad = UiKit.dp(requireContext(), 12);
        cell.setPadding(pad, pad, pad, pad);
        return cell;
    }

    private View homeHeaderCell(@NonNull PropertyDto home) {
        Context ctx = requireContext();
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(ctx, HOME_WIDTH_DP),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        int pad = UiKit.dp(ctx, 12);
        cell.setPadding(pad, 0, pad, pad);

        FrameLayout photo = new FrameLayout(ctx);
        photo.setBackgroundResource(R.drawable.bg_photo_placeholder);
        LinearLayout.LayoutParams photoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 130));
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
        heart.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.favorite_heart));
        heart.setBackgroundResource(R.drawable.bg_heart_glass_circle);
        heart.setContentDescription(getString(R.string.saved_remove, home.getTitle()));
        heart.setOnClickListener(v -> viewModel.remove(home.getId()));
        FrameLayout.LayoutParams heartParams = new FrameLayout.LayoutParams(
                UiKit.dp(ctx, 36), UiKit.dp(ctx, 36), Gravity.TOP | Gravity.END);
        heartParams.setMargins(0, UiKit.dp(ctx, 8), UiKit.dp(ctx, 8), 0);
        photo.addView(heart, heartParams);

        TextView title = new TextView(ctx);
        title.setText(home.getTitle());
        TextViewCompat.setTextAppearance(title, R.style.ToLetTextSectionLabel);
        title.setOnClickListener(v -> ((AppNavigator) requireActivity()).openBuildingDetail(home.getId()));
        title.setPadding(0, UiKit.dp(ctx, 10), 0, 0);
        cell.addView(title);
        return cell;
    }

    private View divider(@NonNull Context ctx) {
        View line = new View(ctx);
        line.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_default));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 1)));
        return line;
    }

    private static String rentText(@NonNull Context ctx, @NonNull PropertyDto home) {
        double min = Double.POSITIVE_INFINITY;
        if (home.getFlats() != null) {
            for (FlatDto flat : home.getFlats()) {
                min = Math.min(min, flat.getRentAmount());
            }
        }
        if (min == Double.POSITIVE_INFINITY) {
            return ctx.getString(R.string.dashboard_figure_empty);
        }
        return ctx.getString(R.string.saved_rent_per_month, DateTimeUtils.formatCurrencyBdt(min));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
