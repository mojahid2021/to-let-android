package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemLandlordBuildingBinding;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LandlordBuildingAdapter extends RecyclerView.Adapter<LandlordBuildingAdapter.Holder> {

    public interface OnBuildingClickListener {
        void onEditBuilding(@NonNull PropertyDto property);

        void onToggleListing(@NonNull PropertyDto property);
    }

    private final List<PropertyDto> items = new ArrayList<>();
    private final OnBuildingClickListener listener;
    private boolean canToggleListing = false;

    public LandlordBuildingAdapter(@NonNull OnBuildingClickListener listener) {
        this.listener = listener;
    }

    public void setCanToggleListing(boolean canToggleListing) {
        this.canToggleListing = canToggleListing;
    }

    public void submitList(@NonNull List<PropertyDto> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLandlordBuildingBinding binding = ItemLandlordBuildingBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PropertyDto item = items.get(position);
        Context ctx = holder.itemView.getContext();

        String cover = item.getImages().isEmpty() ? null : item.getImages().get(0);
        ImageLoader.loadMediaKey(holder.binding.ivBuildingPhoto, cover);

        holder.binding.tvBuildingTitle.setText(item.getTitle() != null ? item.getTitle() : "Building");
        String address = item.getAddress() != null ? item.getAddress() : "";
        String city = item.getCity() != null ? item.getCity() : "";
        holder.binding.tvBuildingAddress.setText(
                city.isEmpty() ? address : (address.isEmpty() ? city : address + ", " + city)
        );

        int totalFlats = item.getFlats().size();
        int freeFlats = item.getAvailableFlatCount();
        holder.binding.tvBuildingMeta.setText(String.format(
                Locale.US,
                "%d %s · %d %s listed",
                item.getTotalFloors(),
                item.getTotalFloors() == 1 ? "floor" : "floors",
                totalFlats,
                totalFlats == 1 ? "flat" : "flats"
        ));

        if (freeFlats > 0) {
            holder.binding.tvFreeFlatsPill.setText(String.format(
                    Locale.US, "%d %s free", freeFlats, freeFlats == 1 ? "flat" : "flats"
            ));
            holder.binding.tvFreeFlatsPill.setBackgroundResource(R.drawable.bg_pill_mint);
            holder.binding.tvFreeFlatsPill.setTextColor(ContextCompat.getColor(ctx, R.color.status_success_dark));
        } else {
            holder.binding.tvFreeFlatsPill.setText("All flats rented");
            holder.binding.tvFreeFlatsPill.setBackgroundResource(R.drawable.bg_pill_grey);
            holder.binding.tvFreeFlatsPill.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        }

        holder.binding.btnListingState.setVisibility(canToggleListing ? android.view.View.VISIBLE : android.view.View.GONE);
        holder.binding.btnListingState.setText("AVAILABLE".equalsIgnoreCase(item.getStatus())
                ? R.string.listing_pause : R.string.listing_publish);
        holder.binding.btnListingState.setOnClickListener(v -> listener.onToggleListing(item));
        holder.binding.btnEditBuilding.setOnClickListener(v -> listener.onEditBuilding(item));
        holder.itemView.setOnClickListener(v -> listener.onEditBuilding(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemLandlordBuildingBinding binding;

        Holder(@NonNull ItemLandlordBuildingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
