package com.mojahid.to_let.ui.tenant.search;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemSearchPropertyBinding;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.ArrayList;
import java.util.List;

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
        binding.getRoot().setClipToOutline(true);
        binding.ivCover.setClipToOutline(true);
        UiKit.attachPressScale(binding.getRoot());
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PropertyDto item = items.get(position);
        ItemSearchPropertyBinding b = holder.binding;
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
        b.getRoot().setOnClickListener(v -> listener.onPropertyClick(item));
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
