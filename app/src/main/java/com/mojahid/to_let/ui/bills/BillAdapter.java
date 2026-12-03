package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.databinding.ItemBillBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/** Bill cards for the Bills tab. Button visibility follows the same rules as the website. */
final class BillAdapter extends RecyclerView.Adapter<BillAdapter.Holder> {

    interface Listener {
        void onTogglePayments(@NonNull BillDto bill);

        void onRecordPayment(@NonNull BillDto bill);

        void onEdit(@NonNull BillDto bill);

        void onVoid(@NonNull BillDto bill);
    }

    private final List<BillDto> items = new ArrayList<>();
    private final Listener listener;
    private final boolean canUpdate;
    private final boolean canVoid;
    private final boolean canRecordPayment;
    @Nullable private String expandedId;

    BillAdapter(@NonNull Listener listener, boolean canUpdate, boolean canVoid, boolean canRecordPayment) {
        this.listener = listener;
        this.canUpdate = canUpdate;
        this.canVoid = canVoid;
        this.canRecordPayment = canRecordPayment;
    }

    void submit(@NonNull List<BillDto> bills, @Nullable String expandedBillId) {
        items.clear();
        items.addAll(bills);
        expandedId = expandedBillId;
        notifyDataSetChanged();
    }

    void setExpandedId(@Nullable String id) {
        expandedId = id;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBillBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class Holder extends RecyclerView.ViewHolder {

        private final ItemBillBinding b;

        Holder(@NonNull ItemBillBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(@NonNull BillDto bill) {
            Context ctx = itemView.getContext();
            boolean voided = "VOID".equals(bill.getStatus());
            boolean unpaid = bill.getPaidAmount() == 0;
            double balance = bill.getBalance();

            b.tvBillKind.setText(BillFormat.kindLabel(ctx, bill.getKind()));
            b.tvBillStatus.setText(BillFormat.statusLabel(ctx, bill.getStatus()));
            BillFormat.applyStatusStyle(b.tvBillStatus, bill.getStatus());
            b.tvBillTitle.setText(bill.getTitle());
            b.tvBillMeta.setText(metaText(ctx, bill));
            b.tvBillAmount.setText(DateTimeUtils.formatCurrencyBdt(bill.getAmount()));
            b.tvBillOverdue.setVisibility(BillFormat.isOverdue(bill) ? View.VISIBLE : View.GONE);
            b.tvBillBalance.setText(ctx.getString(R.string.bills_paid_balance,
                    DateTimeUtils.formatCurrencyBdt(bill.getPaidAmount()),
                    DateTimeUtils.formatCurrencyBdt(balance)));

            show(b.btnBillPay, canRecordPayment && BillFormat.isOpen(bill) && balance > 0);
            b.btnBillPay.setOnClickListener(v -> listener.onRecordPayment(bill));
            show(b.btnBillEdit, canUpdate && unpaid && !voided);
            b.btnBillEdit.setOnClickListener(v -> listener.onEdit(bill));
            show(b.btnBillVoid, canVoid && unpaid && !voided);
            b.btnBillVoid.setOnClickListener(v -> listener.onVoid(bill));

            boolean expanded = bill.getId().equals(expandedId);
            b.btnBillPayments.setText(expanded
                    ? ctx.getString(R.string.bills_btn_payments_hide)
                    : ctx.getString(R.string.bills_btn_payments_show, bill.getPayments().size()));
            b.btnBillPayments.setOnClickListener(v -> listener.onTogglePayments(bill));
            bindPayments(ctx, bill, expanded);
        }

        private void bindPayments(@NonNull Context ctx, @NonNull BillDto bill, boolean expanded) {
            b.layoutBillPayments.removeAllViews();
            b.layoutBillPayments.setVisibility(expanded ? View.VISIBLE : View.GONE);
            if (!expanded) return;

            if (bill.getPayments().isEmpty()) {
                TextView empty = line(ctx);
                empty.setText(R.string.bills_payments_empty);
                b.layoutBillPayments.addView(empty);
                return;
            }
            for (BillDto.Payment payment : bill.getPayments()) {
                StringBuilder text = new StringBuilder(DateTimeUtils.formatCurrencyBdt(payment.getAmount()));
                if (payment.getMethod() != null) {
                    text.append(" · ").append(BillFormat.methodLabel(ctx, payment.getMethod()));
                }
                text.append(" · ").append(BillFormat.datePart(payment.getPaidAt()));
                if (payment.getNote() != null && !payment.getNote().isEmpty()) {
                    text.append(" — ").append(payment.getNote());
                }
                TextView row = line(ctx);
                row.setText(text);
                b.layoutBillPayments.addView(row);
            }
        }

        private TextView line(@NonNull Context ctx) {
            TextView view = new TextView(ctx);
            TextViewCompat.setTextAppearance(view, R.style.ToLetTextCaption);
            view.setPadding(0, 4, 0, 4);
            return view;
        }

        private void show(@NonNull View view, boolean visible) {
            view.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private static String metaText(@NonNull Context ctx, @NonNull BillDto bill) {
        StringBuilder text = new StringBuilder();
        if (bill.getFlat() != null) {
            text.append(ctx.getString(R.string.bills_meta_flat,
                    bill.getFlat().getFlatNumber(), bill.getFlat().getFloorNumber()));
        } else {
            text.append(bill.getBookingId());
        }
        if (bill.getTenant() != null) {
            text.append(" · ").append(ctx.getString(R.string.bills_meta_tenant,
                    bill.getTenant().getFirstName(), bill.getTenant().getLastName(), bill.getTenant().getPhone()));
        }
        text.append(" · ").append(ctx.getString(R.string.bills_meta_line,
                bill.getBillingMonth(), BillFormat.datePart(bill.getDueDate())));
        return text.toString();
    }
}
