package com.mojahid.to_let.ui.tenant.visits;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.FragmentTenantVisitsBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.rental.TourActions;

public class TenantVisitsFragment extends Fragment implements TenantVisitsAdapter.Listener {

    private FragmentTenantVisitsBinding binding;
    private TenantVisitsViewModel viewModel;
    private AppNavigator navigator;
    private TenantVisitsAdapter adapter;

    public static TenantVisitsFragment newInstance() {
        return new TenantVisitsFragment();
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
        binding = FragmentTenantVisitsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TenantVisitsViewModel.class);

        adapter = new TenantVisitsAdapter(this);
        binding.rvVisits.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvVisits.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadMyTours());

        binding.tabUpcoming.setOnClickListener(v -> {
            viewModel.setTab(TenantVisitsViewModel.TAB_UPCOMING);
            updateTabUi(TenantVisitsViewModel.TAB_UPCOMING);
        });
        binding.tabPast.setOnClickListener(v -> {
            viewModel.setTab(TenantVisitsViewModel.TAB_PAST);
            updateTabUi(TenantVisitsViewModel.TAB_PAST);
        });
        binding.tabCancelled.setOnClickListener(v -> {
            viewModel.setTab(TenantVisitsViewModel.TAB_CANCELLED);
            updateTabUi(TenantVisitsViewModel.TAB_CANCELLED);
        });

        observeViewModel();
        updateTabUi(viewModel.getCurrentTab());
        viewModel.loadMyTours();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadMyTours();
        }
    }

    private void updateTabUi(int activeTab) {
        binding.tabUpcoming.setBackgroundResource(activeTab == 0 ? R.drawable.bg_chip_selected : 0);
        binding.tabUpcoming.setTextColor(ContextCompat.getColor(
                requireContext(), activeTab == 0 ? R.color.brand_on_primary : R.color.text_secondary
        ));
        binding.tabPast.setBackgroundResource(activeTab == 1 ? R.drawable.bg_chip_selected : 0);
        binding.tabPast.setTextColor(ContextCompat.getColor(
                requireContext(), activeTab == 1 ? R.color.brand_on_primary : R.color.text_secondary
        ));
        binding.tabCancelled.setBackgroundResource(activeTab == 2 ? R.drawable.bg_chip_selected : 0);
        binding.tabCancelled.setTextColor(ContextCompat.getColor(
                requireContext(), activeTab == 2 ? R.color.brand_on_primary : R.color.text_secondary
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
                CustomToast.showInfo(requireContext(), "Visit updated", msg);
            }
        });

        viewModel.getFilteredTours().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmpty.setVisibility(
                    list.isEmpty() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())
                            ? View.VISIBLE
                            : View.GONE
            );
        });
    }

    @Override
    public void onCancelTour(@NonNull TourDto tour) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel visit request?")
                .setMessage("Are you sure you want to cancel this scheduled visit?")
                .setPositiveButton("Cancel visit", (d, w) -> viewModel.cancelTour(tour.getId()))
                .setNegativeButton("Keep", null)
                .show();
    }

    @Override
    public void onRescheduleTour(@NonNull TourDto tour) {
        TourActions.reschedule(requireContext(), tour, viewModel::loadMyTours);
    }

    @Override
    public void onOpenBuilding(@NonNull TourDto tour) {
        if (navigator != null && tour.getPropertyId() != null) {
            navigator.openBuildingDetail(tour.getPropertyId());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
