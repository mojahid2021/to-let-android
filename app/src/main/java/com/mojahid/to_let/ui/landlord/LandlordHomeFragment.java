package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.ParticipantDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentLandlordHomeBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LandlordHomeFragment extends Fragment {

    private FragmentLandlordHomeBinding binding;
    private LandlordDashboardViewModel viewModel;
    private AppNavigator navigator;

    public static LandlordHomeFragment newInstance() {
        return new LandlordHomeFragment();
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
        binding = FragmentLandlordHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordDashboardViewModel.class);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadDashboard());

        binding.tvAvatar.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(4);
        });
        binding.cardKpiFreeFlats.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(1);
        });
        binding.cardKpiVisits.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(3);
        });
        binding.cardKpiNeedsReply.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(2);
        });
        binding.btnSeeAllRequests.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(2);
        });
        binding.btnAllBuildings.setOnClickListener(v -> {
            if (navigator != null) navigator.switchShellTab(1);
        });

        observeViewModel();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.syncUser();
            viewModel.loadDashboard();
        }
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUser);

        viewModel.getKpis().observe(getViewLifecycleOwner(), kpis -> {
            if (kpis == null) return;
            binding.tvKpiFreeFlats.setText(String.valueOf(kpis.freeFlatsCount));
            binding.tvKpiVisitsWeek.setText(String.valueOf(kpis.visitsThisWeekCount));
            binding.tvKpiNeedsReply.setText(String.valueOf(kpis.needsReplyCount));
        });

        viewModel.getProperties().observe(getViewLifecycleOwner(), this::renderBuildings);
        viewModel.getBookings().observe(getViewLifecycleOwner(), bookings -> renderNeedsReply());
        viewModel.getTours().observe(getViewLifecycleOwner(), tours -> renderNeedsReply());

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

    private void bindUser(@Nullable UserDto user) {
        if (user == null) {
            binding.tvGreetingName.setText("Hello");
            binding.tvAvatar.setText("L");
            return;
        }
        String first = user.getFirstName() != null && !user.getFirstName().trim().isEmpty()
                ? user.getFirstName().trim()
                : user.getFullName();
        binding.tvGreetingName.setText("Hello, " + first);
        binding.tvAvatar.setText(user.getInitials());
    }

    private void renderNeedsReply() {
        if (binding == null) return;
        binding.containerNeedsReply.removeAllViews();

        List<BookingDto> pendingBookings = new ArrayList<>();
        List<BookingDto> allBookings = viewModel.getBookings().getValue();
        if (allBookings != null) {
            for (BookingDto b : allBookings) {
                if ("PENDING".equalsIgnoreCase(b.getStatus())) {
                    pendingBookings.add(b);
                }
            }
        }

        List<TourDto> pendingTours = new ArrayList<>();
        List<TourDto> allTours = viewModel.getTours().getValue();
        if (allTours != null) {
            for (TourDto t : allTours) {
                if ("PENDING".equalsIgnoreCase(t.getStatus())) {
                    pendingTours.add(t);
                }
            }
        }

        if (pendingBookings.isEmpty() && pendingTours.isEmpty()) {
            View empty = inflateEmptyState(
                    binding.containerNeedsReply,
                    "You are all caught up",
                    "New visit requests and rental applications will show here.",
                    null,
                    null
            );
            binding.containerNeedsReply.addView(empty);
            return;
        }

        int added = 0;
        for (BookingDto b : pendingBookings) {
            if (added >= 2) break;
            binding.containerNeedsReply.addView(createApplicationActionCard(b));
            added++;
        }
        for (TourDto t : pendingTours) {
            if (added >= 3) break;
            binding.containerNeedsReply.addView(createVisitActionCard(t));
            added++;
        }
    }

    @NonNull
    private View createApplicationActionCard(@NonNull BookingDto booking) {
        View card = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_landlord_home_action, binding.containerNeedsReply, false);

        TextView pill = card.findViewById(R.id.tv_type_pill);
        TextView date = card.findViewById(R.id.tv_date);
        TextView title = card.findViewById(R.id.tv_action_title);
        TextView sub = card.findViewById(R.id.tv_action_subtitle);
        TextView btnPrimary = card.findViewById(R.id.btn_primary_action);

        pill.setText("Application");
        pill.setBackgroundResource(R.drawable.bg_pill_blue);
        pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
        date.setText(DateTimeUtils.formatDateShort(booking.getCreatedAt()));

        ParticipantDto tenant = booking.getTenant();
        String name = tenant != null && !tenant.getFullName().isEmpty() ? tenant.getFullName() : "Applicant";
        String flatNum = booking.getFlat() != null && booking.getFlat().getFlatNumber() != null
                ? booking.getFlat().getFlatNumber()
                : "";
        String propTitle = booking.getProperty() != null && booking.getProperty().getTitle() != null
                ? booking.getProperty().getTitle()
                : "your building";

        title.setText(name + " wants flat " + flatNum);
        sub.setText(propTitle + " · Move in " + DateTimeUtils.formatDateShort(booking.getStartDate()));

        btnPrimary.setText("Review");
        btnPrimary.setOnClickListener(v -> {
            if (navigator != null) navigator.openApplicationReview(booking);
        });
        return card;
    }

    @NonNull
    private View createVisitActionCard(@NonNull TourDto tour) {
        View card = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_landlord_home_action, binding.containerNeedsReply, false);

        TextView pill = card.findViewById(R.id.tv_type_pill);
        TextView date = card.findViewById(R.id.tv_date);
        TextView title = card.findViewById(R.id.tv_action_title);
        TextView sub = card.findViewById(R.id.tv_action_subtitle);
        View actionsRow = card.findViewById(R.id.layout_actions);
        TextView btnConfirm = card.findViewById(R.id.btn_primary_action);
        TextView btnDecline = card.findViewById(R.id.btn_secondary_action);

        pill.setText("Visit request");
        pill.setBackgroundResource(R.drawable.bg_pill_amber);
        pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_dark));
        date.setText(DateTimeUtils.formatDateShort(tour.getScheduledAt()));

        ParticipantDto tenant = tour.getTenant();
        String name = tenant != null && !tenant.getFullName().isEmpty() ? tenant.getFullName() : "Tenant";
        String propTitle = viewModel.getPropertyTitle(tour.getPropertyId());

        title.setText(name + " wants to visit " + propTitle);
        sub.setText(DateTimeUtils.formatDateTimeShort(tour.getScheduledAt()));

        if (viewModel.canUpdateTourStatus() && tour.getId() != null) {
            actionsRow.setVisibility(View.VISIBLE);
            btnConfirm.setText("Confirm");
            btnConfirm.setOnClickListener(v -> viewModel.updateTourStatus(tour.getId(), "CONFIRMED"));
            btnDecline.setVisibility(View.VISIBLE);
            btnDecline.setText("Decline");
            btnDecline.setOnClickListener(v -> viewModel.updateTourStatus(tour.getId(), "DECLINED"));
        } else {
            actionsRow.setVisibility(View.GONE);
        }
        return card;
    }

    private void renderBuildings(@Nullable List<PropertyDto> properties) {
        if (binding == null) return;
        binding.containerBuildings.removeAllViews();

        if (properties == null || properties.isEmpty()) {
            String ctaLabel = viewModel.canCreateProperty() ? getString(R.string.add_building) : null;
            View.OnClickListener ctaAction = viewModel.canCreateProperty()
                    ? v -> {
                        if (navigator != null) navigator.openBuildingEditor(null);
                    }
                    : null;
            View empty = inflateEmptyState(
                    binding.containerBuildings,
                    "No buildings listed yet",
                    "Add your first building to start receiving visit requests.",
                    ctaLabel,
                    ctaAction
            );
            binding.containerBuildings.addView(empty);
            return;
        }

        int count = Math.min(properties.size(), 2);
        for (int i = 0; i < count; i++) {
            PropertyDto p = properties.get(i);
            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_landlord_building, binding.containerBuildings, false);
            ImageView iv = row.findViewById(R.id.iv_building_photo);
            TextView tvTitle = row.findViewById(R.id.tv_building_title);
            TextView tvAddr = row.findViewById(R.id.tv_building_address);
            TextView tvMeta = row.findViewById(R.id.tv_building_meta);
            TextView tvPill = row.findViewById(R.id.tv_free_flats_pill);
            TextView btnEdit = row.findViewById(R.id.btn_edit_building);

            String cover = p.getImages().isEmpty() ? null : p.getImages().get(0);
            ImageLoader.loadMediaKey(iv, cover);
            tvTitle.setText(p.getTitle() != null ? p.getTitle() : "Building");
            tvAddr.setText(p.getAddress() != null ? p.getAddress() : "");
            int total = p.getFlats().size();
            int free = p.getAvailableFlatCount();
            tvMeta.setText(String.format(
                    Locale.US, "%d %s · %d of %d flats free",
                    p.getTotalFloors(), p.getTotalFloors() == 1 ? "floor" : "floors", free, total
            ));
            if (free > 0) {
                tvPill.setText(String.format(Locale.US, "%d %s free", free, free == 1 ? "flat" : "flats"));
                tvPill.setBackgroundResource(R.drawable.bg_pill_mint);
                tvPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
            } else {
                tvPill.setText("All rented");
                tvPill.setBackgroundResource(R.drawable.bg_pill_grey);
                tvPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            }
            btnEdit.setOnClickListener(v -> {
                if (navigator != null) navigator.openBuildingEditor(p);
            });
            row.setOnClickListener(v -> {
                if (navigator != null) navigator.openBuildingEditor(p);
            });
            binding.containerBuildings.addView(row);
        }
    }

    @NonNull
    private View inflateEmptyState(
            @NonNull ViewGroup parent,
            @NonNull String title,
            @NonNull String subtitle,
            @Nullable String actionLabel,
            @Nullable View.OnClickListener actionListener
    ) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_empty_state, parent, false);
        TextView tvTitle = view.findViewById(R.id.tv_empty_title);
        TextView tvSub = view.findViewById(R.id.tv_empty_subtitle);
        TextView btnAction = view.findViewById(R.id.btn_empty_action);

        tvTitle.setText(title);
        tvSub.setText(subtitle);
        if (actionLabel != null && actionListener != null) {
            btnAction.setVisibility(View.VISIBLE);
            btnAction.setText(actionLabel);
            btnAction.setOnClickListener(actionListener);
        } else {
            btnAction.setVisibility(View.GONE);
        }
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
