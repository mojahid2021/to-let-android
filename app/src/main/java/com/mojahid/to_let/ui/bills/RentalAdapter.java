package com.mojahid.to_let.ui.bills;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.databinding.ItemBillRentalBinding;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/** Active rental cards: each one opens the add-utility-bill sheet for that booking. */
final class RentalAdapter extends RecyclerView.Adapter<RentalAdapter.Holder> {

    interface Listener {
        void onAddUtility(@NonNull BillRentalDto rental);
    }

    private final List<BillRentalDto> items = new ArrayList<>();
    private final Listener listener;
    private final boolean canAddBill;

    RentalAdapter(@NonNull Listener listener, boolean canAddBill) {
        this.listener = listener;
        this.canAddBill = canAddBill;
    }

    void submit(@NonNull List<BillRentalDto> rentals) {
        items.clear();
        items.addAll(rentals);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBillRentalBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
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

        private final ItemBillRentalBinding b;

        Holder(@NonNull ItemBillRentalBinding binding) {
            super(binding.getRoot());
            this.b = binding;
            UiKit.attachPressScale(b.btnRentalAdd);
        }

        void bind(@NonNull BillRentalDto rental) {
            Context ctx = itemView.getContext();
            BillRentalDto.Property property = rental.getProperty();
            BillRentalDto.Flat flat = rental.getFlat();
            BillRentalDto.Tenant tenant = rental.getTenant();

            b.tvRentalTitle.setText(ctx.getString(R.string.bills_rental_title,
                    property != null ? property.getTitle() : "", flat != null ? flat.getFlatNumber() : ""));
            b.tvRentalRent.setText(ctx.getString(R.string.bills_rental_rent,
                    flat != null ? DateTimeUtils.formatCurrencyBdt(flat.getRentAmount()) : ""));
            b.tvRentalFloor.setText(ctx.getString(R.string.bills_rental_floor,
                    flat != null ? flat.getFloorNumber() : 0,
                    property != null ? property.getAddress() : "",
                    property != null ? property.getCity() : ""));
            if (tenant != null) {
                b.tvRentalTenant.setText(ctx.getString(R.string.bills_rental_tenant,
                        tenant.getFirstName(), tenant.getLastName()));
                b.tvRentalTenantLine.setText(ctx.getString(R.string.bills_rental_tenant_line,
                        tenant.getPhone(), BillFormat.datePart(rental.getStartDate())));
            }
            b.btnRentalAdd.setVisibility(canAddBill ? View.VISIBLE : View.GONE);
            b.btnRentalAdd.setOnClickListener(v -> listener.onAddUtility(rental));
        }
    }
}
