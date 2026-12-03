package com.mojahid.to_let.ui.neighborhoods;

import androidx.annotation.ArrayRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.mojahid.to_let.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The four neighborhood guides from the website (src/lib/data.ts), copied into string resources. */
public final class NeighborhoodData {

    public static final class Area {
        public final String slug;
        @StringRes public final int nameRes;
        @StringRes public final int taglineRes;
        @StringRes public final int introRes;
        @StringRes public final int gettingRes;
        @StringRes public final int dailyRes;
        @ArrayRes public final int goodRes;
        public final String imageUrl;

        Area(String slug, int nameRes, int taglineRes, int introRes, int gettingRes, int dailyRes,
             int goodRes, String photoId) {
            this.slug = slug;
            this.nameRes = nameRes;
            this.taglineRes = taglineRes;
            this.introRes = introRes;
            this.gettingRes = gettingRes;
            this.dailyRes = dailyRes;
            this.goodRes = goodRes;
            this.imageUrl = "https://images.unsplash.com/photo-" + photoId
                    + "?auto=format&fit=crop&w=1600&q=80";
        }
    }

    public static final List<Area> ALL = Collections.unmodifiableList(Arrays.asList(
            new Area("gulshan", R.string.neighborhood_gulshan_name, R.string.neighborhood_gulshan_tagline,
                    R.string.neighborhood_gulshan_intro, R.string.neighborhood_gulshan_getting,
                    R.string.neighborhood_gulshan_daily, R.array.neighborhood_gulshan_good,
                    "1600607687939-ce8a6c25118c"),
            new Area("dhanmondi", R.string.neighborhood_dhanmondi_name, R.string.neighborhood_dhanmondi_tagline,
                    R.string.neighborhood_dhanmondi_intro, R.string.neighborhood_dhanmondi_getting,
                    R.string.neighborhood_dhanmondi_daily, R.array.neighborhood_dhanmondi_good,
                    "1522708323590-d24dbb6b0267"),
            new Area("baridhara", R.string.neighborhood_baridhara_name, R.string.neighborhood_baridhara_tagline,
                    R.string.neighborhood_baridhara_intro, R.string.neighborhood_baridhara_getting,
                    R.string.neighborhood_baridhara_daily, R.array.neighborhood_baridhara_good,
                    "1613490493576-7fde63acd811"),
            new Area("uttara", R.string.neighborhood_uttara_name, R.string.neighborhood_uttara_tagline,
                    R.string.neighborhood_uttara_intro, R.string.neighborhood_uttara_getting,
                    R.string.neighborhood_uttara_daily, R.array.neighborhood_uttara_good,
                    "1600585154340-be6161a56a0c"),
            new Area("banani", R.string.neighborhood_banani_name, R.string.neighborhood_banani_tagline,
                    R.string.neighborhood_banani_intro, R.string.neighborhood_banani_getting,
                    R.string.neighborhood_banani_daily, R.array.neighborhood_banani_good,
                    "1560448204-e02f11c3d0e2")));

    @Nullable
    public static Area find(@Nullable String slug) {
        for (Area area : ALL) {
            if (area.slug.equals(slug)) return area;
        }
        return null;
    }

    private NeighborhoodData() {
    }
}
