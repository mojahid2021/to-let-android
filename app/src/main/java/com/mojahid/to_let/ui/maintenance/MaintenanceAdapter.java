package com.mojahid.to_let.ui.maintenance;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.databinding.ItemRecordCardBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class MaintenanceAdapter extends RecyclerView.Adapter<MaintenanceAdapter.Holder> {

    private final List<MaintenanceDto> items = new ArrayList<>();
    private final Consumer<MaintenanceDto> onUpdate;

    /** onUpdate is null when the caller cannot change a request's status. */
    MaintenanceAdapter(Consumer<MaintenanceDto> onUpdate) {
        this.onUpdate = onUpdate;
    }

    void submit(@NonNull List<MaintenanceDto> requests) {
        items.clear();
        items.addAll(requests);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemRecordCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static String statusLabel(@NonNull Context ctx, String status) {
        if ("IN_PROGRESS".equals(status)) return ctx.getString(R.string.maintenance_status_in_progress);
        if ("RESOLVED".equals(status)) return ctx.getString(R.string.maintenance_status_resolved);
        if ("CLOSED".equals(status)) return ctx.getString(R.string.maintenance_status_closed);
        return ctx.getString(R.string.maintenance_status_open);
    }

    static String priorityLabel(@NonNull Context ctx, String priority) {
        if ("LOW".equals(priority)) return ctx.getString(R.string.maintenance_priority_low);
        if ("URGENT".equals(priority)) return ctx.getString(R.string.maintenance_priority_urgent);
        return ctx.getString(R.string.maintenance_priority_normal);
    }

    final class Holder extends RecyclerView.ViewHolder {

        private final ItemRecordCardBinding b;

        Holder(@NonNull ItemRecordCardBinding binding) {
            super(binding.getRoot());
            b = binding;
        }

        void bind(@NonNull MaintenanceDto request) {
            Context ctx = itemView.getContext();
            b.tvOverline.setText(priorityLabel(ctx, request.getPriority()));
            b.tvBadge.setText(statusLabel(ctx, request.getStatus()));
            b.tvTitle.setText(request.getTitle());
            String created = request.getCreatedAt() != null && request.getCreatedAt().length() >= 10
                    ? request.getCreatedAt().substring(0, 10) : "";
            b.tvMeta.setText(ctx.getString(R.string.maintenance_meta, created,
                    ctx.getString(R.string.maintenance_photos_count, request.getImages().size())));
            b.tvBody.setText(request.getDescription());

            b.layoutLines.removeAllViews();
            if (request.getAssignee() != null) {
                addLine(ctx, ctx.getString(R.string.maintenance_assignee, request.getAssignee()));
            }
            if (request.getCost() != null) {
                addLine(ctx, ctx.getString(R.string.maintenance_cost, DateTimeUtils.formatCurrencyBdt(request.getCost())));
            }
            if (request.getResolutionNote() != null) addLine(ctx, request.getResolutionNote());
            if (request.getBillId() != null) addLine(ctx, ctx.getString(R.string.maintenance_billed));

            boolean closed = "CLOSED".equals(request.getStatus());
            b.btnAction.setVisibility(onUpdate != null && !closed ? View.VISIBLE : View.GONE);
            b.btnAction.setText(R.string.maintenance_btn_update);
            b.btnAction.setOnClickListener(v -> {
                if (onUpdate != null) onUpdate.accept(request);
            });
        }

        private void addLine(@NonNull Context ctx, @NonNull String text) {
            TextView line = new TextView(ctx);
            TextViewCompat.setTextAppearance(line, R.style.ToLetTextCaption);
            line.setPadding(0, 4, 0, 4);
            line.setText(text);
            b.layoutLines.addView(line);
        }
    }
}
