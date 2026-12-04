package com.mojahid.to_let.ui.engagement;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.ReviewDto;
import com.mojahid.to_let.databinding.FragmentEngagementListBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.List;

/** Reviews written about the signed-in user. The reviewer stays anonymous. */
public class ReviewsReceivedFragment extends Fragment {

    private FragmentEngagementListBinding binding;
    private ReviewsReceivedViewModel viewModel;

    public static ReviewsReceivedFragment newInstance() {
        return new ReviewsReceivedFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentEngagementListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ReviewsReceivedViewModel.class);
        PageHeaderView.bindBack(binding.pageHeader, this,
                getString(R.string.reviews_received_title), getString(R.string.reviews_received_subtitle));
        binding.tvEmpty.setText(R.string.reviews_received_empty);

        viewModel.getReviews().observe(getViewLifecycleOwner(), this::render);
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoading.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                binding.alertBanner.showError(msg);
            } else {
                binding.alertBanner.hide();
            }
        });
        viewModel.load();
    }

    private void render(@NonNull List<ReviewDto> reviews) {
        binding.listContainer.removeAllViews();
        binding.tvEmpty.setVisibility(reviews.isEmpty() ? View.VISIBLE : View.GONE);
        Context ctx = requireContext();
        for (ReviewDto review : reviews) {
            String role = getString("LANDLORD".equals(review.getTargetRole())
                    ? R.string.reviews_role_landlord : R.string.reviews_role_tenant);
            String title = "★ " + getString(R.string.reviews_stars, review.getRating()) + " · " + role;
            String comment = review.getComment() != null ? review.getComment() + "\n" : "";
            View row = UiKit.createRow(ctx, R.drawable.ic_document_check, title,
                    comment + DateTimeUtils.formatDateShort(review.getCreatedAt()), v -> { });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = UiKit.dp(ctx, 10);
            binding.listContainer.addView(row, params);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
