package com.mojahid.to_let.ui.landlord;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.databinding.ItemEditorPhotoBinding;
import com.mojahid.to_let.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;

public class EditorPhotoAdapter extends RecyclerView.Adapter<EditorPhotoAdapter.Holder> {

    public static class PhotoItem {
        @Nullable
        public final Uri localUri;
        @Nullable
        public String mediaKey;

        public PhotoItem(@NonNull Uri localUri) {
            this.localUri = localUri;
            this.mediaKey = null;
        }

        public PhotoItem(@NonNull String mediaKey) {
            this.localUri = null;
            this.mediaKey = mediaKey;
        }
    }

    public interface OnRemoveListener {
        void onRemove(int position);
    }

    private final List<PhotoItem> items = new ArrayList<>();
    private final boolean showCoverBadge;
    private final OnRemoveListener removeListener;

    public EditorPhotoAdapter(boolean showCoverBadge, @NonNull OnRemoveListener removeListener) {
        this.showCoverBadge = showCoverBadge;
        this.removeListener = removeListener;
    }

    public void submitList(@NonNull List<PhotoItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEditorPhotoBinding binding = ItemEditorPhotoBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PhotoItem item = items.get(position);
        if (item.localUri != null) {
            ImageLoader.loadLocalUri(holder.binding.ivPhoto, item.localUri);
        } else {
            ImageLoader.loadMediaKey(holder.binding.ivPhoto, item.mediaKey);
        }
        holder.binding.tvCoverBadge.setVisibility(showCoverBadge && position == 0 ? View.VISIBLE : View.GONE);
        holder.binding.btnRemovePhoto.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                removeListener.onRemove(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemEditorPhotoBinding binding;

        Holder(@NonNull ItemEditorPhotoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
