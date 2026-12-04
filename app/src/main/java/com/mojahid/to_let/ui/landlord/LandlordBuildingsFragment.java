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
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentLandlordBuildingsBinding;
import com.mojahid.to_let.ui.AppNavigator;

import java.util.ArrayList;
import java.util.List;

public class LandlordBuildingsFragment extends Fragment {

    private FragmentLandlordBuildingsBinding binding;
    private LandlordDashboardViewModel viewModel;
    private AppNavigator navigator;
    private LandlordBuildingAdapter adapter;
    private boolean freeOnlyFilter = false;

    public static LandlordBuildingsFragment newInstance() {
        return new LandlordBuildingsFragment();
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
        binding = FragmentLandlordBuildingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordDashboardViewModel.class);

        adapter = new LandlordBuildingAdapter(new LandlordBuildingAdapter.OnBuildingClickListener() {
            @Override
            public void onEditBuilding(@NonNull PropertyDto property) {
                if (navigator != null) navigator.openBuildingEditor(property);
            }

            @Override
            public void onToggleListing(@NonNull PropertyDto property) {
                toggleListing(property);
            }
        });
        adapter.setCanToggleListing(((ToLetApplication) requireActivity().getApplication()).getSessionManager()
                .hasPermission(PermissionConstants.PROPERTY_LISTING_UPDATE));
        binding.rvBuildings.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBuildings.setAdapter(adapter);

        binding.btnAddBuilding.setVisibility(viewModel.canCreateProperty() ? View.VISIBLE : View.GONE);
        binding.btnAddBuilding.setOnClickListener(v -> {
            if (navigator != null) navigator.openBuildingEditor(null);
        });

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadDashboard());

        binding.chipAll.setOnClickListener(v -> setFilter(false));
        binding.chipFreeOnly.setOnClickListener(v -> setFilter(true));

        viewModel.getProperties().observe(getViewLifecycleOwner(), this::renderList);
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

    private void toggleListing(@NonNull PropertyDto property) {
        boolean pause = "AVAILABLE".equalsIgnoreCase(property.getStatus());
        ((ToLetApplication) requireActivity().getApplication()).getPropertyRepository().setListingState(
                property.getId(), pause ? "PAUSED" : "PUBLISHED", result -> {
                    if (binding == null) return;
                    if (result.isSuccess()) {
                        CustomToast.showSuccess(requireContext(), getString(
                                pause ? R.string.listing_paused_done : R.string.listing_published_done));
                        viewModel.loadDashboard();
                    } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        binding.alertBanner.showError(result.getMessage());
                    }
                });
    }

    private void setFilter(boolean freeOnly) {
        freeOnlyFilter = freeOnly;
        applyChip(binding.chipAll, !freeOnly);
        applyChip(binding.chipFreeOnly, freeOnly);
        renderList(viewModel.getProperties().getValue());
    }

    private void applyChip(@NonNull TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(), selected ? R.color.brand_on_primary : R.color.text_primary
        ));
    }

    private void renderList(@Nullable List<PropertyDto> source) {
        if (binding == null) return;
        List<PropertyDto> filtered = new ArrayList<>();
        if (source != null) {
            for (PropertyDto p : source) {
                if (!freeOnlyFilter || p.getAvailableFlatCount() > 0) {
                    filtered.add(p);
                }
            }
        }
        adapter.submitList(filtered);
        binding.layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvBuildings.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
