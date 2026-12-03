package com.mojahid.to_let.ui.neighborhoods;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentNeighborhoodsBinding;
import com.mojahid.to_let.databinding.ItemNeighborhoodCardBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;

/** Neighborhood index (website /neighborhoods): one card per area, each opening its guide. */
public class NeighborhoodsFragment extends Fragment {

    private FragmentNeighborhoodsBinding binding;

    public static NeighborhoodsFragment newInstance() {
        return new NeighborhoodsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentNeighborhoodsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppNavigator navigator = (AppNavigator) requireActivity();
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(R.string.guide_neighborhoods_title),
                getString(R.string.header_explore_subtitle)
        );

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (NeighborhoodData.Area area : NeighborhoodData.ALL) {
            ItemNeighborhoodCardBinding card = ItemNeighborhoodCardBinding.inflate(inflater, binding.neighborhoodList, false);
            Glide.with(card.imgCard).load(area.imageUrl).centerCrop().into(card.imgCard);
            card.tvCardName.setText(area.nameRes);
            card.tvCardTagline.setText(area.taglineRes);
            card.btnCardExplore.setOnClickListener(v -> navigator.openNeighborhood(area.slug));
            card.getRoot().setOnClickListener(v -> navigator.openNeighborhood(area.slug));
            binding.neighborhoodList.addView(card.getRoot());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
