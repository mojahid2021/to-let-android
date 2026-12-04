package com.mojahid.to_let.ui.tenant.applications;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.databinding.ItemTenantApplicationBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

public class TenantApplicationsAdapter extends RecyclerView.Adapter<TenantApplicationsAdapter.AppViewHolder> {

    public interface Listener {
        void onViewStatus(@NonNull TenantApplicationsViewModel.ApplicationGroup group);

        void onCancelGroup(@NonNull TenantApplicationsViewModel.ApplicationGroup group);
    }

    private final List<TenantApplicationsViewModel.ApplicationGroup> items = new ArrayList<>();
    private final Listener listener;

    public TenantApplicationsAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<TenantApplicationsViewModel.ApplicationGroup> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTenantApplicationBinding binding = ItemTenantApplicationBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new AppViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        TenantApplicationsViewModel.ApplicationGroup group = items.get(position);
        ItemTenantApplicationBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();
        BookingDto primary = group.primary();

        String building = primary.getProperty() != null ? primary.getProperty().getTitle() : "Building";
        StringBuilder flatNames = new StringBuilder();
        for (int i = 0; i < group.rows.size(); i++) {
            BookingDto r = group.rows.get(i);
            String num = r.getFlat() != null && r.getFlat().getFlatNumber() != null
                    ? r.getFlat().getFlatNumber()
                    : "-";
            if (i > 0) flatNames.append(", ");
            flatNames.append(num);
        }
        String flatLabel = group.rows.size() > 1 ? "flats " + flatNames : "flat " + flatNames;
        b.tvTitle.setText(building + ", " + flatLabel);

        String applied = DateTimeUtils.formatDateShort(primary.getCreatedAt());
        String moveIn = DateTimeUtils.formatDateShort(primary.getStartDate());
        b.tvDates.setText("Applied " + applied + " · Move in " + moveIn);

        String agg = group.getAggregateStatus();
        if ("APPROVED".equals(agg)) {
            b.iconContainer.setBackgroundResource(R.drawable.bg_circle_mint);
            b.ivStatusIcon.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_on_brand));
            b.tvStatusPill.setText("Approved");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_mint);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
            b.tvStatusHint.setText("Reserved for you");
        } else if ("PENDING".equals(agg)) {
            b.iconContainer.setBackgroundResource(R.drawable.bg_badge_navy);
            b.ivStatusIcon.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_on_ink));
            b.tvStatusPill.setText("Under review");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_amber);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_dark));
            b.tvStatusHint.setText("Waiting for landlord");
        } else if ("REJECTED".equals(agg)) {
            b.iconContainer.setBackgroundResource(R.drawable.bg_badge_grey);
            b.ivStatusIcon.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_secondary));
            b.tvStatusPill.setText("Not approved");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_red);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_dark));
            b.tvStatusHint.setText("Flat is free again");
        } else if ("ENDED".equals(agg)) {
            b.iconContainer.setBackgroundResource(R.drawable.bg_badge_grey);
            b.ivStatusIcon.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_secondary));
            b.tvStatusPill.setText("Ended");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_grey);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            b.tvStatusHint.setText("Tenancy ended");
        } else {
            b.iconContainer.setBackgroundResource(R.drawable.bg_badge_grey);
            b.ivStatusIcon.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_secondary));
            b.tvStatusPill.setText("Cancelled");
            b.tvStatusPill.setBackgroundResource(R.drawable.bg_pill_grey);
            b.tvStatusPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            b.tvStatusHint.setText("Withdrawn by you");
        }

        b.btnViewStatus.setText(group.hasCancelableRow() ? "View status" : "View details");
        b.btnViewStatus.setOnClickListener(v -> listener.onViewStatus(group));

        if (group.hasCancelableRow()) {
            b.btnCancel.setVisibility(View.VISIBLE);
            b.btnCancel.setOnClickListener(v -> listener.onCancelGroup(group));
        } else {
            b.btnCancel.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {
        final ItemTenantApplicationBinding binding;

        AppViewHolder(@NonNull ItemTenantApplicationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
