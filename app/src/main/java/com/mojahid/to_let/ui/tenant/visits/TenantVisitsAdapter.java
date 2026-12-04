package com.mojahid.to_let.ui.tenant.visits;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.ItemTenantVisitBinding;
import com.mojahid.to_let.ui.rental.TourActions;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TenantVisitsAdapter extends RecyclerView.Adapter<TenantVisitsAdapter.VisitViewHolder> {

    public interface Listener {
        void onCancelTour(@NonNull TourDto tour);

        void onOpenBuilding(@NonNull TourDto tour);

        void onRescheduleTour(@NonNull TourDto tour);
    }

    private final List<TourDto> items = new ArrayList<>();
    private final Listener listener;

    public TenantVisitsAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<TourDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VisitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTenantVisitBinding binding = ItemTenantVisitBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new VisitViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VisitViewHolder holder, int position) {
        TourDto tour = items.get(position);
        ItemTenantVisitBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        Date dt = DateTimeUtils.parseIsoUtc(tour.getScheduledAt());
        if (dt != null) {
            b.tvDateDow.setText(DateTimeUtils.getDayOfWeekShort(dt));
            b.tvDateDay.setText(DateTimeUtils.getDayNumber(dt));
            b.tvDateMonth.setText(DateTimeUtils.getMonthShort(dt));
        } else {
            b.tvDateDow.setText("");
            b.tvDateDay.setText("-");
            b.tvDateMonth.setText("");
        }

        String title = tour.getFlat() != null && tour.getFlat().getFlatNumber() != null
                ? "Flat " + tour.getFlat().getFlatNumber()
                : "Flat visit";
        b.tvPropertyTitle.setText(title);
        b.tvVisitTime.setText(DateTimeUtils.formatTimeOnly(tour.getScheduledAt()));

        String status = tour.getStatus() != null ? tour.getStatus().toUpperCase() : "PENDING";
        boolean future = DateTimeUtils.isFuture(tour.getScheduledAt());

        if ("CONFIRMED".equals(status)) {
            setDateBadgeColors(b, ctx, R.drawable.bg_pill_mint, R.color.status_success_dark);
            b.tvStatusPill.setText("Confirmed");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
            if (future) {
                b.tvVisitSub.setText("Meet the landlord at the building entrance.");
                b.btnAction.setVisibility(View.VISIBLE);
                b.btnAction.setText("Cancel visit");
                b.btnAction.setOnClickListener(v -> listener.onCancelTour(tour));
            } else {
                b.tvVisitSub.setText("Visit completed — you can now apply for available flats.");
                b.btnAction.setVisibility(View.VISIBLE);
                b.btnAction.setText("Apply for a flat");
                b.btnAction.setOnClickListener(v -> listener.onOpenBuilding(tour));
            }
        } else if ("DECLINED".equals(status)) {
            setDateBadgeColors(b, ctx, R.drawable.bg_pill_red, R.color.status_error_dark);
            b.tvStatusPill.setText("Declined");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_dark));
            b.tvVisitSub.setText("This time was not free. Pick another slot from the building page.");
            b.btnAction.setVisibility(View.VISIBLE);
            b.btnAction.setText("Choose another time");
            b.btnAction.setOnClickListener(v -> listener.onOpenBuilding(tour));
        } else if ("CANCELLED".equals(status)) {
            setDateBadgeColors(b, ctx, R.drawable.bg_pill_grey, R.color.text_secondary);
            b.tvStatusPill.setText("Cancelled");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_grey);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            b.tvVisitSub.setText("You cancelled this visit request.");
            b.btnAction.setVisibility(View.GONE);
        } else {
            setDateBadgeColors(b, ctx, R.drawable.bg_pill_amber, R.color.status_warning_dark);
            b.tvStatusPill.setText("Waiting");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_amber);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_dark));
            b.tvVisitSub.setText("Waiting for the landlord to confirm this time.");
            b.btnAction.setVisibility(View.VISIBLE);
            b.btnAction.setText("Cancel visit");
            b.btnAction.setOnClickListener(v -> listener.onCancelTour(tour));
        }

        b.btnSecondaryAction.setOnClickListener(v -> listener.onOpenBuilding(tour));
        b.btnReschedule.setVisibility(future && TourActions.canReschedule(ctx, tour) ? View.VISIBLE : View.GONE);
        b.btnReschedule.setOnClickListener(v -> listener.onRescheduleTour(tour));
    }

    private void setDateBadgeColors(
            @NonNull ItemTenantVisitBinding b,
            @NonNull Context ctx,
            int bgRes,
            int textColorRes
    ) {
        b.layoutDateBadge.setBackgroundResource(bgRes);
        int color = ContextCompat.getColor(ctx, textColorRes);
        b.tvDateDow.setTextColor(color);
        b.tvDateDay.setTextColor(color);
        b.tvDateMonth.setTextColor(color);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VisitViewHolder extends RecyclerView.ViewHolder {
        final ItemTenantVisitBinding binding;

        VisitViewHolder(@NonNull ItemTenantVisitBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
