package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.ParticipantDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.databinding.ItemLandlordVisitBinding;
import com.mojahid.to_let.ui.rental.TourActions;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LandlordVisitAdapter extends RecyclerView.Adapter<LandlordVisitAdapter.Holder> {

    public interface Listener {
        void onConfirmVisit(@NonNull TourDto tour);
        void onDeclineVisit(@NonNull TourDto tour);
        void onMessageTenant(@NonNull TourDto tour);
        void onRescheduleTour(@NonNull TourDto tour);
        @NonNull String resolvePropertyTitle(@NonNull String propertyId);
    }

    private final List<TourDto> items = new ArrayList<>();
    private final Listener listener;
    private boolean canUpdateStatus = true;

    public LandlordVisitAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void setCanUpdateStatus(boolean canUpdateStatus) {
        this.canUpdateStatus = canUpdateStatus;
    }

    public void submitList(@NonNull List<TourDto> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLandlordVisitBinding binding = ItemLandlordVisitBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TourDto tour = items.get(position);
        Context ctx = holder.itemView.getContext();

        String dayHeader = DateTimeUtils.formatDayGroupHeader(tour.getScheduledAt());
        String prevHeader = position > 0
                ? DateTimeUtils.formatDayGroupHeader(items.get(position - 1).getScheduledAt())
                : null;
        if (position == 0 || !dayHeader.equals(prevHeader)) {
            holder.binding.tvDayHeader.setVisibility(View.VISIBLE);
            holder.binding.tvDayHeader.setText(dayHeader);
        } else {
            holder.binding.tvDayHeader.setVisibility(View.GONE);
        }

        holder.binding.tvVisitTime.setText(DateTimeUtils.formatTimeOnly(tour.getScheduledAt()));

        ParticipantDto tenant = tour.getTenant();
        String tenantFullName = tenant != null && !tenant.getFullName().isEmpty()
                ? tenant.getFullName()
                : "Tenant";
        String tenantFirstName = tenant != null && tenant.getFirstName() != null && !tenant.getFirstName().isEmpty()
                ? tenant.getFirstName()
                : tenantFullName;
        String propTitle = listener.resolvePropertyTitle(tour.getPropertyId() != null ? tour.getPropertyId() : "");
        if (tour.getFlat() != null && tour.getFlat().getFlatNumber() != null) {
            propTitle += " · Flat " + tour.getFlat().getFlatNumber();
        }
        holder.binding.tvTenantBuilding.setText(tenantFullName + " · " + propTitle);

        String note = tour.getNote();
        if (note != null && !note.trim().isEmpty()) {
            holder.binding.tvNote.setVisibility(View.VISIBLE);
            holder.binding.tvNote.setText(note.trim());
        } else {
            holder.binding.tvNote.setVisibility(View.GONE);
        }

        String status = tour.getStatus() != null ? tour.getStatus().toUpperCase(Locale.US) : "PENDING";
        switch (status) {
            case "CONFIRMED":
                holder.binding.tvStatusPill.setText("Confirmed");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
                holder.binding.layoutPendingActions.setVisibility(View.GONE);
                holder.binding.btnMessageTenant.setVisibility(View.VISIBLE);
                holder.binding.btnMessageTenant.setText("Message " + tenantFirstName);
                break;
            case "DECLINED":
                holder.binding.tvStatusPill.setText("Declined");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_dark));
                holder.binding.layoutPendingActions.setVisibility(View.GONE);
                holder.binding.btnMessageTenant.setVisibility(View.GONE);
                if (holder.binding.tvNote.getVisibility() == View.GONE) {
                    holder.binding.tvNote.setVisibility(View.VISIBLE);
                    holder.binding.tvNote.setText("You declined this visit.");
                }
                break;
            case "CANCELLED":
                holder.binding.tvStatusPill.setText("Cancelled");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_grey);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                holder.binding.layoutPendingActions.setVisibility(View.GONE);
                holder.binding.btnMessageTenant.setVisibility(View.GONE);
                break;
            default:
                holder.binding.tvStatusPill.setText("Needs reply");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_amber);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_dark));
                holder.binding.layoutPendingActions.setVisibility(canUpdateStatus ? View.VISIBLE : View.GONE);
                holder.binding.btnMessageTenant.setVisibility(View.GONE);
                break;
        }

        holder.binding.btnReschedule.setVisibility(
                TourActions.canReschedule(ctx, tour) ? View.VISIBLE : View.GONE);
        holder.binding.btnReschedule.setOnClickListener(v -> listener.onRescheduleTour(tour));
        holder.binding.btnConfirm.setOnClickListener(v -> listener.onConfirmVisit(tour));
        holder.binding.btnDecline.setOnClickListener(v -> listener.onDeclineVisit(tour));
        holder.binding.btnMessageTenant.setOnClickListener(v -> listener.onMessageTenant(tour));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemLandlordVisitBinding binding;

        Holder(@NonNull ItemLandlordVisitBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
