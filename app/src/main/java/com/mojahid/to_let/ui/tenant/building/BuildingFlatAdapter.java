package com.mojahid.to_let.ui.tenant.building;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.databinding.ItemBuildingFlatBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BuildingFlatAdapter extends RecyclerView.Adapter<BuildingFlatAdapter.FlatViewHolder> {

    public interface OnFlatClickListener {
        void onFlatClick(@NonNull FlatDto flat);
    }

    private final List<FlatDto> items = new ArrayList<>();
    private final OnFlatClickListener listener;

    public BuildingFlatAdapter(@NonNull OnFlatClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<FlatDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FlatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBuildingFlatBinding binding = ItemBuildingFlatBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new FlatViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull FlatViewHolder holder, int position) {
        FlatDto flat = items.get(position);
        ItemBuildingFlatBinding b = holder.binding;

        boolean available = flat.isAvailable();
        b.tvFlatNumber.setText(flat.getFlatNumber() != null ? flat.getFlatNumber() : "-");
        b.tvFlatNumber.setBackgroundResource(available ? R.drawable.bg_badge_navy : R.drawable.bg_badge_grey);
        b.tvFlatNumber.setTextColor(ContextCompat.getColor(
                b.getRoot().getContext(),
                available ? R.color.white : R.color.text_secondary
        ));

        String bedLabel = flat.getBedrooms() == 0
                ? "Studio"
                : flat.getBedrooms() + (flat.getBedrooms() == 1 ? " bedroom" : " bedrooms");
        b.tvFlatHeadline.setText(String.format(
                Locale.getDefault(),
                "Floor %d · %s",
                flat.getFloorNumber(),
                bedLabel
        ));
        b.tvFlatHeadline.setTextColor(ContextCompat.getColor(
                b.getRoot().getContext(),
                available ? R.color.text_primary : R.color.text_secondary
        ));

        String sizePart = flat.getSizeSqFt() != null
                ? String.format(Locale.US, "%,d sq ft · ", flat.getSizeSqFt())
                : "";
        b.tvFlatSpecs.setText(String.format(
                Locale.getDefault(),
                "%s%d %s",
                sizePart,
                flat.getBathrooms(),
                flat.getBathrooms() == 1 ? "bath" : "baths"
        ));

        b.tvFlatRent.setText(DateTimeUtils.formatCurrencyBdt(flat.getRentAmount()));

        b.tvFlatStatus.setText(available ? "Available" : "Rented");
        b.tvFlatStatus.setBackgroundResource(available ? R.drawable.bg_pill_available_solid : R.drawable.bg_pill_grey);
        b.tvFlatStatus.setTextColor(ContextCompat.getColor(
                b.getRoot().getContext(),
                available ? R.color.white : R.color.text_secondary
        ));

        b.getRoot().setOnClickListener(v -> listener.onFlatClick(flat));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FlatViewHolder extends RecyclerView.ViewHolder {
        final ItemBuildingFlatBinding binding;

        FlatViewHolder(@NonNull ItemBuildingFlatBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
