package com.mojahid.to_let.ui.messages;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.mojahid.to_let.data.remote.dto.InquiryMessageDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.databinding.ItemChatMessageBinding;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.MsgViewHolder> {

    private final List<InquiryMessageDto> items = new ArrayList<>();
    @Nullable
    private String currentUserId;
    @Nullable
    private InquiryThreadDto thread;

    public void setContext(@Nullable String currentUserId, @Nullable InquiryThreadDto thread) {
        this.currentUserId = currentUserId;
        this.thread = thread;
    }

    public void submitList(@NonNull List<InquiryMessageDto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MsgViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatMessageBinding binding = ItemChatMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new MsgViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MsgViewHolder holder, int position) {
        InquiryMessageDto msg = items.get(position);
        ItemChatMessageBinding b = holder.binding;

        boolean outgoing = ChatViewModel.isOutgoingMessage(currentUserId, thread, msg);
        String time = DateTimeUtils.formatTimeOnly(msg.getCreatedAt());

        if (outgoing) {
            b.layoutIncoming.setVisibility(View.GONE);
            b.layoutOutgoing.setVisibility(View.VISIBLE);
            b.tvOutBody.setText(msg.getMessage());
            b.tvOutMeta.setText("You · " + time);
        } else {
            b.layoutOutgoing.setVisibility(View.GONE);
            b.layoutIncoming.setVisibility(View.VISIBLE);
            b.tvInBody.setText(msg.getMessage());
            String sender = msg.getSenderName() != null && !msg.getSenderName().isEmpty()
                    ? msg.getSenderName()
                    : ("owner".equalsIgnoreCase(msg.getSenderSide()) ? "Landlord" : "Tenant");
            b.tvInMeta.setText(sender + " · " + time);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class MsgViewHolder extends RecyclerView.ViewHolder {
        final ItemChatMessageBinding binding;

        MsgViewHolder(@NonNull ItemChatMessageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
