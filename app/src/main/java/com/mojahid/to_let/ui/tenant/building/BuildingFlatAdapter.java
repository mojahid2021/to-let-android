package com.mojahid.to_let.ui.tenant.building;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.databinding.ItemBuildingFlatBinding;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BuildingFlatAdapter extends RecyclerView.Adapter<BuildingFlatAdapter.FlatViewHolder> {

    public interface OnFlatClickListener {
        void onFlatClick(@NonNull FlatDto flat);
    }

    private final List<FlatDto> items = new ArrayList<>();
    private final List<String> fallbackImages = new ArrayList<>();
    private final OnFlatClickListener listener;

    public BuildingFlatAdapter(@NonNull OnFlatClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<FlatDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public void setFallbackImages(@NonNull List<String> images) {
        fallbackImages.clear();
        fallbackImages.addAll(images);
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
        binding.getRoot().setClipToOutline(true);
        binding.cardFlatThumb.setClipToOutline(true);
        UiKit.attachPressScale(binding.getRoot());
        return new FlatViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull FlatViewHolder holder, int position) {
        FlatDto flat = items.get(position);
        ItemBuildingFlatBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        boolean available = flat.isAvailable();
        String flatNo = flat.getFlatNumber() != null && !flat.getFlatNumber().trim().isEmpty()
                ? flat.getFlatNumber().trim()
                : "-";
        b.tvFlatNumber.setText(ctx.getString(R.string.building_flat_card_title, flatNo));
        b.tvFlatFloorBadge.setText(ctx.getString(R.string.building_flat_floor_badge, flat.getFloorNumber()));

        String photoKey = !flat.getImages().isEmpty()
                ? flat.getImages().get(0)
                : (!fallbackImages.isEmpty() ? fallbackImages.get(0) : null);
        if (photoKey != null && !photoKey.trim().isEmpty()) {
            b.ivFlatPhoto.setVisibility(View.VISIBLE);
            b.ivFlatThumbIcon.setVisibility(View.GONE);
            b.ivFlatPhoto.setAlpha(available ? 1f : 0.65f);
            ImageLoader.loadMediaKey(b.ivFlatPhoto, photoKey);
        } else {
            b.ivFlatPhoto.setVisibility(View.GONE);
            b.ivFlatThumbIcon.setVisibility(View.VISIBLE);
            b.ivFlatThumbIcon.setAlpha(available ? 0.85f : 0.5f);
        }

        b.tvFlatRent.setText(DateTimeUtils.formatCurrencyBdt(flat.getRentAmount()));

        String availableFrom = flat.getAvailableFrom();
        if (availableFrom != null && !availableFrom.trim().isEmpty()) {
            b.tvFlatAvailDate.setText(ctx.getString(
                    R.string.building_flat_from_date,
                    DateTimeUtils.formatDateShort(availableFrom)
            ));
            b.tvFlatAvailDate.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            ImageViewCompat.setImageTintList(
                    b.ivFlatAvailIcon,
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.text_muted))
            );
        } else if (available) {
            b.tvFlatAvailDate.setText(R.string.building_flat_ready_visit);
            int readyColor = ContextCompat.getColor(ctx, R.color.status_success_dark);
            b.tvFlatAvailDate.setTextColor(readyColor);
            ImageViewCompat.setImageTintList(b.ivFlatAvailIcon, ColorStateList.valueOf(readyColor));
        } else {
            b.tvFlatAvailDate.setText(R.string.building_flat_occupied);
            int mutedColor = ContextCompat.getColor(ctx, R.color.text_muted);
            b.tvFlatAvailDate.setTextColor(mutedColor);
            ImageViewCompat.setImageTintList(b.ivFlatAvailIcon, ColorStateList.valueOf(mutedColor));
        }

        int beds = flat.getBedrooms();
        b.tvFlatBedsPill.setText(beds == 0
                ? "Studio"
                : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds"));

        int baths = flat.getBathrooms();
        b.tvFlatBathsPill.setText(String.format(
                Locale.getDefault(),
                "%d %s",
                baths,
                baths == 1 ? "Bath" : "Baths"
        ));

        if (flat.getSizeSqFt() != null && flat.getSizeSqFt() > 0) {
            b.groupFlatSize.setVisibility(View.VISIBLE);
            b.tvFlatSizePill.setText(String.format(Locale.US, "%,d sqft", flat.getSizeSqFt()));
        } else {
            b.groupFlatSize.setVisibility(View.GONE);
        }

        if (flat.getSeats() > 1) {
            b.tvFlatSeatsMeta.setVisibility(View.VISIBLE);
            b.tvFlatSeatsMeta.setText(String.format(
                    Locale.getDefault(),
                    "· %s",
                    ctx.getString(R.string.building_flat_seats_suffix, flat.getSeats())
            ));
        } else {
            b.tvFlatSeatsMeta.setVisibility(View.GONE);
        }

        b.tvFlatStatus.setText(available ? R.string.status_available : R.string.property_status_rented);
        b.tvFlatStatus.setBackgroundResource(available ? R.drawable.bg_pill_mint : R.drawable.bg_pill_grey);
        b.tvFlatStatus.setTextColor(ContextCompat.getColor(
                ctx,
                available ? R.color.status_success_dark : R.color.text_secondary
        ));

        int actionColor = ContextCompat.getColor(
                ctx,
                available ? R.color.brand_primary : R.color.text_secondary
        );
        b.pillFlatAction.setBackgroundResource(available ? R.drawable.bg_pill_blue : R.drawable.bg_pill_grey);
        b.tvFlatAction.setText(available ? R.string.building_flat_inspect : R.string.building_flat_view);
        b.tvFlatAction.setTextColor(actionColor);
        ImageViewCompat.setImageTintList(b.ivFlatActionChevron, ColorStateList.valueOf(actionColor));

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
