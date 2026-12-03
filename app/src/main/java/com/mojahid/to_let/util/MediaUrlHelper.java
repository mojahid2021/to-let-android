package com.mojahid.to_let.util;

import androidx.annotation.Nullable;

import com.mojahid.to_let.BuildConfig;

public final class MediaUrlHelper {

    private MediaUrlHelper() {
    }

    @Nullable
    public static String buildViewUrl(@Nullable String keyOrUrl) {
        if (keyOrUrl == null) {
            return null;
        }
        String trimmed = keyOrUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        String baseUrl = BuildConfig.BASE_URL;
        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }
        if (trimmed.startsWith("/api/v1/media/view/")) {
            return baseUrl + trimmed.substring(1);
        }
        if (trimmed.startsWith("api/v1/media/view/")) {
            return baseUrl + trimmed;
        }
        String cleanKey = trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
        return baseUrl + "api/v1/media/view/" + cleanKey;
    }
}
