package com.mojahid.to_let.ui.messages;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.databinding.FragmentChatBinding;
import com.mojahid.to_let.ui.AppNavigator;

import java.util.Locale;

public class ChatFragment extends Fragment {

    private static final String ARG_THREAD_ID = "arg_thread_id";
    private static final String ARG_PROPERTY_ID = "arg_property_id";
    private static final String ARG_PROPERTY_TITLE = "arg_property_title";
    private static final long POLL_INTERVAL_MS = 10_000L;

    private FragmentChatBinding binding;
    private ChatViewModel viewModel;
    private AppNavigator navigator;
    private ChatMessageAdapter adapter;

    private String initialThreadId;
    private String initialPropertyId;
    private String initialPropertyTitle;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (viewModel != null && viewModel.getThreadId() != null) {
                viewModel.refreshThread(false);
            }
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    public static ChatFragment newInstance(
            @Nullable String threadId,
            @NonNull String propertyId,
            @NonNull String propertyTitle
    ) {
        ChatFragment fragment = new ChatFragment();
        Bundle args = new Bundle();
        if (threadId != null) args.putString(ARG_THREAD_ID, threadId);
        args.putString(ARG_PROPERTY_ID, propertyId);
        args.putString(ARG_PROPERTY_TITLE, propertyTitle);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            initialThreadId = getArguments().getString(ARG_THREAD_ID, null);
            initialPropertyId = getArguments().getString(ARG_PROPERTY_ID, "");
            initialPropertyTitle = getArguments().getString(ARG_PROPERTY_TITLE, "Conversation");
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);

        adapter = new ChatMessageAdapter();
        adapter.setContext(viewModel.getCurrentUserId(), null);

        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        binding.rvMessages.setLayoutManager(lm);
        binding.rvMessages.setAdapter(adapter);

        binding.tvHeaderTitle.setText(initialPropertyTitle);
        binding.tvHeaderAvatar.setText(extractInitials(initialPropertyTitle));

        binding.btnBack.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });
        binding.btnRefresh.setOnClickListener(v -> viewModel.refreshThread(true));
        binding.tvHeaderPropertyLink.setOnClickListener(v -> {
            InquiryThreadDto t = viewModel.getThread().getValue();
            String propId = t != null && t.getPropertyId() != null ? t.getPropertyId() : initialPropertyId;
            if (navigator != null && propId != null && !propId.isEmpty()) {
                navigator.openBuildingDetail(propId);
            }
        });

        binding.qrVisit.setOnClickListener(v -> fillQuickReply(binding.qrVisit.getText().toString()));
        binding.qrOnMyWay.setOnClickListener(v -> fillQuickReply(binding.qrOnMyWay.getText().toString()));
        binding.qrDetails.setOnClickListener(v -> fillQuickReply(binding.qrDetails.getText().toString()));

        binding.btnSend.setOnClickListener(v -> {
            String text = binding.etMessage.getText().toString();
            viewModel.sendMessage(text, () -> {
                if (binding != null) {
                    binding.etMessage.setText("");
                }
            });
        });

        observeViewModel();
        viewModel.init(initialThreadId, initialPropertyId);
    }

    private void fillQuickReply(@NonNull String text) {
        binding.etMessage.setText(text);
        binding.etMessage.setSelection(text.length());
    }

    @Override
    public void onResume() {
        super.onResume();
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void observeViewModel() {
        viewModel.getThread().observe(getViewLifecycleOwner(), t -> {
            adapter.setContext(viewModel.getCurrentUserId(), t);
            if (t != null && t.getPropertyTitle() != null && !t.getPropertyTitle().isEmpty()) {
                binding.tvHeaderTitle.setText(t.getPropertyTitle());
                binding.tvHeaderAvatar.setText(extractInitials(t.getPropertyTitle()));
            }
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.progressLoading.setVisibility(
                    loading && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getSending().observe(getViewLifecycleOwner(), isSending -> {
            boolean sending = Boolean.TRUE.equals(isSending);
            binding.btnSend.setEnabled(!sending);
            binding.btnSend.setAlpha(sending ? 0.55f : 1f);
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getMessages().observe(getViewLifecycleOwner(), list -> {
            adapter.setContext(viewModel.getCurrentUserId(), viewModel.getThread().getValue());
            adapter.submitList(list);
            binding.tvEmptyChat.setVisibility(
                    list.isEmpty() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())
                            ? View.VISIBLE
                            : View.GONE
            );
            if (!list.isEmpty()) {
                binding.rvMessages.scrollToPosition(list.size() - 1);
            }
        });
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
    public void onDestroyView() {
        super.onDestroyView();
        pollHandler.removeCallbacks(pollRunnable);
        binding = null;
    }
}
