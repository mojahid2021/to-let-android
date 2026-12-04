package com.mojahid.to_let.ui.deposits;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.databinding.ItemRecordCardBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class DepositAdapter extends RecyclerView.Adapter<DepositAdapter.Holder> {

    private final List<DepositDto> items = new ArrayList<>();
    private final Consumer<DepositDto> onMovement;

    /** onMovement is null when the caller cannot record movements. */
    DepositAdapter(Consumer<DepositDto> onMovement) {
        this.onMovement = onMovement;
    }

    void submit(@NonNull List<DepositDto> deposits) {
        items.clear();
        items.addAll(deposits);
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

    static String typeLabel(@NonNull Context ctx, String type) {
        if ("DEDUCTED".equals(type)) return ctx.getString(R.string.deposits_type_deducted);
        if ("REFUNDED".equals(type)) return ctx.getString(R.string.deposits_type_refunded);
        return ctx.getString(R.string.deposits_type_received);
    }

    final class Holder extends RecyclerView.ViewHolder {

        private final ItemRecordCardBinding b;

        Holder(@NonNull ItemRecordCardBinding binding) {
            super(binding.getRoot());
            b = binding;
        }

        void bind(@NonNull DepositDto deposit) {
            Context ctx = itemView.getContext();
            b.tvOverline.setText("ADVANCE".equals(deposit.getKind())
                    ? R.string.deposits_kind_advance : R.string.deposits_kind_deposit);
            b.tvBadge.setText(ctx.getString(R.string.deposits_balance,
                    DateTimeUtils.formatCurrencyBdt(deposit.getBalance())));
            b.tvTitle.setText(DateTimeUtils.formatCurrencyBdt(deposit.getAmount()));
            b.tvMeta.setText(ctx.getString(R.string.deposits_summary,
                    DateTimeUtils.formatCurrencyBdt(deposit.getReceived()),
                    DateTimeUtils.formatCurrencyBdt(deposit.getDeducted()),
                    DateTimeUtils.formatCurrencyBdt(deposit.getRefunded())));
            boolean hasNote = deposit.getNote() != null && !deposit.getNote().isEmpty();
            b.tvBody.setVisibility(hasNote ? View.VISIBLE : View.GONE);
            b.tvBody.setText(deposit.getNote());

            b.layoutLines.removeAllViews();
            for (DepositDto.Transaction tx : deposit.getTransactions()) {
                StringBuilder text = new StringBuilder(typeLabel(ctx, tx.getType()))
                        .append(" · ").append(DateTimeUtils.formatCurrencyBdt(tx.getAmount()));
                if (tx.getCreatedAt() != null && tx.getCreatedAt().length() >= 10) {
                    text.append(" · ").append(tx.getCreatedAt(), 0, 10);
                }
                if (tx.getNote() != null && !tx.getNote().isEmpty()) text.append(" — ").append(tx.getNote());
                TextView line = new TextView(ctx);
                TextViewCompat.setTextAppearance(line, R.style.ToLetTextCaption);
                line.setPadding(0, 4, 0, 4);
                line.setText(text);
                b.layoutLines.addView(line);
            }

            b.btnAction.setVisibility(onMovement != null ? View.VISIBLE : View.GONE);
            b.btnAction.setText(R.string.deposits_btn_movement);
            b.btnAction.setOnClickListener(v -> {
                if (onMovement != null) onMovement.accept(deposit);
            });
        }
    }
}
