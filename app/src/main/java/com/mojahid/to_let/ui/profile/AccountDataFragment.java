package com.mojahid.to_let.ui.profile;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.databinding.FragmentAccountDataBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;

public class AccountDataFragment extends Fragment {

    private FragmentAccountDataBinding binding;
    private AccountDataViewModel viewModel;
    private AppNavigator navigator;

    public static AccountDataFragment newInstance() {
        return new AccountDataFragment();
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
        binding = FragmentAccountDataBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AccountDataViewModel.class);
        SessionManager session = ((ToLetApplication) requireContext().getApplicationContext()).getSessionManager();

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.account_data_title),
                getString(R.string.account_title)
        );
        binding.sectionExport.setVisibility(
                session.hasPermission(PermissionConstants.USER_DATA_EXPORT) ? View.VISIBLE : View.GONE);
        binding.sectionDelete.setVisibility(
                session.hasPermission(PermissionConstants.USER_ACCOUNT_DELETE) ? View.VISIBLE : View.GONE);

        binding.btnExport.setOnClickListener(v -> {
            if (!binding.btnExport.isLoading()) viewModel.exportData();
        });
        binding.btnDelete.setOnClickListener(v -> confirmDelete());

        viewModel.getBusy().observe(getViewLifecycleOwner(), busy -> {
            boolean loading = Boolean.TRUE.equals(busy);
            binding.btnExport.setLoading(loading);
            binding.btnDelete.setLoading(loading);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });
        viewModel.getExported().observe(getViewLifecycleOwner(), event -> {
            String json = event.getContentIfNotHandled();
            if (json != null) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, json);
                startActivity(Intent.createChooser(send, getString(R.string.account_data_export_share)));
            }
        });
        viewModel.getDeleted().observe(getViewLifecycleOwner(), event -> {
            if (event.getContentIfNotHandled() != null && navigator != null) {
                String msg = getString(R.string.account_data_deleted);
                CustomToast.showSuccess(requireContext(), getString(R.string.account_data_delete_title), msg);
                navigator.navigateToLogin(msg);
            }
        });
    }

    private void confirmDelete() {
        if (binding.btnDelete.isLoading()) return;
        binding.alertBanner.hide();
        String password = binding.fieldPassword.getText();
        binding.fieldPassword.setErrorMessage(
                password.isEmpty() ? getString(R.string.account_data_password_required) : null);
        if (password.isEmpty()) return;
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.account_data_delete_confirm_title)
                .setMessage(R.string.account_data_delete_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.account_data_delete_confirm_action,
                        (d, w) -> viewModel.deleteAccount(password))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
