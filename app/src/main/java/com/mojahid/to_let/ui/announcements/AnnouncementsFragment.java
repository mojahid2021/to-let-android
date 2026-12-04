package com.mojahid.to_let.ui.announcements;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.AnnouncementDto;
import com.mojahid.to_let.databinding.FragmentSimplePageBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

public class AnnouncementsFragment extends Fragment {

    private FragmentSimplePageBinding binding;
    private AnnouncementsViewModel viewModel;

    public static AnnouncementsFragment newInstance() {
        return new AnnouncementsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSimplePageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AnnouncementsViewModel.class);
        PageHeaderView.bindBack(binding.pageHeader, this, getString(R.string.announcements_title), null);
        binding.tvEmpty.setText(R.string.announcements_empty);
        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(viewModel::load);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (!Boolean.TRUE.equals(loading)) binding.swipeRefresh.setRefreshing(false);
            binding.progressLoading.setVisibility(
                    Boolean.TRUE.equals(loading) && binding.listContainer.getChildCount() == 0
                            ? View.VISIBLE : View.GONE);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) binding.alertBanner.showError(msg);
            else binding.alertBanner.hide();
        });
        viewModel.getItems().observe(getViewLifecycleOwner(), list -> {
            LinearLayout container = binding.listContainer;
            container.removeAllViews();
            binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            for (AnnouncementDto a : list) {
                View row = UiKit.createRow(requireContext(), R.drawable.ic_info_circle, a.getTitle(),
                        a.getBody() + "\n" + DateTimeUtils.formatDateShort(a.getPublishedAt()), v -> { });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = UiKit.dp(requireContext(), 8);
                container.addView(row, lp);
            }
        });
        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
