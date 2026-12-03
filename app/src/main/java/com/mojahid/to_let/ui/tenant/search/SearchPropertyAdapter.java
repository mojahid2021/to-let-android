package com.mojahid.to_let.ui.tenant.search;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemSearchPropertyBinding;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchPropertyAdapter extends RecyclerView.Adapter<SearchPropertyAdapter.ViewHolder> {

    public interface OnPropertyClickListener {
        void onPropertyClick(@NonNull PropertyDto property);
    }

    private final List<PropertyDto> items = new ArrayList<>();
    private final OnPropertyClickListener listener;

    public SearchPropertyAdapter(@NonNull OnPropertyClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<PropertyDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSearchPropertyBinding binding = ItemSearchPropertyBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PropertyDto item = items.get(position);
        ItemSearchPropertyBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        String cover = item.getImages().isEmpty() ? null : item.getImages().get(0);
        ImageLoader.loadMediaKey(b.ivThumb, cover);

        b.tvTitle.setText(item.getTitle());

        String type = formatType(item.getPropertyType());
        String city = item.getCity() != null && !item.getCity().trim().isEmpty()
                ? item.getCity().trim()
                : (item.getAddress() != null ? item.getAddress().trim() : "");

        FlatDto flat = pickFirstFlat(item.getFlats());
        if (flat != null) {
            b.ivSpecTopLeft.setImageResource(R.drawable.ic_bed);
            int beds = flat.getBedrooms();
            b.tvSpecTopLeft.setText(beds <= 0
                    ? "Studio"
                    : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bedroom" : "Bedrooms"));

            b.ivSpecTopRight.setImageResource(R.drawable.ic_bath);
            int baths = flat.getBathrooms();
            b.tvSpecTopRight.setText(String.format(
                    Locale.getDefault(),
                    "%d %s",
                    baths,
                    baths == 1 ? "Bathroom" : "Bathrooms"
            ));

            b.ivSpecBottomLeft.setImageResource(R.drawable.ic_location_pin_outline);
            b.tvSpecBottomLeft.setText(city);

            b.ivSpecBottomRight.setImageResource(R.drawable.ic_area_sqft);
            if (flat.getSizeSqFt() != null && flat.getSizeSqFt() > 0) {
                b.tvSpecBottomRight.setText(String.format(Locale.US, "%,d Sqft", flat.getSizeSqFt()));
            } else {
                b.tvSpecBottomRight.setText(type);
            }
        } else {
            b.ivSpecTopLeft.setImageResource(R.drawable.ic_cat_apartment);
            int floors = item.getTotalFloors();
            b.tvSpecTopLeft.setText(String.format(
                    Locale.getDefault(),
                    "%d %s",
                    floors,
                    floors == 1 ? "Floor" : "Floors"
            ));

            b.ivSpecTopRight.setImageResource(R.drawable.ic_cat_house);
            b.tvSpecTopRight.setText(type);

            b.ivSpecBottomLeft.setImageResource(R.drawable.ic_location_pin_outline);
            b.tvSpecBottomLeft.setText(city);

            b.ivSpecBottomRight.setImageResource(R.drawable.ic_area_sqft);
            String addr = item.getAddress() != null ? item.getAddress().trim() : "";
            b.tvSpecBottomRight.setText(addr.isEmpty() ? "Verified" : addr);
        }

        boolean available = item.isAvailable();
        b.tvStatusPill.setText(available ? R.string.status_available : R.string.status_unavailable);
        b.tvStatusPill.setBackgroundResource(
                available ? R.drawable.bg_pill_available_solid : R.drawable.bg_pill_grey
        );
        b.tvStatusPill.setTextColor(ContextCompat.getColor(
                ctx,
                available ? R.color.white : R.color.text_secondary
        ));

        b.getRoot().setOnClickListener(v -> listener.onPropertyClick(item));
    }

    @Nullable
    private static FlatDto pickFirstFlat(@NonNull List<FlatDto> flats) {
        if (flats.isEmpty()) return null;
        for (FlatDto flat : flats) {
            if (flat.isAvailable()) return flat;
        }
        return flats.get(0);
    }

    @NonNull
    private static String formatType(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Apartment";
        String upper = raw.trim().toUpperCase(Locale.US);
        switch (upper) {
            case "HOUSE":
                return "House";
            case "VILLA":
                return "Villa";
            case "APARTMENT":
                return "Apartment";
            default:
                String lower = upper.toLowerCase(Locale.US);
                return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemSearchPropertyBinding binding;

        ViewHolder(@NonNull ItemSearchPropertyBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
