package com.mojahid.to_let.ui.notifications;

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
import com.mojahid.to_let.data.remote.dto.NotificationDto;
import com.mojahid.to_let.databinding.FragmentSimplePageBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.List;

public class NotificationsFragment extends Fragment {

    private FragmentSimplePageBinding binding;
    private NotificationsViewModel viewModel;

    public static NotificationsFragment newInstance() {
        return new NotificationsFragment();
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
        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);
        PageHeaderView.bindBack(binding.pageHeader, this, getString(R.string.notifications_title), null);
        binding.tvEmpty.setText(R.string.notifications_empty);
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
        viewModel.getUnreadCount().observe(getViewLifecycleOwner(), n ->
                binding.pageHeader.setSubtitle(n != null && n > 0
                        ? getString(R.string.notifications_subtitle_unread, n) : null));
        viewModel.getItems().observe(getViewLifecycleOwner(), this::render);
        viewModel.load();
    }

    private void render(@NonNull List<NotificationDto> list) {
        LinearLayout container = binding.listContainer;
        container.removeAllViews();
        binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        if (list.isEmpty()) return;

        boolean anyUnread = false;
        for (NotificationDto n : list) anyUnread |= !n.isRead();
        if (anyUnread && viewModel.canMarkAllRead()) {
            container.addView(UiKit.createButton(requireContext(), getString(R.string.notifications_mark_all_read),
                    UiKit.ButtonStyle.OUTLINE, v -> viewModel.markAllRead()));
        }
        for (NotificationDto n : list) {
            String title = n.isRead() ? n.getTitle() : "● " + n.getTitle();
            String sub = n.getBody() + "\n" + DateTimeUtils.formatRelativeTime(n.getCreatedAt());
            View row = UiKit.createRow(requireContext(), R.drawable.ic_bell, title, sub,
                    v -> viewModel.markRead(n));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = UiKit.dp(requireContext(), 8);
            container.addView(row, lp);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
