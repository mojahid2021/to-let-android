package com.mojahid.to_let.ui.profile;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.UserDto;
import com.mojahid.to_let.databinding.FragmentEditProfileBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.util.InputValidator;

public class EditProfileFragment extends Fragment {

    private FragmentEditProfileBinding binding;
    private EditProfileViewModel viewModel;
    private AppNavigator navigator;
    private boolean fieldsPopulated = false;

    public static EditProfileFragment newInstance() {
        return new EditProfileFragment();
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
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(EditProfileViewModel.class);

        int nameInputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        binding.fieldFirstName.setInputType(nameInputType);
        binding.fieldLastName.setInputType(nameInputType);

        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.edit_profile_title),
                getString(R.string.account_title)
        );
        binding.btnCancel.setOnClickListener(v -> {
            if (navigator != null) navigator.navigateBack();
        });
        binding.btnSave.setOnClickListener(v -> submit());

        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUser);
        viewModel.getSaving().observe(getViewLifecycleOwner(), saving -> {
            boolean busy = Boolean.TRUE.equals(saving);
            binding.btnSave.setLoading(busy);
            binding.btnCancel.setEnabled(!busy);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            }
        });
        viewModel.getSavedSuccess().observe(getViewLifecycleOwner(), event -> {
            if (Boolean.TRUE.equals(event.getContentIfNotHandled())) {
                CustomToast.showSuccess(
                        requireContext(),
                        getString(R.string.toast_profile_updated_title),
                        getString(R.string.toast_profile_updated_message)
                );
                if (navigator != null) navigator.navigateBack();
            }
        });

        if (savedInstanceState == null) {
            viewModel.loadProfile();
        }
    }

    private void bindUser(@Nullable UserDto user) {
        if (user == null) return;
        if (!fieldsPopulated) {
            binding.fieldFirstName.setText(user.getFirstName());
            binding.fieldLastName.setText(user.getLastName());
            fieldsPopulated = true;
        }
        binding.tvReadonlyEmail.setText(user.getEmail() != null ? user.getEmail() : "-");
        binding.tvReadonlyPhone.setText(user.getPhone() != null ? user.getPhone() : "-");
    }

    private void submit() {
        if (binding.btnSave.isLoading()) return;
        binding.alertBanner.hide();

        String first = binding.fieldFirstName.getTrimmedText();
        String last = binding.fieldLastName.getTrimmedText();

        String firstErr = InputValidator.validateName(first, "First name");
        String lastErr = InputValidator.validateName(last, "Last name");

        binding.fieldFirstName.setErrorMessage(firstErr);
        binding.fieldLastName.setErrorMessage(lastErr);

        if (firstErr != null || lastErr != null) {
            return;
        }
        viewModel.saveProfile(first, last);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
