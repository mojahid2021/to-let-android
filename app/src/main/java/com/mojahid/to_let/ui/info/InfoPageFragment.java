package com.mojahid.to_let.ui.info;

import android.widget.Button;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ArrayRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.mojahid.to_let.R;
import com.mojahid.to_let.databinding.FragmentInfoPageBinding;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.common.PageHeaderView;
import com.mojahid.to_let.ui.common.UiKit;

/** Static pages from the website: how it works, FAQ, about, terms and privacy. Copy lives in strings_guides.xml. */
public class InfoPageFragment extends Fragment {

    private static final String ARG_PAGE = "page";

    private FragmentInfoPageBinding binding;
    private AppNavigator navigator;

    public static InfoPageFragment newInstance(@NonNull InfoPage page) {
        InfoPageFragment fragment = new InfoPageFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PAGE, page.name());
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
        binding = FragmentInfoPageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        navigator = (AppNavigator) requireActivity();

        String name = getArguments() != null ? getArguments().getString(ARG_PAGE) : null;
        InfoPage page = name != null ? InfoPage.valueOf(name) : InfoPage.HOW_IT_WORKS;
        PageHeaderView.bindBack(
                binding.pageHeader,
                this,
                getString(page.titleRes),
                getString(R.string.app_name)
        );
        binding.tvInfoIntro.setText(page.introRes);

        switch (page) {
            case HOW_IT_WORKS:
                buildHowItWorks();
                break;
            case FAQ:
                buildFaq();
                break;
            case ABOUT:
                buildAbout();
                break;
            case TERMS:
                buildLegal(R.array.terms_titles, R.array.terms_bodies);
                break;
            default:
                buildLegal(R.array.privacy_titles, R.array.privacy_bodies);
                break;
        }
    }

    private void buildHowItWorks() {
        String[] titles = getResources().getStringArray(R.array.how_step_titles);
        String[] bodies = getResources().getStringArray(R.array.how_step_bodies);
        for (int i = 0; i < titles.length; i++) {
            add(UiKit.createStep(requireContext(), i + 1, titles[i], bodies[i]));
        }

        heading(R.string.how_checks_heading);
        paragraph(R.string.how_checks_intro);
        for (String check : getResources().getStringArray(R.array.how_checks)) {
            add(UiKit.createCheckRow(requireContext(), check));
        }

        heading(R.string.how_costs_heading);
        paragraph(R.string.how_costs_intro);
        String[] terms = getResources().getStringArray(R.array.how_cost_terms);
        String[] costs = getResources().getStringArray(R.array.how_cost_defs);
        for (int i = 0; i < terms.length; i++) {
            add(card(terms[i], costs[i]));
        }

        add(signBlock(getString(R.string.how_ready_title)));
        addButtons(
                button(R.string.guide_browse_homes, UiKit.ButtonStyle.PRIMARY,
                        v -> navigator.openSearchResults(null, null, null, null, null)),
                button(R.string.how_read_faq, UiKit.ButtonStyle.OUTLINE,
                        v -> navigator.openInfoPage(InfoPage.FAQ)));
    }

    private void buildFaq() {
        String[] groups = getResources().getStringArray(R.array.faq_group_titles);
        String[][] questions = {
                getResources().getStringArray(R.array.faq_renting_q),
                getResources().getStringArray(R.array.faq_tours_q),
                getResources().getStringArray(R.array.faq_listing_q)};
        String[][] answers = {
                getResources().getStringArray(R.array.faq_renting_a),
                getResources().getStringArray(R.array.faq_tours_a),
                getResources().getStringArray(R.array.faq_listing_a)};
        for (int g = 0; g < groups.length; g++) {
            add(sectionTitle(groups[g]));
            for (int i = 0; i < questions[g].length; i++) {
                add(card(questions[g][i], answers[g][i]));
            }
        }

        paragraph(R.string.faq_still);
        addButtons(button(R.string.faq_send_message, UiKit.ButtonStyle.OUTLINE, v -> navigator.openContact()));
    }

    private void buildAbout() {
        add(aboutSign());
        paragraph(R.string.about_p1);
        paragraph(R.string.about_p2);
        paragraph(R.string.about_p3);

        heading(R.string.about_principles_heading);
        String[] terms = getResources().getStringArray(R.array.about_principle_terms);
        String[] defs = getResources().getStringArray(R.array.about_principle_defs);
        for (int i = 0; i < terms.length; i++) {
            add(card(terms[i], defs[i]));
        }

        addButtons(
                button(R.string.guide_browse_homes, UiKit.ButtonStyle.PRIMARY,
                        v -> navigator.openSearchResults(null, null, null, null, null)),
                button(R.string.about_get_in_touch, UiKit.ButtonStyle.OUTLINE, v -> navigator.openContact()));
    }

    private void buildLegal(@ArrayRes int titlesRes, @ArrayRes int bodiesRes) {
        paragraph(getString(R.string.legal_updated, getString(R.string.legal_updated_date)));
        String[] titles = getResources().getStringArray(titlesRes);
        String[] bodies = getResources().getStringArray(bodiesRes);
        for (int i = 0; i < titles.length; i++) {
            heading(titles[i]);
            paragraph(bodies[i]);
        }
    }

    // ----- Building blocks -----

    private void add(@NonNull View view) {
        binding.containerInfo.addView(view);
    }

    private TextView sectionTitle(@NonNull String text) {
        Context ctx = requireContext();
        TextView view = new TextView(ctx);
        view.setText(text);
        TextViewCompat.setTextAppearance(view, R.style.ToLetTextSectionLabel);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 24);
        view.setLayoutParams(params);
        return view;
    }

    private void heading(@StringRes int textRes) {
        add(sectionTitle(getString(textRes)));
    }

    private void heading(@NonNull String text) {
        add(sectionTitle(text));
    }

    private void paragraph(@StringRes int textRes) {
        paragraph(getString(textRes));
    }

    private void paragraph(@NonNull String text) {
        Context ctx = requireContext();
        TextView view = new TextView(ctx);
        view.setText(text);
        TextViewCompat.setTextAppearance(view, R.style.ToLetTextBody);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 8);
        add(withParams(view, params));
    }

    /** A title with a body line inside a tile (FAQ items, costs, principles). */
    private View card(@NonNull String title, @NonNull String body) {
        Context ctx = requireContext();
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackgroundResource(R.drawable.bg_tile);
        int pad = UiKit.dp(ctx, 16);
        tile.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 12);
        tile.setLayoutParams(params);

        TextView question = new TextView(ctx);
        question.setText(title);
        TextViewCompat.setTextAppearance(question, R.style.ToLetTextSectionLabel);
        tile.addView(question);

        TextView answer = new TextView(ctx);
        answer.setText(body);
        TextViewCompat.setTextAppearance(answer, R.style.ToLetTextBody);
        answer.setPadding(0, UiKit.dp(ctx, 6), 0, 0);
        tile.addView(answer);
        return tile;
    }

    /** The website's hand-painted To-let board, with the Bangla line. */
    private View aboutSign() {
        Context ctx = requireContext();
        LinearLayout sign = new LinearLayout(ctx);
        sign.setOrientation(LinearLayout.VERTICAL);
        sign.setGravity(Gravity.CENTER);
        sign.setBackgroundResource(R.drawable.bg_sign_board);
        int pad = UiKit.dp(ctx, 24);
        sign.setPadding(pad, pad, pad, pad + UiKit.dp(ctx, 4));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 16);
        sign.setLayoutParams(params);

        ImageView logo = new ImageView(ctx);
        logo.setImageResource(R.drawable.to_let_logo);
        logo.setAdjustViewBounds(true);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 64));
        logoParams.bottomMargin = UiKit.dp(ctx, 6);
        sign.addView(logo, logoParams);

        TextView bangla = new TextView(ctx);
        bangla.setText(R.string.about_sign_bangla);
        TextViewCompat.setTextAppearance(bangla, R.style.ToLetSignSmall);
        bangla.setTypeface(ResourcesCompat.getFont(ctx, R.font.hind_siliguri));
        sign.addView(bangla);
        return sign;
    }

    private View signBlock(@NonNull String text) {
        Context ctx = requireContext();
        LinearLayout sign = new LinearLayout(ctx);
        sign.setGravity(Gravity.CENTER);
        sign.setBackgroundResource(R.drawable.bg_sign_board);
        int pad = UiKit.dp(ctx, 20);
        sign.setPadding(pad, pad, pad, pad + UiKit.dp(ctx, 4));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiKit.dp(ctx, 28);
        sign.setLayoutParams(params);

        TextView label = new TextView(ctx);
        label.setText(text);
        TextViewCompat.setTextAppearance(label, R.style.ToLetSignSmall);
        sign.addView(label);
        return sign;
    }

    private Button button(@StringRes int textRes, UiKit.ButtonStyle style, View.OnClickListener onClick) {
        return UiKit.createButton(requireContext(), getString(textRes), style, onClick);
    }

    private void addButtons(@NonNull Button... buttons) {
        Context ctx = requireContext();
        for (Button button : buttons) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = UiKit.dp(ctx, 10);
            button.setLayoutParams(params);
            add(button);
        }
    }

    private View withParams(@NonNull View view, @NonNull LinearLayout.LayoutParams params) {
        view.setLayoutParams(params);
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
