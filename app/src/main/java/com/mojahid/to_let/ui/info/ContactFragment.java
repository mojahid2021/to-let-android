package com.mojahid.to_let.ui.info;

import android.text.InputType;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentContactBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.InputValidator;


/**
 * Contact form (website /contact). Like the website, it checks the fields and shows a confirmation;
 * nothing is sent to a server yet.
 */
public class ContactFragment extends Fragment {

    private FragmentContactBinding binding;

    public static ContactFragment newInstance() {
        return new ContactFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentContactBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppNavigator navigator = (AppNavigator) requireActivity();
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.info_contact_title),
                getString(R.string.app_name)
        );

        binding.tilContactName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        binding.tilContactTopic.setDropdownItems(getResources().getStringArray(R.array.contact_topics));
        binding.tilContactTopic.setText(getResources().getStringArray(R.array.contact_topics)[0]);

        binding.slotContactSubmit.addView(UiKit.createButton(requireContext(),
                getString(R.string.contact_send), UiKit.ButtonStyle.PRIMARY, v -> submit()));

        binding.tvContactEmail.setOnClickListener(v -> openEmail());
        binding.tvContactFaq.setText(getString(R.string.contact_faq_pre) + " "
                + getString(R.string.contact_faq_link) + getString(R.string.contact_faq_post));
        binding.tvContactFaq.setOnClickListener(v -> navigator.openInfoPage(InfoPage.FAQ));
    }

    private void submit() {
        String name = binding.tilContactName.getTrimmedText();
        String reply = binding.tilContactReply.getTrimmedText();
        String message = binding.tilContactMessage.getTrimmedText();

        binding.tilContactName.clearError();
        binding.tilContactReply.clearError();
        binding.tilContactMessage.clearError();

        boolean valid = true;
        if (name.length() < 2) {
            binding.tilContactName.setErrorMessage(getString(R.string.contact_err_name));
            valid = false;
        }
        if (!InputValidator.isBdMobile(reply) && !InputValidator.isEmail(reply)) {
            binding.tilContactReply.setErrorMessage(getString(R.string.contact_err_reply));
            valid = false;
        }
        if (message.length() < 10) {
            binding.tilContactMessage.setErrorMessage(getString(R.string.contact_err_message));
            valid = false;
        }
        if (!valid) return;

        String firstName = name.split(" ")[0];
        binding.tvContactSentBody.setText(getString(R.string.contact_sent_body, firstName, reply));
        binding.slotContactAgain.removeAllViews();
        binding.slotContactAgain.addView(UiKit.createButton(requireContext(),
                getString(R.string.contact_send_another), UiKit.ButtonStyle.OUTLINE, v -> resetForm()));
        binding.layoutContactForm.setVisibility(View.GONE);
        binding.layoutContactSent.setVisibility(View.VISIBLE);
    }

    private void resetForm() {
        binding.tilContactName.setText("");
        binding.tilContactReply.setText("");
        binding.tilContactMessage.setText("");
        binding.tilContactTopic.setText(getResources().getStringArray(R.array.contact_topics)[0]);
        binding.layoutContactSent.setVisibility(View.GONE);
        binding.layoutContactForm.setVisibility(View.VISIBLE);
    }

    private void openEmail() {
        String address = getString(R.string.contact_email_address);
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + address));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            CustomToast.showError(requireContext(), address);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
