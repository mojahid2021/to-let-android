package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.FragmentLandlordVisitsBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.rental.TourActions;

import java.util.ArrayList;
import java.util.List;

public class LandlordVisitsFragment extends Fragment implements LandlordVisitAdapter.Listener {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_PENDING = 1;
    private static final int FILTER_CONFIRMED = 2;

    private FragmentLandlordVisitsBinding binding;
    private LandlordDashboardViewModel viewModel;
    private AppNavigator navigator;
    private LandlordVisitAdapter adapter;
    private int currentFilter = FILTER_ALL;

    public static LandlordVisitsFragment newInstance() {
        return new LandlordVisitsFragment();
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
        binding = FragmentLandlordVisitsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordDashboardViewModel.class);

        adapter = new LandlordVisitAdapter(this);
        adapter.setCanUpdateStatus(viewModel.canUpdateTourStatus());
        binding.rvVisits.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvVisits.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadDashboard());

        binding.chipAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        binding.chipPending.setOnClickListener(v -> setFilter(FILTER_PENDING));
        binding.chipConfirmed.setOnClickListener(v -> setFilter(FILTER_CONFIRMED));

        viewModel.getTours().observe(getViewLifecycleOwner(), this::renderList);
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (binding != null) {
                binding.swipeRefresh.setRefreshing(Boolean.TRUE.equals(isLoading));
            }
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
                CustomToast.showSuccess(requireContext(), "Updated", msg);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadDashboard();
        }
    }

    private void setFilter(int filter) {
        currentFilter = filter;
        applyChip(binding.chipAll, filter == FILTER_ALL);
        applyChip(binding.chipPending, filter == FILTER_PENDING);
        applyChip(binding.chipConfirmed, filter == FILTER_CONFIRMED);
        renderList(viewModel.getTours().getValue());
    }

    private void applyChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(), selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    private void renderList(@Nullable List<TourDto> source) {
        if (binding == null) return;
        List<TourDto> filtered = new ArrayList<>();
        if (source != null) {
            for (TourDto t : source) {
                if (currentFilter == FILTER_ALL) {
                    filtered.add(t);
                } else if (currentFilter == FILTER_PENDING && "PENDING".equalsIgnoreCase(t.getStatus())) {
                    filtered.add(t);
                } else if (currentFilter == FILTER_CONFIRMED && "CONFIRMED".equalsIgnoreCase(t.getStatus())) {
                    filtered.add(t);
                }
            }
        }
        adapter.submitList(filtered);
        binding.layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvVisits.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onConfirmVisit(@NonNull TourDto tour) {
        if (tour.getId() != null) {
            viewModel.updateTourStatus(tour.getId(), "CONFIRMED");
        }
    }

    @Override
    public void onDeclineVisit(@NonNull TourDto tour) {
        if (tour.getId() != null) {
            viewModel.updateTourStatus(tour.getId(), "DECLINED");
        }
    }

    @Override
    public void onRescheduleTour(@NonNull TourDto tour) {
        TourActions.reschedule(requireContext(), tour, viewModel::loadDashboard);
    }

    @Override
    public void onMessageTenant(@NonNull TourDto tour) {
        String propId = tour.getPropertyId() != null ? tour.getPropertyId() : "";
        String propTitle = resolvePropertyTitle(propId);
        viewModel.findExistingThreadId(propId, tour.getTenantId(), threadId -> {
            if (!isAdded()) return;
            if (threadId != null && navigator != null) {
                navigator.openChatByThread(threadId, propId, propTitle);
            } else {
                CustomToast.showInfo(
                        requireContext(),
                        "No messages yet",
                        "This tenant hasn't started an inquiry thread for " + propTitle + " yet."
                );
            }
        });
    }

    @NonNull
    @Override
    public String resolvePropertyTitle(@NonNull String propertyId) {
        return viewModel.getPropertyTitle(propertyId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
