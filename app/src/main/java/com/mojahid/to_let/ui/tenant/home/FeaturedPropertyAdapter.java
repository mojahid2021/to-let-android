package com.mojahid.to_let.ui.tenant.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemPropertyFeaturedBinding;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.ArrayList;
import java.util.List;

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
        PropertyCardBinder.bind(
                b.ivCover,
                b.ivEmptyIcon,
                b.tvTypeBadge,
                b.tvStatusBadge,
                b.tvTitle,
                b.layoutLocation,
                b.tvLocation,
                b.tvPricePrefix,
                b.tvPrice,
                b.tvPeriod,
                b.ivSpecIcon,
                b.tvSpecMetric,
                b.tvMetaExtra,
                item
        );
        b.getRoot().setOnClickListener(v -> listener.onPropertyClicked(item));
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
