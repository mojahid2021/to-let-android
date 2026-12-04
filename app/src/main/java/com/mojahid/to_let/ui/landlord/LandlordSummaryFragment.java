package com.mojahid.to_let.ui.landlord;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;
import com.mojahid.to_let.databinding.FragmentSimplePageBinding;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Locale;

/** Occupancy, arrears, vacancies, ending leases and income from GET /api/v1/dashboard/landlord. */
public class LandlordSummaryFragment extends Fragment {

    private FragmentSimplePageBinding binding;
    private LandlordSummaryViewModel viewModel;

    public static LandlordSummaryFragment newInstance() {
        return new LandlordSummaryFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSimplePageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LandlordSummaryViewModel.class);
        PageHeaderView.bindBack(binding.pageHeader, this, getString(R.string.landlord_dashboard_title), null);
        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary);
        binding.swipeRefresh.setOnRefreshListener(viewModel::load);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (!Boolean.TRUE.equals(loading)) binding.swipeRefresh.setRefreshing(false);
            binding.progressLoading.setVisibility(
                    Boolean.TRUE.equals(loading) && binding.listContainer.getChildCount() == 0
                            ? View.VISIBLE : View.GONE);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) binding.alertBanner.showError(msg);
            else binding.alertBanner.hide();
        });
        viewModel.getSummary().observe(getViewLifecycleOwner(), this::render);
        viewModel.load();
    }

    private void render(@NonNull LandlordDashboardDto d) {
        Context ctx = requireContext();
        LinearLayout c = binding.listContainer;
        c.removeAllViews();

        addRow(c, R.drawable.ic_buildings,
                getString(R.string.landlord_dashboard_flats, d.getRentedFlats(), d.getTotalFlats(),
                        String.format(Locale.US, "%.1f", d.getOccupancyRate()), d.getVacantFlats()), null);

        LandlordDashboardDto.MonthAmount income = d.getIncomeThisMonth();
        if (income != null) {
            addRow(c, R.drawable.ic_document_check,
                    getString(R.string.landlord_dashboard_income_month, income.getMonth()),
                    DateTimeUtils.formatCurrencyBdt(income.getAmount()));
        }

        LandlordDashboardDto.Arrears arrears = d.getArrears();
        if (arrears != null) {
            addRow(c, R.drawable.ic_document, getString(R.string.landlord_dashboard_arrears,
                    arrears.getCount(), DateTimeUtils.formatCurrencyBdt(arrears.getAmount())), null);
            for (LandlordDashboardDto.ArrearBill b : arrears.getBills()) {
                addRow(c, R.drawable.ic_document, getString(R.string.landlord_dashboard_arrear_row,
                                b.getPropertyTitle(), b.getFlatNumber(), DateTimeUtils.formatCurrencyBdt(b.getOwed())),
                        getString(R.string.landlord_dashboard_arrear_sub, b.getTenant(),
                                DateTimeUtils.formatDateShort(b.getDueDate())));
            }
        }

        if (!d.getVacantFlatList().isEmpty()) {
            addLabel(c, getString(R.string.landlord_dashboard_vacant));
            for (LandlordDashboardDto.VacantFlat f : d.getVacantFlatList()) {
                addRow(c, R.drawable.ic_home_key, f.getPropertyTitle() + ", " + f.getFlatNumber(),
                        getString(R.string.landlord_dashboard_vacant_sub, f.getVacantDays()));
            }
        }

        addLabel(c, getString(R.string.landlord_dashboard_leases, d.getLeasesEndingIn60Days()));
        for (LandlordDashboardDto.LeaseEnding l : d.getLeasesEnding()) {
            addRow(c, R.drawable.ic_calendar_outline, l.getPropertyTitle() + ", " + l.getFlatNumber(),
                    getString(R.string.landlord_dashboard_lease_sub, l.getTenant(),
                            DateTimeUtils.formatDateShort(l.getEndDate())));
        }

        addLabel(c, getString(R.string.landlord_dashboard_trend));
        for (LandlordDashboardDto.MonthAmount m : d.getIncomeTrend()) {
            addRow(c, R.drawable.ic_document_check, m.getMonth(), DateTimeUtils.formatCurrencyBdt(m.getAmount()));
        }
    }

    private void addLabel(@NonNull LinearLayout c, @NonNull String text) {
        TextView label = new TextView(requireContext());
        label.setText(text);
        TextViewCompat.setTextAppearance(label, R.style.ToLetTextSectionLabel);
        c.addView(label, margin(20));
    }

    private void addRow(@NonNull LinearLayout c, @DrawableRes int icon, @NonNull String title,
                        @Nullable String subtitle) {
        c.addView(UiKit.createRow(requireContext(), icon, title, subtitle, v -> { }), margin(8));
    }

    private LinearLayout.LayoutParams margin(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(requireContext(), topDp);
        return lp;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
