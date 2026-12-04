package com.mojahid.to_let.ui.rental;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.databinding.FragmentEngagementListBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;

/** Header + banner + progress + empty text + a vertical container, shared by the rental screens. */
abstract class ListScreenFragment extends Fragment {

    protected FragmentEngagementListBinding binding;
    protected AppNavigator navigator;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AppNavigator) {
            navigator = (AppNavigator) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEngagementListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    protected void bindHeader(@NonNull String title, @Nullable String subtitle) {
        PageHeaderView.bindBack(binding.pageHeader, this, title, subtitle);
    }

    protected SessionManager session() {
        return ((ToLetApplication) requireContext().getApplicationContext()).getSessionManager();
    }

    protected void setLoading(boolean loading) {
        if (binding != null) binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    /** Shows the failure message unless the session expired (the app handles that itself). */
    protected void showFailure(@NonNull ApiResult<?> result) {
        if (binding == null || result.getStatus() == ApiResult.Status.UNAUTHORIZED) return;
        binding.alertBanner.showError(result.getMessage());
    }

    protected void clearBanner() {
        if (binding != null) binding.alertBanner.hide();
    }

    protected void addBlock(@NonNull View view) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = UiKit.dp(requireContext(), 10);
        binding.listContainer.addView(view, params);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
