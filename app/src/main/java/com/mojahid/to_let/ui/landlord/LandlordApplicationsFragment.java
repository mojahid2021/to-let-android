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
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.databinding.FragmentLandlordApplicationsBinding;
import com.mojahid.to_let.ui.AppNavigator;

import java.util.ArrayList;
import java.util.List;

public class LandlordApplicationsFragment extends Fragment {

    private FragmentLandlordApplicationsBinding binding;
    private LandlordDashboardViewModel viewModel;
    private AppNavigator navigator;
    private LandlordApplicationAdapter adapter;
    private boolean pendingOnlyFilter = false;

    public static LandlordApplicationsFragment newInstance() {
        return new LandlordApplicationsFragment();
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
        binding = FragmentLandlordApplicationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordDashboardViewModel.class);

        adapter = new LandlordApplicationAdapter(booking -> {
            if (navigator != null) navigator.openApplicationReview(booking);
        });
        binding.rvApplications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvApplications.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadDashboard());

        binding.chipAll.setOnClickListener(v -> setFilter(false));
        binding.chipPending.setOnClickListener(v -> setFilter(true));

        viewModel.getBookings().observe(getViewLifecycleOwner(), this::renderList);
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
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadDashboard();
        }
    }

    private void setFilter(boolean pendingOnly) {
        pendingOnlyFilter = pendingOnly;
        applyChip(binding.chipAll, !pendingOnly);
        applyChip(binding.chipPending, pendingOnly);
        renderList(viewModel.getBookings().getValue());
    }

    private void applyChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(), selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    private void renderList(@Nullable List<BookingDto> source) {
        if (binding == null) return;
        List<BookingDto> filtered = new ArrayList<>();
        if (source != null) {
            for (BookingDto b : source) {
                if (!pendingOnlyFilter || "PENDING".equalsIgnoreCase(b.getStatus())) {
                    filtered.add(b);
                }
            }
        }
        adapter.submitList(filtered);
        binding.layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvApplications.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
