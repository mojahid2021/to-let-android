package com.mojahid.to_let.ui.tenant.flat;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentFlatDetailBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.FullBleedStatusBar;
import com.mojahid.to_let.ui.common.PhotoSlideAdapter;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class FlatDetailFragment extends Fragment implements FullBleedStatusBar {

    private static final String ARG_PROPERTY = "arg_property";
    private static final String ARG_FLAT = "arg_flat";

    private FragmentFlatDetailBinding binding;
    private FlatDetailViewModel viewModel;
    private AppNavigator navigator;
    private PhotoSlideAdapter photoAdapter;
    private PropertyDto property;
    private FlatDto flat;

    public static FlatDetailFragment newInstance(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        FlatDetailFragment fragment = new FlatDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROPERTY, property);
        args.putSerializable(ARG_FLAT, flat);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            property = (PropertyDto) getArguments().getSerializable(ARG_PROPERTY);
            flat = (FlatDto) getArguments().getSerializable(ARG_FLAT);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentFlatDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(FlatDetailViewModel.class);

        final int baseTopPadding = binding.heroTopBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(binding.heroTopBar, (v, insets) -> {
            Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(
                    v.getPaddingLeft(),
                    baseTopPadding + statusBars.top,
                    v.getPaddingRight(),
                    v.getPaddingBottom()
            );
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.heroTopBar);

        binding.btnBack.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });

        binding.btnShare.setOnClickListener(v -> shareFlat());

        photoAdapter = new PhotoSlideAdapter();
        binding.pagerFlatPhotos.setAdapter(photoAdapter);
        binding.pagerFlatPhotos.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updatePhotoCounter(position);
            }
        });

        setupDetailMap();
        bindFlatDetails();

        viewModel.getStepState().observe(getViewLifecycleOwner(), this::bindStepState);
        if (property != null && flat != null) {
            viewModel.loadProgress(property, flat);
        }
    }

    private void setupDetailMap() {
        binding.cardDetailMap.setClipToOutline(true);
        binding.detailMapView.setTileSource(TileSourceFactory.MAPNIK);
        binding.detailMapView.setMultiTouchControls(false);
        binding.detailMapView.getController().setZoom(15.0);
    }

    private void bindFlatDetails() {
        if (property == null || flat == null) return;

        binding.tvBuildingName.setText(property.getTitle());
        binding.tvFlatTitle.setText(String.format(
                Locale.getDefault(),
                "Flat %s",
                flat.getFlatNumber() != null ? flat.getFlatNumber() : "-"
        ));

        String formattedRent = DateTimeUtils.formatCurrencyBdt(flat.getRentAmount());
        binding.tvHeaderRent.setText(formattedRent);

        String addr = property.getAddress() != null ? property.getAddress() : "";
        String city = property.getCity() != null ? property.getCity() : "";
        String fullAddress = city.isEmpty() ? addr : (addr.isEmpty() ? city : addr + ", " + city);
        binding.tvFlatSubtitle.setText(fullAddress.isEmpty()
                ? String.format(Locale.getDefault(), "Floor %d", flat.getFloorNumber())
                : fullAddress);

        boolean available = flat.isAvailable();
        binding.tvStatusPill.setText(available ? getString(R.string.status_available) : "Rented");
        binding.tvStatusPill.setBackgroundResource(
                available ? R.drawable.bg_pill_available_solid : R.drawable.bg_pill_grey
        );
        binding.tvStatusPill.setTextColor(ContextCompat.getColor(
                requireContext(),
                available ? R.color.text_on_brand : R.color.text_secondary
        ));

        List<String> photos = !flat.getImages().isEmpty() ? flat.getImages() : property.getImages();
        photoAdapter.setImageKeys(photos);
        updatePhotoCounter(0);

        int beds = flat.getBedrooms();
        binding.tvBedsPill.setText(beds == 0
                ? "Studio"
                : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds"));

        int baths = flat.getBathrooms();
        binding.tvBathsPill.setText(String.format(Locale.getDefault(), "%d %s", baths, baths == 1 ? "Bath" : "Baths"));

        if (flat.getSizeSqFt() != null && flat.getSizeSqFt() > 0) {
            binding.pillSize.setVisibility(View.VISIBLE);
            binding.tvSizePill.setText(String.format(Locale.US, "%,d Sqft", flat.getSizeSqFt()));
        } else {
            binding.pillSize.setVisibility(View.GONE);
        }

        binding.tvFloorPill.setText(String.format(Locale.getDefault(), "Floor %d", flat.getFloorNumber()));

        binding.tvRentValue.setText(String.format(
                Locale.getDefault(),
                "%s / month",
                formattedRent
        ));

        if (property.hasCoordinates()) {
            binding.layoutLocationSection.setVisibility(View.VISIBLE);
            GeoPoint point = new GeoPoint(property.getLatitude(), property.getLongitude());
            binding.detailMapView.getOverlays().clear();
            Marker marker = new Marker(binding.detailMapView);
            marker.setPosition(point);
            marker.setTitle(property.getTitle());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            binding.detailMapView.getOverlays().add(marker);
            binding.detailMapView.getController().setCenter(point);
            binding.detailMapView.invalidate();
            binding.tvMapPricePill.setText(formattedRent);
        } else {
            binding.layoutLocationSection.setVisibility(View.GONE);
        }
    }

    private void shareFlat() {
        if (property == null || flat == null) return;
        String flatLabel = flat.getFlatNumber() != null ? flat.getFlatNumber() : "-";
        StringBuilder text = new StringBuilder();
        if (property.getTitle() != null) {
            text.append(property.getTitle()).append(" — ");
        }
        text.append("Flat ").append(flatLabel);
        String addr = property.getAddress() != null ? property.getAddress() : "";
        String city = property.getCity() != null ? property.getCity() : "";
        String fullAddress = city.isEmpty() ? addr : (addr.isEmpty() ? city : addr + ", " + city);
        if (!fullAddress.isEmpty()) {
            text.append("\n").append(fullAddress);
        }
        text.append("\n").append(DateTimeUtils.formatCurrencyBdt(flat.getRentAmount()))
                .append(getString(R.string.home_per_month));

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, property.getTitle() + " - Flat " + flatLabel);
        intent.putExtra(Intent.EXTRA_TEXT, text.toString());
        startActivity(Intent.createChooser(intent, getString(R.string.detail_share_chooser)));
    }

    private void updatePhotoCounter(int position) {
        if (property == null || flat == null) return;
        List<String> photos = !flat.getImages().isEmpty() ? flat.getImages() : property.getImages();
        if (photos.size() > 1) {
            binding.tvPhotoCounter.setVisibility(View.VISIBLE);
            binding.tvPhotoCounter.setText(getString(R.string.detail_photo_counter_of, position + 1, photos.size()));
        } else {
            binding.tvPhotoCounter.setVisibility(View.GONE);
        }
    }

    private void bindStepState(@Nullable FlatDetailViewModel.FlatStepState state) {
        if (state == null) return;

        applyStepVisual(
                binding.tvStep1Badge,
                binding.tvStep1Title,
                binding.tvStep1Sub,
                state.step1Done,
                state.step1Active,
                state.step1Subtitle,
                "1"
        );
        applyStepVisual(
                binding.tvStep2Badge,
                binding.tvStep2Title,
                binding.tvStep2Sub,
                state.step2Done,
                state.step2Active,
                state.step2Subtitle,
                "2"
        );
        applyStepVisual(
                binding.tvStep3Badge,
                binding.tvStep3Title,
                binding.tvStep3Sub,
                state.step3Done,
                state.step3Active,
                state.step3Subtitle,
                "3"
        );

        binding.btnPrimaryAction.setText(state.ctaText);
        binding.btnPrimaryAction.setEnabled(state.ctaEnabled);
        binding.btnPrimaryAction.setOnClickListener(v -> handleAction(state));

        if (state.actionMode == FlatDetailViewModel.ActionMode.OWN_BUILDING) {
            renderLandlordActions();
        }
    }

    /** Own flat: visit windows, the flat's visit requests and applications, and property documents. */
    private void renderLandlordActions() {
        if (navigator == null || property == null || flat == null) return;
        SessionManager session = ((ToLetApplication) requireContext().getApplicationContext()).getSessionManager();
        String label = property.getTitle() + " · " + getString(R.string.flat_title_format, flat.getFlatNumber());
        LinearLayout box = binding.layoutLandlordActions;
        box.removeAllViews();
        if (session.hasPermission(PermissionConstants.TOUR_SLOT_VIEW)) {
            addLandlordRow(box, R.drawable.ic_calendar, R.string.flat_action_slots, R.string.flat_action_slots_sub,
                    () -> navigator.openVisitSlots(flat.getId(), label));
        }
        if (session.hasPermission(PermissionConstants.TOUR_FLAT_REQUESTS_VIEW)) {
            addLandlordRow(box, R.drawable.ic_calendar_outline, R.string.flat_action_tours,
                    R.string.flat_action_tours_sub,
                    () -> navigator.openFlatActivity(flat.getId(), property.getId(), label, true));
        }
        if (session.hasPermission(PermissionConstants.BOOKING_FLAT_APPLICATIONS_VIEW)) {
            addLandlordRow(box, R.drawable.ic_document_check, R.string.flat_action_applications,
                    R.string.flat_action_applications_sub,
                    () -> navigator.openFlatActivity(flat.getId(), property.getId(), label, false));
        }
        if (session.hasPermission(PermissionConstants.DOCUMENT_DOCUMENT_VIEW)) {
            addLandlordRow(box, R.drawable.ic_document, R.string.flat_action_documents,
                    R.string.flat_action_documents_sub, () -> navigator.openDocuments(property.getId(), null));
        }
        box.setVisibility(box.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private void addLandlordRow(
            @NonNull LinearLayout box, int icon, int titleRes, int subRes, @NonNull Runnable action) {
        View row = UiKit.createRow(requireContext(), icon, getString(titleRes), getString(subRes), v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = UiKit.dp(requireContext(), 8);
        box.addView(row, params);
    }

    private void applyStepVisual(
            @NonNull TextView badge,
            @NonNull TextView title,
            @NonNull TextView sub,
            boolean done,
            boolean active,
            @NonNull String subtitle,
            @NonNull String number
    ) {
        sub.setText(subtitle);
        if (done) {
            badge.setBackgroundResource(R.drawable.bg_circle_mint);
            badge.setText("✓");
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_on_brand));
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            sub.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success_dark));
        } else if (active) {
            badge.setBackgroundResource(R.drawable.bg_circle_primary);
            badge.setText(number);
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_on_primary));
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            sub.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary_pressed));
        } else {
            badge.setBackgroundResource(R.drawable.bg_pill_grey);
            badge.setText(number);
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            sub.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        }
    }

    private void handleAction(@NonNull FlatDetailViewModel.FlatStepState state) {
        if (navigator == null || property == null || flat == null) return;
        switch (state.actionMode) {
            case BOOK_VISIT:
                navigator.openBookVisit(property, flat);
                break;
            case VIEW_VISIT:
                navigator.openTourRequests();
                break;
            case APPLY_NOW:
                navigator.openApplyFlat(property, flat);
                break;
            case VIEW_APPLICATION:
                if (state.relevantBooking != null) {
                    navigator.openApplicationDetail(Collections.singletonList(state.relevantBooking));
                } else {
                    navigator.openApplications();
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.detailMapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null) {
            binding.detailMapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.detailMapView.onDetach();
        }
        super.onDestroyView();
        binding = null;
    }
}
