package com.mojahid.to_let.ui.saved;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.LandlordSummaryDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.ItemSavedHomeBinding;
import com.mojahid.to_let.ui.common.PropertyCardBinder;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adapter for saved homes rendered as rich vertical cards. */
public class SavedPropertyAdapter extends RecyclerView.Adapter<SavedPropertyAdapter.ViewHolder> {

    public interface Listener {
        void onOpen(@NonNull PropertyDto property);
        void onRemove(@NonNull PropertyDto property);
    }

    private final List<PropertyDto> items = new ArrayList<>();
    private final Listener listener;

    public SavedPropertyAdapter(@NonNull Listener listener) {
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
        ItemSavedHomeBinding binding = ItemSavedHomeBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        binding.getRoot().setClipToOutline(true);
        binding.ivCover.setClipToOutline(true);
        UiKit.attachPressScale(binding.getRoot());
        UiKit.attachPressScale(binding.btnRemoveHeart);
        UiKit.attachPressScale(binding.btnViewHome);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PropertyDto item = items.get(position);
        ItemSavedHomeBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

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

        int avail = item.getAvailableFlatCount();
        if (avail > 0) {
            b.tvFlatsBadge.setVisibility(View.VISIBLE);
            b.tvFlatsBadge.setText(ctx.getResources().getQuantityString(R.plurals.home_flats_available, avail, avail));
        } else {
            b.tvFlatsBadge.setVisibility(View.GONE);
        }

        b.btnRemoveHeart.setContentDescription(ctx.getString(R.string.saved_remove, item.getTitle()));
        b.tvFooterNote.setText(buildFooterNote(ctx, item));

        View.OnClickListener openListener = v -> listener.onOpen(item);
        b.getRoot().setOnClickListener(openListener);
        b.btnViewHome.setOnClickListener(openListener);
        b.btnRemoveHeart.setOnClickListener(v -> listener.onRemove(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    private static String buildFooterNote(@NonNull Context ctx, @NonNull PropertyDto item) {
        List<String> parts = new ArrayList<>();
        String furnishing = formatLabel(item.getFurnishing());
        if (!furnishing.isEmpty()) parts.add(furnishing);
        String occupancy = formatLabel(item.getOccupancyPreference());
        if (!occupancy.isEmpty()) parts.add(occupancy);
        if (Boolean.TRUE.equals(item.getPetsAllowed())) {
            parts.add(ctx.getString(R.string.property_pets_ok));
        }
        if (parts.isEmpty()) {
            LandlordSummaryDto landlord = item.getLandlord();
            if (landlord != null && !landlord.getFullName().trim().isEmpty()) {
                parts.add(landlord.getFullName().trim());
            } else {
                parts.add(PropertyCardBinder.formatPropertyType(ctx, item.getPropertyType()));
            }
        }
        return TextUtils.join(" · ", parts.size() > 2 ? parts.subList(0, 2) : parts);
    }

    @NonNull
    private static String formatLabel(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return "";
        String[] tokens = raw.trim().replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(token.charAt(0)));
            if (token.length() > 1) {
                sb.append(token.substring(1).toLowerCase(Locale.US));
            }
        }
        return sb.toString();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemSavedHomeBinding binding;

        ViewHolder(@NonNull ItemSavedHomeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
