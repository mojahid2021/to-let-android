package com.mojahid.to_let.ui.messages;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentMessagesBinding;
import com.mojahid.to_let.ui.AppNavigator;

public class MessagesFragment extends Fragment {

    private FragmentMessagesBinding binding;
    private MessagesViewModel viewModel;
    private AppNavigator navigator;
    private MessagesThreadAdapter adapter;

    public static MessagesFragment newInstance() {
        return new MessagesFragment();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentMessagesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MessagesViewModel.class);

        adapter = new MessagesThreadAdapter(thread -> {
            if (navigator != null && thread.getId() != null) {
                navigator.openChatByThread(
                        thread.getId(),
                        thread.getPropertyId() != null ? thread.getPropertyId() : "",
                        thread.getPropertyTitle() != null ? thread.getPropertyTitle() : "Conversation"
                );
            }
        });
        adapter.setCurrentUserId(viewModel.getCurrentUserId());

        binding.rvThreads.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvThreads.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadThreads());

        binding.etSearchThreads.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        observeViewModel();
        viewModel.loadThreads();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadThreads();
        }
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            if (!loading) {
                binding.swipeRefresh.setRefreshing(false);
            }
            binding.progressLoading.setVisibility(
                    loading && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });

        viewModel.getFilteredThreads().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmpty.setVisibility(
                    list.isEmpty() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())
                            ? View.VISIBLE
                            : View.GONE
            );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
