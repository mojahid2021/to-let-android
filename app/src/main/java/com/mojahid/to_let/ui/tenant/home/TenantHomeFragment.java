package com.mojahid.to_let.ui.tenant.home;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentTenantHomeBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.tenant.search.SearchFiltersBottomSheet;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

public class TenantHomeFragment extends Fragment implements FeaturedPropertyAdapter.Listener {

    private FragmentTenantHomeBinding binding;
    private TenantHomeViewModel viewModel;
    private AppNavigator navigator;
    private FeaturedPropertyAdapter adapter;

    public static TenantHomeFragment newInstance() {
        return new TenantHomeFragment();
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
        binding = FragmentTenantHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TenantHomeViewModel.class);

        adapter = new FeaturedPropertyAdapter(this);
        binding.rvFeaturedProperties.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFeaturedProperties.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadHome());

        binding.tvAvatar.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(4);
        });
        binding.btnLocationPicker.setOnClickListener(v -> showLocationPickerDialog());
        binding.btnHeaderNotifications.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(3);
        });
        binding.btnSearchBar.setOnClickListener(v -> {
            if (navigator != null) {
                navigator.openSearchResults(viewModel.getSelectedCity().getValue(), null, null, null, null);
            }
        });
        binding.tvSeeAll.setOnClickListener(v -> {
            if (navigator != null) {
                String cat = viewModel.getSelectedCategory().getValue();
                String apiType = (TenantHomeViewModel.CATEGORY_HOUSE.equals(cat)
                        || TenantHomeViewModel.CATEGORY_APARTMENT.equals(cat)) ? cat : null;
                navigator.openSearchResults(viewModel.getSelectedCity().getValue(), apiType, null, null, null);
            }
        });
        binding.btnOpenFilters.setOnClickListener(v -> openFilterSheet());

        binding.chipAll.setOnClickListener(v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_ALL));
        binding.chipHouse.setOnClickListener(v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_HOUSE));
        binding.chipApartment.setOnClickListener(v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_APARTMENT));
        binding.chipVilla.setOnClickListener(v -> viewModel.selectCategory(TenantHomeViewModel.CATEGORY_VILLA));

        binding.btnViewNextVisit.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(1);
        });

        observeViewModel();
        viewModel.loadHome();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.syncUser();
        }
    }

    private void showLocationPickerDialog() {
        List<String> cities = viewModel.getAvailableCities();
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.home_location_all));
        options.addAll(cities);

        String currentCity = viewModel.getSelectedCity().getValue();
        int checkedIndex = 0;
        if (currentCity != null) {
            for (int i = 0; i < cities.size(); i++) {
                if (cities.get(i).equalsIgnoreCase(currentCity)) {
                    checkedIndex = i + 1;
                    break;
                }
            }
        }

        CharSequence[] items = options.toArray(new CharSequence[0]);
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.home_location_label)
                .setSingleChoiceItems(items, checkedIndex, (dialog, which) -> {
                    if (which == 0) {
                        viewModel.selectCity(null);
                    } else {
                        viewModel.selectCity(cities.get(which - 1));
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void openFilterSheet() {
        String cat = viewModel.getSelectedCategory().getValue();
        String apiType = (TenantHomeViewModel.CATEGORY_HOUSE.equals(cat)
                || TenantHomeViewModel.CATEGORY_APARTMENT.equals(cat)) ? cat : null;
        SearchFiltersBottomSheet sheet = SearchFiltersBottomSheet.newInstance(apiType, null, null);
        sheet.setOnApplyListener((propertyType, maxRent, bedrooms) -> {
            if (navigator != null) {
                navigator.openSearchResults(
                        viewModel.getSelectedCity().getValue(),
                        propertyType,
                        null,
                        maxRent,
                        bedrooms
                );
            }
        });
        sheet.show(getChildFragmentManager(), "home_filters");
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUser);

        viewModel.getSelectedCity().observe(getViewLifecycleOwner(), city -> {
            if (city == null || city.trim().isEmpty()) {
                binding.tvLocationName.setText(R.string.home_location_all);
            } else {
                binding.tvLocationName.setText(getString(R.string.home_location_city_format, city));
            }
        });

        viewModel.getSelectedCategory().observe(getViewLifecycleOwner(), this::updateCategoryChipsUi);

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

        viewModel.getNextVisit().observe(getViewLifecycleOwner(), this::bindNextVisit);

        viewModel.getFeaturedProperties().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmptyListings.setVisibility(
                    list.isEmpty() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())
                            ? View.VISIBLE
                            : View.GONE
            );
        });
    }

    private void updateCategoryChipsUi(@Nullable String category) {
        String active = category != null ? category : TenantHomeViewModel.CATEGORY_ALL;
        styleCategoryChip(
                binding.chipAllIconBg,
                binding.chipAllIcon,
                binding.chipAllLabel,
                TenantHomeViewModel.CATEGORY_ALL.equals(active)
        );
        styleCategoryChip(
                binding.chipHouseIconBg,
                binding.chipHouseIcon,
                binding.chipHouseLabel,
                TenantHomeViewModel.CATEGORY_HOUSE.equals(active)
        );
        styleCategoryChip(
                binding.chipApartmentIconBg,
                binding.chipApartmentIcon,
                binding.chipApartmentLabel,
                TenantHomeViewModel.CATEGORY_APARTMENT.equals(active)
        );
        styleCategoryChip(
                binding.chipVillaIconBg,
                binding.chipVillaIcon,
                binding.chipVillaLabel,
                TenantHomeViewModel.CATEGORY_VILLA.equals(active)
        );
    }

    private void styleCategoryChip(
            @NonNull FrameLayout iconBg,
            @NonNull ImageView icon,
            @NonNull TextView label,
            boolean selected
    ) {
        iconBg.setBackgroundResource(
                selected ? R.drawable.bg_cat_icon_active : R.drawable.bg_cat_icon_inactive
        );
        icon.setColorFilter(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.white : R.color.text_secondary
        ));
        label.setTextColor(ContextCompat.getColor(
                requireContext(),
                selected ? R.color.text_primary : R.color.text_secondary
        ));
    }

    private void bindUser(@Nullable UserDto user) {
        if (user == null) {
            binding.tvAvatar.setText("TL");
            return;
        }
        binding.tvAvatar.setText(user.getInitials());
    }

    private void bindNextVisit(@Nullable TourDto tour) {
        if (tour == null) {
            binding.cardNextVisit.setVisibility(View.GONE);
            return;
        }
        binding.cardNextVisit.setVisibility(View.VISIBLE);
        boolean confirmed = "CONFIRMED".equalsIgnoreCase(tour.getStatus());
        binding.tvNextVisitStatus.setText(confirmed ? "Confirmed" : "Waiting for reply");
        binding.tvNextVisitStatus.setTextColor(ContextCompat.getColor(
                requireContext(),
                confirmed ? R.color.status_success_bg : R.color.hero_sun
        ));
        binding.tvNextVisitTime.setText(DateTimeUtils.formatDateTimeShort(tour.getScheduledAt()));
        String propertyLabel = tour.getProperty() != null
                ? tour.getProperty().getTitle()
                : "Scheduled building visit";
        binding.tvNextVisitProperty.setText(propertyLabel);
    }

    @Override
    public void onPropertyClicked(@NonNull PropertyDto property) {
        if (navigator != null && property.getId() != null) {
            navigator.openBuildingDetail(property.getId());
        }
    }

    @Override
    public void onBookmarkToggled(@NonNull PropertyDto property, int position) {
        if (property.getId() != null) {
            viewModel.toggleSavedProperty(property.getId());
            if (position >= 0) {
                adapter.notifyItemChanged(position);
            }
        }
    }

    @Override
    public boolean isSaved(@NonNull String propertyId) {
        return viewModel.isPropertySaved(propertyId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
