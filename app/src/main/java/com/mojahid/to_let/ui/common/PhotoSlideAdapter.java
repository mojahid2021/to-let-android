package com.mojahid.to_let.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.databinding.ItemPhotoSlideBinding;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;

public class PhotoSlideAdapter extends RecyclerView.Adapter<PhotoSlideAdapter.PhotoViewHolder> {

    private final List<String> imageKeys = new ArrayList<>();

    public void setImageKeys(@NonNull List<String> keys) {
        imageKeys.clear();
        if (keys.isEmpty()) {
            imageKeys.add("");
        } else {
            imageKeys.addAll(keys);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPhotoSlideBinding binding = ItemPhotoSlideBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new PhotoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        String key = imageKeys.get(position);
        ImageLoader.loadMediaKey(holder.binding.ivSlidePhoto, key.isEmpty() ? null : key);
    }

    @Override
    public int getItemCount() {
        return imageKeys.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        final ItemPhotoSlideBinding binding;

        PhotoViewHolder(@NonNull ItemPhotoSlideBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
