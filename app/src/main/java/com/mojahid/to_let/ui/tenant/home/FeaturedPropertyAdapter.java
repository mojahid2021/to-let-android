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
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FeaturedPropertyAdapter extends RecyclerView.Adapter<FeaturedPropertyAdapter.PropertyViewHolder> {

    public interface Listener {
        void onPropertyClicked(@NonNull PropertyDto property);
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
        binding.getRoot().setClipToOutline(true);
        binding.ivCover.setClipToOutline(true);
        UiKit.attachPressScale(binding.getRoot());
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

        FlatDto representativeFlat = pickRepresentativeFlat(item.getFlats());
        if (representativeFlat != null && representativeFlat.getRentAmount() > 0) {
            b.tvPrice.setText(DateTimeUtils.formatCurrencyBdt(representativeFlat.getRentAmount()));
            b.tvPrice.setTextSize(15f);
            b.tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));

            int beds = representativeFlat.getBedrooms();
            b.tvSpecMetric.setText(beds <= 0
                    ? "Studio"
                    : String.format(Locale.getDefault(), "%d %s", beds, beds == 1 ? "Bed" : "Beds"));
            b.ivSpecIcon.setVisibility(View.VISIBLE);
            b.ivSpecIcon.setImageResource(R.drawable.ic_bed);
            b.tvPeriod.setVisibility(View.VISIBLE);
            b.tvPeriod.setText(R.string.search_per_month_inline);
        } else {
            b.tvPrice.setText(R.string.search_contact_for_rent);
            b.tvPrice.setTextSize(13f);
            b.tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));

            int floors = item.getTotalFloors();
            if (floors > 0) {
                b.tvSpecMetric.setText(String.format(
                        Locale.getDefault(),
                        "%d %s",
                        floors,
                        floors == 1 ? "Floor" : "Floors"
                ));
                b.ivSpecIcon.setVisibility(View.VISIBLE);
                b.ivSpecIcon.setImageResource(R.drawable.ic_cat_apartment);
            } else {
                b.tvSpecMetric.setText(item.isAvailable()
                        ? ctx.getString(R.string.status_available)
                        : ctx.getString(R.string.status_unavailable));
                b.ivSpecIcon.setVisibility(View.GONE);
            }

            String city = item.getCity() != null ? item.getCity().trim() : "";
            if (!city.isEmpty()) {
                b.tvPeriod.setVisibility(View.VISIBLE);
                b.tvPeriod.setText(String.format(Locale.getDefault(), "| %s", city));
            } else {
                b.tvPeriod.setVisibility(View.GONE);
            }
        }

        b.getRoot().setOnClickListener(v -> listener.onPropertyClicked(item));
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
