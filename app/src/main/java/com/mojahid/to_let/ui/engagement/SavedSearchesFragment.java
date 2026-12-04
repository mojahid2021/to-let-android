package com.mojahid.to_let.ui.engagement;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;
import com.mojahid.to_let.databinding.FragmentEngagementListBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/** The user's saved searches. Tap one to run it or delete it. */
public class SavedSearchesFragment extends Fragment {

    private FragmentEngagementListBinding binding;
    private SavedSearchesViewModel viewModel;

    public static SavedSearchesFragment newInstance() {
        return new SavedSearchesFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentEngagementListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SavedSearchesViewModel.class);
        PageHeaderView.bindBack(binding.pageHeader, this,
                getString(R.string.saved_searches_title), getString(R.string.saved_searches_subtitle));
        binding.tvEmpty.setText(R.string.saved_searches_empty);

        viewModel.getSearches().observe(getViewLifecycleOwner(), this::render);
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoading.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });
        viewModel.load();
    }

    private void render(@NonNull List<SavedSearchDto> searches) {
        binding.listContainer.removeAllViews();
        binding.tvEmpty.setVisibility(searches.isEmpty() ? View.VISIBLE : View.GONE);
        Context ctx = requireContext();
        for (SavedSearchDto search : searches) {
            View row = UiKit.createRow(ctx, R.drawable.ic_search_filled, search.getName(),
                    summary(ctx, search.getCriteria()), v -> showActions(search));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = UiKit.dp(ctx, 10);
            binding.listContainer.addView(row, params);
        }
    }

    private void showActions(@NonNull SavedSearchDto search) {
        SavedSearchDto.Criteria c = search.getCriteria();
        new AlertDialog.Builder(requireContext())
                .setTitle(search.getName())
                .setPositiveButton(R.string.saved_searches_run, (d, w) ->
                        ((AppNavigator) requireActivity()).openSearchResults(
                                c.city, c.propertyType, c.minRent, c.maxRent, c.bedrooms, c.extras()))
                .setNegativeButton(R.string.saved_searches_delete, (d, w) -> viewModel.delete(search.getId()))
                .setNeutralButton(R.string.common_cancel_dialog, null)
                .show();
    }

    private static String summary(@NonNull Context ctx, @NonNull SavedSearchDto.Criteria c) {
        List<String> parts = new ArrayList<>();
        if (c.city != null) parts.add(c.city);
        if (c.propertyType != null) parts.add(c.propertyType);
        if (c.bedrooms != null) parts.add(ctx.getString(R.string.saved_searches_bedrooms, c.bedrooms));
        if (c.minRent != null) {
            parts.add(ctx.getString(R.string.saved_searches_from, DateTimeUtils.formatCurrencyBdt(c.minRent)));
        }
        if (c.maxRent != null) {
            parts.add(ctx.getString(R.string.saved_searches_up_to, DateTimeUtils.formatCurrencyBdt(c.maxRent)));
        }
        return parts.isEmpty() ? ctx.getString(R.string.saved_searches_all_listings) : TextUtils.join(" · ", parts);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
