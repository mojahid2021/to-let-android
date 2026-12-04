package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

public class LegalDto {
    private String termsVersion;
    private String termsUrl;
    private String privacyUrl;

    public String getTermsVersion() {
        return termsVersion;
    }

    @Nullable
    public String getTermsUrl() {
        return termsUrl;
    }

    @Nullable
    public String getPrivacyUrl() {
        return privacyUrl;
    }
}
