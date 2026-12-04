package com.mojahid.to_let.ui.rental;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.landlord.LandlordApplicationAdapter;
import com.mojahid.to_let.ui.landlord.LandlordVisitAdapter;

/** Landlord screen: the tour requests or the applications of one flat, in the landlord list style. */
public class FlatActivityFragment extends ListScreenFragment implements LandlordVisitAdapter.Listener {

    private static final String ARG_FLAT_ID = "arg_flat_id";
    private static final String ARG_PROPERTY_ID = "arg_property_id";
    private static final String ARG_LABEL = "arg_label";
    private static final String ARG_TOURS = "arg_tours";

    private String flatId;
    private String propertyId;
    private String propertyTitle;
    private boolean showTours;
    private ToLetApplication app;
    private LandlordVisitAdapter visitAdapter;
    private LandlordApplicationAdapter applicationAdapter;

    public static FlatActivityFragment newInstance(
            @NonNull String flatId, @NonNull String propertyId, @Nullable String label, boolean tours) {
        FlatActivityFragment fragment = new FlatActivityFragment();
        Bundle args = new Bundle();
        args.putString(ARG_FLAT_ID, flatId);
        args.putString(ARG_PROPERTY_ID, propertyId);
        args.putString(ARG_LABEL, label);
        args.putBoolean(ARG_TOURS, tours);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        flatId = args.getString(ARG_FLAT_ID, "");
        propertyId = args.getString(ARG_PROPERTY_ID, "");
        propertyTitle = args.getString(ARG_LABEL);
        showTours = args.getBoolean(ARG_TOURS);
        app = (ToLetApplication) requireContext().getApplicationContext();

        bindHeader(getString(showTours ? R.string.flat_tours_title : R.string.flat_applications_title), propertyTitle);
        binding.tvEmpty.setText(showTours ? R.string.flat_tours_empty : R.string.flat_applications_empty);

        RecyclerView list = new RecyclerView(requireContext());
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setNestedScrollingEnabled(false);
        binding.listContainer.addView(list, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (showTours) {
            visitAdapter = new LandlordVisitAdapter(this);
            visitAdapter.setCanUpdateStatus(session().hasPermission(PermissionConstants.TOUR_REQUEST_STATUS_UPDATE));
            list.setAdapter(visitAdapter);
        } else {
            applicationAdapter = new LandlordApplicationAdapter(booking -> {
                if (navigator != null) navigator.openApplicationReview(booking);
            });
            list.setAdapter(applicationAdapter);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) load();
    }

    private void load() {
        setLoading(true);
        clearBanner();
        if (showTours) {
            TourRepository repo = app.getTourRepository();
            repo.getFlatTours(flatId, 1, 50, result -> {
                if (binding == null) return;
                setLoading(false);
                if (result.isSuccess() && result.getData() != null) {
                    visitAdapter.submitList(result.getData());
                    binding.tvEmpty.setVisibility(result.getData().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    showFailure(result);
                }
            });
        } else {
            BookingRepository repo = app.getBookingRepository();
            repo.getFlatBookings(flatId, 1, 50, result -> {
                if (binding == null) return;
                setLoading(false);
                if (result.isSuccess() && result.getData() != null) {
                    applicationAdapter.submitList(result.getData());
                    binding.tvEmpty.setVisibility(result.getData().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    showFailure(result);
                }
            });
        }
    }

    private void decide(@NonNull TourDto tour, @NonNull String status) {
        if (tour.getId() == null) return;
        app.getTourRepository().updateTourStatus(tour.getId(), status, result -> {
            if (binding == null) return;
            if (result.isSuccess()) {
                CustomToast.showSuccess(requireContext(), getString(R.string.flat_visit_updated));
                load();
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                CustomToast.showError(requireContext(), result.getMessage());
            }
        });
    }

    @Override
    public void onConfirmVisit(@NonNull TourDto tour) {
        decide(tour, "CONFIRMED");
    }

    @Override
    public void onDeclineVisit(@NonNull TourDto tour) {
        decide(tour, "DECLINED");
    }

    @Override
    public void onRescheduleTour(@NonNull TourDto tour) {
        TourActions.reschedule(requireContext(), tour, this::load);
    }

    @Override
    public void onMessageTenant(@NonNull TourDto tour) {
        InquiryRepository inquiries = app.getInquiryRepository();
        inquiries.getMyThreads(1, 50, result -> {
            if (!isAdded() || navigator == null) return;
            if (result.isSuccess() && result.getData() != null) {
                for (InquiryThreadDto t : result.getData()) {
                    if (propertyId.equals(t.getPropertyId()) && t.getTenantId() != null
                            && t.getTenantId().equals(tour.getTenantId()) && t.getId() != null) {
                        navigator.openChatByThread(t.getId(), propertyId, propertyTitle != null ? propertyTitle : "");
                        return;
                    }
                }
            }
            CustomToast.showInfo(requireContext(), getString(R.string.flat_no_chat));
        });
    }

    @NonNull
    @Override
    public String resolvePropertyTitle(@NonNull String propertyId) {
        return propertyTitle != null ? propertyTitle : "";
    }
}
