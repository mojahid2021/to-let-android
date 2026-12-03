package com.mojahid.to_let.util;

import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.mojahid.to_let.R;

public final class ImageLoader {

    private ImageLoader() {
    }

    public static void loadMediaKey(@NonNull ImageView target, @Nullable String key) {
        String url = MediaUrlHelper.buildViewUrl(key);
        if (url == null) {
            target.setImageResource(R.drawable.bg_photo_placeholder);
            return;
        }
        Glide.with(target)
                .load(url)
                .placeholder(R.drawable.bg_photo_placeholder)
                .error(R.drawable.bg_photo_placeholder)
                .centerCrop()
                .transition(DrawableTransitionOptions.withCrossFade(150))
                .into(target);
    }

    public static void loadLocalUri(@NonNull ImageView target, @Nullable Uri uri) {
        if (uri == null) {
            target.setImageResource(R.drawable.bg_photo_placeholder);
            return;
        }
        Glide.with(target)
                .load(uri)
                .placeholder(R.drawable.bg_photo_placeholder)
                .error(R.drawable.bg_photo_placeholder)
                .centerCrop()
                .into(target);
    }
}
