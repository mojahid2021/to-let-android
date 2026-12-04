package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.databinding.ItemBillBinding;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/** Bill cards for the Bills screen. Action visibility mirrors website permissions and bill state. */
final class BillAdapter extends RecyclerView.Adapter<BillAdapter.Holder> {

    interface Listener {
        void onTogglePayments(@NonNull BillDto bill);

        void onRecordPayment(@NonNull BillDto bill);

        void onEdit(@NonNull BillDto bill);

        void onVoid(@NonNull BillDto bill);

        void onInvoice(@NonNull BillDto bill);

        void onPayment(@NonNull BillDto bill, @NonNull BillDto.Payment payment);
    }

    private final List<BillDto> items = new ArrayList<>();
    private final Listener listener;
    private final boolean canUpdate;
    private final boolean canVoid;
    private final boolean canRecordPayment;
    private final boolean canInvoice;
    private final boolean canReceipt;
    private final boolean canReverse;
    @Nullable private String expandedId;

    BillAdapter(
            @NonNull Listener listener,
            boolean canUpdate,
            boolean canVoid,
            boolean canRecordPayment,
            boolean canInvoice,
            boolean canReceipt,
            boolean canReverse
    ) {
        this.listener = listener;
        this.canUpdate = canUpdate;
        this.canVoid = canVoid;
        this.canRecordPayment = canRecordPayment;
        this.canInvoice = canInvoice;
        this.canReceipt = canReceipt;
        this.canReverse = canReverse;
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
            UiKit.attachPressScale(b.btnBillPay);
            UiKit.attachPressScale(b.btnBillPayments);
            UiKit.attachPressScale(b.btnBillInvoice);
            UiKit.attachPressScale(b.btnBillEdit);
            UiKit.attachPressScale(b.btnBillVoid);
        }

        void bind(@NonNull BillDto bill) {
            Context ctx = itemView.getContext();
            boolean voided = "VOID".equals(bill.getStatus());
            boolean unpaid = bill.getPaidAmount() == 0;
            boolean overdue = BillFormat.isOverdue(bill);
            double balance = bill.getBalance();

            b.ivBillKindIcon.setImageResource(BillFormat.kindIcon(bill.getKind()));
            String baseKind = BillFormat.kindLabel(ctx, bill.getKind());
            String kindHeader = (bill.getBillingMonth() != null && !bill.getBillingMonth().isEmpty())
                    ? baseKind + " · " + BillFormat.formatMonthDisplay(bill.getBillingMonth())
                    : baseKind;
            b.tvBillKind.setText(kindHeader);

            b.tvBillTitle.setText(bill.getTitle());
            b.tvBillStatus.setText(BillFormat.statusLabel(ctx, bill.getStatus()));
            BillFormat.applyStatusStyle(b.tvBillStatus, bill.getStatus(), overdue);

            b.tvBillMeta.setText(metaText(ctx, bill));
            b.tvBillOverdue.setVisibility(overdue ? View.VISIBLE : View.GONE);

            b.tvBillAmount.setText(DateTimeUtils.formatCurrencyBdt(bill.getAmount()));
            b.tvBillPaid.setText(DateTimeUtils.formatCurrencyBdt(bill.getPaidAmount()));
            b.tvBillBalance.setText(DateTimeUtils.formatCurrencyBdt(Math.max(0, balance)));
            if (voided || balance <= 0) {
                b.tvBillBalance.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
            } else if (overdue) {
                b.tvBillBalance.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_dark));
            } else {
                b.tvBillBalance.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            }

            if ("PARTIALLY_PAID".equals(bill.getStatus()) && bill.getAmount() > 0) {
                int pct = (int) Math.max(0, Math.min(100, Math.round((bill.getPaidAmount() * 100.0) / bill.getAmount())));
                b.progressBillPaid.setVisibility(View.VISIBLE);
                b.progressBillPaid.setProgress(pct);
            } else {
                b.progressBillPaid.setVisibility(View.GONE);
            }

            show(b.btnBillPay, canRecordPayment && BillFormat.isOpen(bill) && balance > 0);
            b.btnBillPay.setOnClickListener(v -> listener.onRecordPayment(bill));
            show(b.btnBillEdit, canUpdate && unpaid && !voided);
            b.btnBillEdit.setOnClickListener(v -> listener.onEdit(bill));
            show(b.btnBillVoid, canVoid && unpaid && !voided);
            b.btnBillVoid.setOnClickListener(v -> listener.onVoid(bill));
            show(b.btnBillInvoice, canInvoice && !voided);
            b.btnBillInvoice.setOnClickListener(v -> listener.onInvoice(bill));

            boolean expanded = bill.getId() != null && bill.getId().equals(expandedId);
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

            View divider = new View(ctx);
            divider.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle));
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 1));
            divLp.bottomMargin = UiKit.dp(ctx, 10);
            b.layoutBillPayments.addView(divider, divLp);

            if (bill.getPayments().isEmpty()) {
                TextView empty = new TextView(ctx);
                TextViewCompat.setTextAppearance(empty, R.style.ToLetTextCaption);
                empty.setText(R.string.bills_payments_empty);
                b.layoutBillPayments.addView(empty);
                return;
            }

            for (int i = 0; i < bill.getPayments().size(); i++) {
                BillDto.Payment payment = bill.getPayments().get(i);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(R.drawable.bg_bill_ledger_strip);
                row.setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 9), UiKit.dp(ctx, 10), UiKit.dp(ctx, 9));

                LinearLayout info = new LinearLayout(ctx);
                info.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                row.addView(info, infoLp);

                TextView top = new TextView(ctx);
                StringBuilder amountLine = new StringBuilder();
                if (payment.isReversal()) {
                    amountLine.append(ctx.getString(R.string.bills_reversal_prefix)).append(" · ");
                }
                amountLine.append(DateTimeUtils.formatCurrencyBdt(payment.getAmount()));
                if (payment.getMethod() != null) {
                    amountLine.append(" · ").append(BillFormat.methodLabel(ctx, payment.getMethod()));
                }
                top.setText(amountLine.toString());
                top.setTextSize(13f);
                top.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.archivo_bold));
                top.setTextColor(ContextCompat.getColor(ctx,
                        payment.isReversal() ? R.color.status_error_dark : R.color.text_primary));
                info.addView(top);

                StringBuilder subLine = new StringBuilder();
                if (payment.getReceiptNo() != null && !payment.getReceiptNo().isEmpty()) {
                    subLine.append('#').append(payment.getReceiptNo()).append(" · ");
                }
                subLine.append(BillFormat.datePart(payment.getPaidAt()));
                if (payment.getNote() != null && !payment.getNote().isEmpty()) {
                    subLine.append(" — ").append(payment.getNote());
                }
                TextView sub = new TextView(ctx);
                TextViewCompat.setTextAppearance(sub, R.style.ToLetTextCaption);
                sub.setText(subLine.toString());
                info.addView(sub);

                boolean reversed = false;
                for (BillDto.Payment other : bill.getPayments()) {
                    if (payment.getId() != null && payment.getId().equals(other.getReversesId())) {
                        reversed = true;
                        break;
                    }
                }
                boolean hasActions = canReceipt || (canReverse && !payment.isReversal() && !reversed);
                if (hasActions) {
                    row.setClickable(true);
                    row.setFocusable(true);
                    row.setOnClickListener(v -> listener.onPayment(bill, payment));
                    UiKit.attachPressScale(row);

                    ImageView chevron = new ImageView(ctx);
                    chevron.setImageResource(R.drawable.ic_chevron_right);
                    chevron.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.text_secondary));
                    chevron.setContentDescription(ctx.getString(R.string.bills_payment_receipt_hint));
                    LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                            UiKit.dp(ctx, 18), UiKit.dp(ctx, 18));
                    iconLp.setMarginStart(UiKit.dp(ctx, 8));
                    row.addView(chevron, iconLp);
                }

                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) {
                    rowLp.topMargin = UiKit.dp(ctx, 6);
                }
                b.layoutBillPayments.addView(row, rowLp);
            }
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
        } else if (bill.getBookingId() != null) {
            text.append(bill.getBookingId());
        }
        if (bill.getTenant() != null) {
            if (text.length() > 0) text.append(" · ");
            text.append(ctx.getString(R.string.bills_meta_tenant,
                    bill.getTenant().getFirstName(), bill.getTenant().getLastName(), bill.getTenant().getPhone()));
        }
        if (text.length() > 0) text.append(" · ");
        text.append(ctx.getString(R.string.bills_meta_line, BillFormat.datePart(bill.getDueDate())));
        return text.toString();
    }
}
