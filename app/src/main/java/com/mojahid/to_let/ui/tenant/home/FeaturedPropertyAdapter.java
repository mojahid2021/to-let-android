package com.mojahid.to_let.ui.tenant.home;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemPropertyFeaturedBinding;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FeaturedPropertyAdapter extends RecyclerView.Adapter<FeaturedPropertyAdapter.PropertyViewHolder> {

    public interface Listener {
        void onPropertyClicked(@NonNull PropertyDto property);

        void onBookmarkToggled(@NonNull PropertyDto property, int position);

        boolean isSaved(@NonNull String propertyId);
    }

    private final List<PropertyDto> items = new ArrayList<>();
    private final Listener listener;

    public FeaturedPropertyAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<PropertyDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PropertyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPropertyFeaturedBinding binding = ItemPropertyFeaturedBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new PropertyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PropertyViewHolder holder, int position) {
        PropertyDto item = items.get(position);
        ItemPropertyFeaturedBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        String coverKey = item.getImages().isEmpty() ? null : item.getImages().get(0);
        ImageLoader.loadMediaKey(b.ivCover, coverKey);

        b.tvTitle.setText(item.getTitle());

        String address = item.getAddress() != null ? item.getAddress().trim() : "";
        String city = item.getCity() != null ? item.getCity().trim() : "";
        b.tvAddress.setText(city.isEmpty() ? address : (address.isEmpty() ? city : address + ", " + city));

        FlatDto representativeFlat = pickRepresentativeFlat(item.getFlats());
        if (representativeFlat != null) {
            if (representativeFlat.getRentAmount() > 0) {
                b.layoutPrice.setVisibility(View.VISIBLE);
                b.tvPrice.setText(DateTimeUtils.formatCurrencyBdt(representativeFlat.getRentAmount()));
            } else {
                b.layoutPrice.setVisibility(View.GONE);
            }

            b.ivBedsIcon.setImageResource(R.drawable.ic_bed);
            int beds = representativeFlat.getBedrooms();
            String bedsLabel = beds <= 0
                    ? "Studio"
                    : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds");
            b.tvBedsChip.setText(bedsLabel);

            b.layoutBathsPill.setVisibility(View.VISIBLE);
            b.ivBathsIcon.setImageResource(R.drawable.ic_bath);
            int baths = representativeFlat.getBathrooms();
            String bathsLabel = String.format(
                    Locale.getDefault(),
                    "%d %s",
                    baths,
                    baths == 1 ? "Bath" : "Baths"
            );
            b.tvBathsChip.setText(bathsLabel);
        } else {
            b.layoutPrice.setVisibility(View.GONE);
            b.ivBedsIcon.setImageResource(R.drawable.ic_cat_apartment);
            int floors = item.getTotalFloors();
            b.tvBedsChip.setText(String.format(
                    Locale.getDefault(),
                    "%d %s",
                    floors,
                    floors == 1 ? "Floor" : "Floors"
            ));

            b.layoutBathsPill.setVisibility(View.VISIBLE);
            b.ivBathsIcon.setImageResource(R.drawable.ic_cat_house);
            b.tvBathsChip.setText(item.isAvailable() ? "Available" : "Occupied");
        }

        b.tvTypeChip.setText(formatPropertyType(item.getPropertyType()));

        boolean saved = item.getId() != null && listener.isSaved(item.getId());
        b.btnBookmark.setImageResource(R.drawable.ic_heart_filled);
        b.btnBookmark.setColorFilter(ContextCompat.getColor(
                ctx,
                saved ? R.color.favorite_heart : R.color.white
        ));

        b.getRoot().setOnClickListener(v -> listener.onPropertyClicked(item));
        b.btnFavoriteContainer.setOnClickListener(v ->
                listener.onBookmarkToggled(item, holder.getBindingAdapterPosition())
        );
    }

    @Nullable
    private static FlatDto pickRepresentativeFlat(@NonNull List<FlatDto> flats) {
        if (flats.isEmpty()) return null;
        FlatDto bestAvailable = null;
        FlatDto bestAny = null;
        for (FlatDto flat : flats) {
            if (bestAny == null || (flat.getRentAmount() > 0 && flat.getRentAmount() < bestAny.getRentAmount())) {
                bestAny = flat;
            }
            if (flat.isAvailable()) {
                if (bestAvailable == null || (flat.getRentAmount() > 0 && flat.getRentAmount() < bestAvailable.getRentAmount())) {
                    bestAvailable = flat;
                }
            }
        }
        return bestAvailable != null ? bestAvailable : bestAny;
    }

    @NonNull
    private static String formatPropertyType(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Apartment";
        }
        String upper = raw.trim().toUpperCase(Locale.US);
        if ("HOUSE".equals(upper)) return "House";
        if ("VILLA".equals(upper)) return "Villa";
        if ("APARTMENT".equals(upper)) return "Apartment";
        String lower = upper.toLowerCase(Locale.US);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PropertyViewHolder extends RecyclerView.ViewHolder {
        final ItemPropertyFeaturedBinding binding;

        PropertyViewHolder(@NonNull ItemPropertyFeaturedBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
