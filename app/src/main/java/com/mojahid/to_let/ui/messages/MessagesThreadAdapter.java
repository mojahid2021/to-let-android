package com.mojahid.to_let.ui.messages;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.databinding.ItemMessageThreadBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MessagesThreadAdapter extends RecyclerView.Adapter<MessagesThreadAdapter.ThreadViewHolder> {

    public interface OnThreadClickListener {
        void onThreadClick(@NonNull InquiryThreadDto thread);
    }

    private final List<InquiryThreadDto> items = new ArrayList<>();
    private final OnThreadClickListener listener;
    @Nullable
    private String currentUserId;

    public MessagesThreadAdapter(@NonNull OnThreadClickListener listener) {
        this.listener = listener;
    }

    public void setCurrentUserId(@Nullable String currentUserId) {
        this.currentUserId = currentUserId;
    }

    public void submitList(@NonNull List<InquiryThreadDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ThreadViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMessageThreadBinding binding = ItemMessageThreadBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ThreadViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ThreadViewHolder holder, int position) {
        InquiryThreadDto thread = items.get(position);
        ItemMessageThreadBinding b = holder.binding;

        String title = thread.getPropertyTitle() != null && !thread.getPropertyTitle().isEmpty()
                ? thread.getPropertyTitle()
                : "Property inquiry";
        b.tvPropertyTitle.setText(title);
        b.tvAvatar.setText(extractInitials(title));

        boolean isOwnerSide = currentUserId != null && currentUserId.equals(thread.getLandlordId());
        b.tvAvatar.setBackgroundResource(isOwnerSide ? R.drawable.bg_circle_mint : R.drawable.bg_circle_primary);
        b.tvAvatar.setTextColor(ContextCompat.getColor(
                b.tvAvatar.getContext(),
                isOwnerSide ? R.color.text_on_brand : R.color.brand_on_primary
        ));
        b.tvRoleHint.setText(isOwnerSide ? "Tenant inquiry" : "Landlord conversation");

        b.tvTime.setText(DateTimeUtils.formatRelativeTime(thread.getUpdatedAt()));
        b.tvLastMessage.setText(
                thread.getLastMessage() != null && !thread.getLastMessage().isEmpty()
                        ? thread.getLastMessage()
                        : "Open conversation"
        );

        int unread = thread.getUnreadCount();
        if (unread > 0) {
            b.tvRoleHint.setText(b.tvRoleHint.getText() + " · " + b.getRoot().getContext()
                    .getString(R.string.inquiry_unread_count, unread));
        }

        b.getRoot().setOnClickListener(v -> listener.onThreadClick(thread));
    }

    @NonNull
    private static String extractInitials(@NonNull String title) {
        String[] parts = title.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return "TL";
        String first = parts[0].substring(0, 1).toUpperCase(Locale.US);
        if (parts.length > 1 && !parts[1].isEmpty()) {
            return first + parts[1].substring(0, 1).toUpperCase(Locale.US);
        }
        return first;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ThreadViewHolder extends RecyclerView.ViewHolder {
        final ItemMessageThreadBinding binding;

        ThreadViewHolder(@NonNull ItemMessageThreadBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
