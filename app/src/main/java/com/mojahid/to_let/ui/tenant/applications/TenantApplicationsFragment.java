package com.mojahid.to_let.ui.tenant.applications;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.databinding.FragmentTenantApplicationsBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;

public class TenantApplicationsFragment extends Fragment implements TenantApplicationsAdapter.Listener {

    private FragmentTenantApplicationsBinding binding;
    private TenantApplicationsViewModel viewModel;
    private AppNavigator navigator;
    private TenantApplicationsAdapter adapter;

    public static TenantApplicationsFragment newInstance() {
        return new TenantApplicationsFragment();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentTenantApplicationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TenantApplicationsViewModel.class);

        adapter = new TenantApplicationsAdapter(this);
        binding.rvApplications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvApplications.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadMyBookings());

        binding.chipAll.setOnClickListener(v -> {
            viewModel.setFilter(TenantApplicationsViewModel.FILTER_ALL);
            updateFilterUi(TenantApplicationsViewModel.FILTER_ALL);
        });
        binding.chipOpen.setOnClickListener(v -> {
            viewModel.setFilter(TenantApplicationsViewModel.FILTER_OPEN);
            updateFilterUi(TenantApplicationsViewModel.FILTER_OPEN);
        });
        binding.chipClosed.setOnClickListener(v -> {
            viewModel.setFilter(TenantApplicationsViewModel.FILTER_CLOSED);
            updateFilterUi(TenantApplicationsViewModel.FILTER_CLOSED);
        });

        observeViewModel();
        updateFilterUi(viewModel.getCurrentFilter());
        viewModel.loadMyBookings();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadMyBookings();
        }
    }

    private void updateFilterUi(int filter) {
        applyChip(binding.chipAll, filter == TenantApplicationsViewModel.FILTER_ALL);
        applyChip(binding.chipOpen, filter == TenantApplicationsViewModel.FILTER_OPEN);
        applyChip(binding.chipClosed, filter == TenantApplicationsViewModel.FILTER_CLOSED);
    }

    private void applyChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            if (!loading) {
                binding.swipeRefresh.setRefreshing(false);
            }
            binding.progressLoading.setVisibility(
                    loading && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getActionSuccess().observe(getViewLifecycleOwner(), event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                CustomToast.showInfo(requireContext(), "Application updated", msg);
            }
        });

        viewModel.getGroups().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmpty.setVisibility(
                    list.isEmpty() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())
                            ? View.VISIBLE
                            : View.GONE
            );
        });
    }

    @Override
    public void onViewStatus(@NonNull TenantApplicationsViewModel.ApplicationGroup group) {
        if (navigator != null) {
            navigator.openApplicationDetail(group.rows);
        }
    }

    @Override
    public void onCancelGroup(@NonNull TenantApplicationsViewModel.ApplicationGroup group) {
        if (group.rows.size() > 1) {
            if (navigator != null) {
                navigator.openApplicationDetail(group.rows);
            }
            return;
        }
        BookingDto target = group.primary();
        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel application?")
                .setMessage("Are you sure you want to cancel your application for this flat?")
                .setPositiveButton("Cancel application", (d, w) -> viewModel.cancelBookingRow(target.getId()))
                .setNegativeButton("Keep", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
