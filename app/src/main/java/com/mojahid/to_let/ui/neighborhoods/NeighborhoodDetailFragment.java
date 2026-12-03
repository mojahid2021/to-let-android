package com.mojahid.to_let.ui.neighborhoods;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentNeighborhoodDetailBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;

/** One neighborhood guide (website /neighborhoods/[slug]). */
public class NeighborhoodDetailFragment extends Fragment {

    private static final String ARG_SLUG = "slug";

    private FragmentNeighborhoodDetailBinding binding;

    public static NeighborhoodDetailFragment newInstance(@NonNull String slug) {
        NeighborhoodDetailFragment fragment = new NeighborhoodDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SLUG, slug);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentNeighborhoodDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppNavigator navigator = (AppNavigator) requireActivity();

        String slug = getArguments() != null ? getArguments().getString(ARG_SLUG) : null;
        NeighborhoodData.Area area = NeighborhoodData.find(slug);
        if (area == null) {
            PageHeaderView.bindBack(
                    binding.pageHeader,
                    this,
                    getString(R.string.guide_neighborhoods_title),
                    null
            );
            binding.tvDetailName.setText(R.string.guide_neighborhoods_title);
            return;
        }

        Context ctx = requireContext();
        String name = getString(area.nameRes);
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                name,
                getString(area.taglineRes)
        );
        Glide.with(binding.imgDetailHero).load(area.imageUrl).centerCrop().into(binding.imgDetailHero);
        binding.tvDetailTagline.setText(area.taglineRes);
        binding.tvDetailName.setText(name);
        binding.tvDetailIntro.setText(area.introRes);
        binding.tvDetailGetting.setText(area.gettingRes);
        binding.tvDetailDaily.setText(area.dailyRes);

        for (String point : getResources().getStringArray(area.goodRes)) {
            binding.listDetailGood.addView(UiKit.createCheckRow(ctx, point));
        }

        binding.slotDetailBrowse.addView(UiKit.createButton(ctx,
                getString(R.string.guide_neighborhood_browse, name), UiKit.ButtonStyle.PRIMARY,
                v -> navigator.openSearchResults(name, null, null, null, null)));

        for (NeighborhoodData.Area other : NeighborhoodData.ALL) {
            if (other.slug.equals(area.slug)) continue;
            binding.listDetailOther.addView(UiKit.createRow(ctx, R.drawable.ic_location_pin_outline,
                    getString(other.nameRes), getString(other.taglineRes),
                    v -> navigator.openNeighborhood(other.slug)));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
