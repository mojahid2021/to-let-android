package com.mojahid.to_let.ui.info;

import androidx.annotation.StringRes;

import com.mojahid.to_let.R;

/** Static pages from the website footer and header. Content lives in strings_guides.xml. */
public enum InfoPage {
    HOW_IT_WORKS(R.string.info_how_title, R.string.info_how_intro),
    FAQ(R.string.info_faq_title, R.string.info_faq_intro),
    ABOUT(R.string.info_about_title, R.string.info_about_intro),
    TERMS(R.string.info_terms_title, R.string.info_terms_intro),
    PRIVACY(R.string.info_privacy_title, R.string.info_privacy_intro);

    public final int titleRes;
    public final int introRes;

    InfoPage(@StringRes int titleRes, @StringRes int introRes) {
        this.titleRes = titleRes;
        this.introRes = introRes;
    }
}
