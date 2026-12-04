package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.ParticipantDto;
import com.mojahid.to_let.databinding.ItemLandlordApplicationBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LandlordApplicationAdapter extends RecyclerView.Adapter<LandlordApplicationAdapter.Holder> {

    public interface OnApplicationClickListener {
        void onReviewApplication(@NonNull BookingDto booking);
    }

    private final List<BookingDto> items = new ArrayList<>();
    private final OnApplicationClickListener listener;

    public LandlordApplicationAdapter(@NonNull OnApplicationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<BookingDto> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLandlordApplicationBinding binding = ItemLandlordApplicationBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BookingDto booking = items.get(position);
        Context ctx = holder.itemView.getContext();

        ParticipantDto tenant = booking.getTenant();
        String tenantName = tenant != null && !tenant.getFullName().isEmpty()
                ? tenant.getFullName()
                : "Applicant";
        holder.binding.tvApplicantName.setText(tenantName);
        holder.binding.tvAvatarInitials.setText(computeInitials(tenantName));

        String flatNum = booking.getFlat() != null && booking.getFlat().getFlatNumber() != null
                ? "Flat " + booking.getFlat().getFlatNumber()
                : "Flat";
        String propTitle = booking.getProperty() != null && booking.getProperty().getTitle() != null
                ? booking.getProperty().getTitle()
                : "Building";
        holder.binding.tvFlatBuilding.setText(flatNum + " · " + propTitle);

        String applied = DateTimeUtils.formatDateShort(booking.getCreatedAt());
        String moveIn = DateTimeUtils.formatDateShort(booking.getStartDate());
        String status = booking.getStatus() != null ? booking.getStatus().toUpperCase(Locale.US) : "PENDING";

        switch (status) {
            case "APPROVED":
                holder.binding.tvStatusPill.setText("Approved");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
                holder.binding.tvSummary.setText("Flat reserved. Move in " + moveIn + ".");
                holder.binding.btnAction.setVisibility(View.VISIBLE);
                holder.binding.btnAction.setText("View details");
                holder.binding.btnAction.setBackgroundResource(R.drawable.bg_button_secondary);
                holder.binding.btnAction.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                break;
            case "REJECTED":
                holder.binding.tvStatusPill.setText("Rejected");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_grey);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                holder.binding.tvSummary.setText("Applied " + applied + ". You rejected this application.");
                holder.binding.btnAction.setVisibility(View.VISIBLE);
                holder.binding.btnAction.setText("View details");
                holder.binding.btnAction.setBackgroundResource(R.drawable.bg_button_secondary);
                holder.binding.btnAction.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                break;
            case "CANCELLED":
                holder.binding.tvStatusPill.setText("Cancelled");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_dark));
                holder.binding.tvSummary.setText("The applicant cancelled. The flat is free again.");
                holder.binding.btnAction.setVisibility(View.GONE);
                break;
            default:
                holder.binding.tvStatusPill.setText("New");
                holder.binding.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_blue);
                holder.binding.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary_pressed));
                holder.binding.tvSummary.setText("Applied " + applied + ". Wants to move in " + moveIn + ".");
                holder.binding.btnAction.setVisibility(View.VISIBLE);
                holder.binding.btnAction.setText("Review application");
                holder.binding.btnAction.setBackgroundResource(R.drawable.bg_button_primary);
                holder.binding.btnAction.setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary));
                break;
        }

        holder.binding.btnAction.setOnClickListener(v -> listener.onReviewApplication(booking));
        holder.itemView.setOnClickListener(v -> listener.onReviewApplication(booking));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    private static String computeInitials(@NonNull String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return "T";
        String first = parts[0].substring(0, 1).toUpperCase(Locale.US);
        String second = parts.length > 1 && !parts[1].isEmpty()
                ? parts[1].substring(0, 1).toUpperCase(Locale.US)
                : "";
        return first + second;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemLandlordApplicationBinding binding;

        Holder(@NonNull ItemLandlordApplicationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
