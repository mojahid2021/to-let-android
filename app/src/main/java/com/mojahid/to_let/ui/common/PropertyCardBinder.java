package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.mojahid.to_let.R;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.LandlordSummaryDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.ImageLoader;
import com.mojahid.to_let.util.MediaUrlHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PropertyCardBinder {

    private PropertyCardBinder() {
    }

    public static void bind(
            @NonNull ImageView ivCover,
            @NonNull ImageView ivEmptyIcon,
            @NonNull TextView tvTypeBadge,
            @NonNull TextView tvStatusBadge,
            @NonNull TextView tvTitle,
            @NonNull View layoutLocation,
            @NonNull TextView tvLocation,
            @NonNull TextView tvPricePrefix,
            @NonNull TextView tvPrice,
            @NonNull TextView tvPeriod,
            @NonNull ImageView ivSpecIcon,
            @NonNull TextView tvSpecMetric,
            @NonNull TextView tvMetaExtra,
            @NonNull PropertyDto item
    ) {
        Context ctx = ivCover.getContext();

        String coverKey = item.getImages().isEmpty() ? null : item.getImages().get(0);
        String coverUrl = MediaUrlHelper.buildViewUrl(coverKey);
        if (coverUrl == null) {
            Glide.with(ivCover).clear(ivCover);
            ivCover.setImageDrawable(null);
            ivEmptyIcon.setImageResource(typeIconRes(item.getPropertyType()));
            ivEmptyIcon.setVisibility(View.VISIBLE);
        } else {
            ivEmptyIcon.setVisibility(View.GONE);
            ImageLoader.loadMediaKey(ivCover, coverKey);
        }

        String typeLabel = formatPropertyType(ctx, item.getPropertyType());
        tvTypeBadge.setText(typeLabel);

        boolean available = isPropertyAvailable(item);
        if (available) {
            tvStatusBadge.setText(R.string.status_available);
            tvStatusBadge.setBackgroundResource(R.drawable.bg_card_status_available);
        } else {
            tvStatusBadge.setText(unavailableLabelRes(item.getStatus()));
            tvStatusBadge.setBackgroundResource(R.drawable.bg_card_status_unavailable);
        }

        String rawTitle = item.getTitle() != null ? item.getTitle().trim() : "";
        tvTitle.setText(rawTitle.isEmpty() ? typeLabel : rawTitle);

        String location = formatLocation(item);
        if (location.isEmpty()) {
            layoutLocation.setVisibility(View.GONE);
        } else {
            layoutLocation.setVisibility(View.VISIBLE);
            tvLocation.setText(location);
        }

        FlatDto flat = pickRepresentativeFlat(item.getFlats());
        if (flat != null && flat.getRentAmount() > 0) {
            String currency = !isEmpty(flat.getCurrency()) ? flat.getCurrency() : item.getCurrency();
            tvPricePrefix.setVisibility(View.GONE);
            tvPrice.setText(DateTimeUtils.formatCurrency(flat.getRentAmount(), currency));
            tvPrice.setTextSize(15f);
            tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            tvPeriod.setVisibility(View.VISIBLE);
            tvPeriod.setText(R.string.home_per_month_short);
        } else if (item.getMinRent() != null && item.getMinRent() > 0) {
            tvPricePrefix.setVisibility(View.VISIBLE);
            tvPricePrefix.setText(R.string.property_rent_from);
            tvPrice.setText(DateTimeUtils.formatCurrency(item.getMinRent(), item.getCurrency()));
            tvPrice.setTextSize(15f);
            tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            tvPeriod.setVisibility(View.VISIBLE);
            tvPeriod.setText(R.string.home_per_month_short);
        } else {
            tvPricePrefix.setVisibility(View.GONE);
            tvPrice.setText(R.string.search_contact_for_rent);
            tvPrice.setTextSize(13f);
            tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary));
            tvPeriod.setVisibility(View.GONE);
        }

        bindSpecsRow(ctx, ivSpecIcon, tvSpecMetric, tvMetaExtra, item, flat, typeLabel);
    }

    private static void bindSpecsRow(
            @NonNull Context ctx,
            @NonNull ImageView ivSpecIcon,
            @NonNull TextView tvSpecMetric,
            @NonNull TextView tvMetaExtra,
            @NonNull PropertyDto item,
            @Nullable FlatDto flat,
            @NonNull String typeLabel
    ) {
        List<String> extras = new ArrayList<>();
        if (flat != null) {
            ivSpecIcon.setVisibility(View.VISIBLE);
            ivSpecIcon.setImageResource(R.drawable.ic_bed);
            int beds = flat.getBedrooms();
            tvSpecMetric.setText(beds <= 0
                    ? ctx.getString(R.string.property_studio)
                    : ctx.getResources().getQuantityString(R.plurals.property_beds_count, beds, beds));

            if (flat.getBathrooms() > 0) {
                extras.add(ctx.getResources().getQuantityString(
                        R.plurals.property_baths_count, flat.getBathrooms(), flat.getBathrooms()));
            }
            if (flat.getSizeSqFt() != null && flat.getSizeSqFt() > 0) {
                extras.add(String.format(Locale.US, ctx.getString(R.string.property_sqft_fmt), flat.getSizeSqFt()));
            } else if (item.getAvailableFlatCount() > 0) {
                extras.add(ctx.getString(R.string.property_free_count, item.getAvailableFlatCount()));
            } else if (item.getTotalFloors() > 0) {
                extras.add(ctx.getResources().getQuantityString(
                        R.plurals.property_floors_count, item.getTotalFloors(), item.getTotalFloors()));
            }
        } else {
            ivSpecIcon.setVisibility(View.VISIBLE);
            ivSpecIcon.setImageResource(typeIconRes(item.getPropertyType()));

            String furnishing = formatEnumLabel(item.getFurnishing());
            if (item.getTotalFloors() > 0) {
                tvSpecMetric.setText(ctx.getResources().getQuantityString(
                        R.plurals.property_floors_count, item.getTotalFloors(), item.getTotalFloors()));
                if (!furnishing.isEmpty()) {
                    extras.add(furnishing);
                }
            } else if (!furnishing.isEmpty()) {
                tvSpecMetric.setText(furnishing);
            } else {
                tvSpecMetric.setText(typeLabel);
            }

            String occupancy = formatEnumLabel(item.getOccupancyPreference());
            if (!occupancy.isEmpty()) {
                extras.add(occupancy);
            }
            if (Boolean.TRUE.equals(item.getPetsAllowed())) {
                extras.add(ctx.getString(R.string.property_pets_ok));
            }
            if (item.isRequireVerifiedTenant()) {
                extras.add(ctx.getString(R.string.property_verified_tenant));
            }
            LandlordSummaryDto landlord = item.getLandlord();
            if (extras.size() < 2 && landlord != null && !landlord.getFullName().isEmpty()) {
                extras.add(landlord.getFullName());
            }
        }

        if (extras.isEmpty()) {
            tvMetaExtra.setVisibility(View.GONE);
        } else {
            List<String> capped = extras.size() > 2 ? extras.subList(0, 2) : extras;
            tvMetaExtra.setVisibility(View.VISIBLE);
            tvMetaExtra.setText(String.format(Locale.getDefault(), "· %s", TextUtils.join(" · ", capped)));
        }
    }

    @Nullable
    public static FlatDto pickRepresentativeFlat(@NonNull List<FlatDto> flats) {
        if (flats.isEmpty()) return null;
        FlatDto bestAvailable = null;
        FlatDto bestAny = null;
        for (FlatDto flat : flats) {
            if (bestAny == null || (flat.getRentAmount() > 0 && flat.getRentAmount() < bestAny.getRentAmount())) {
                bestAny = flat;
            }
            if (flat.isAvailable()
                    && (bestAvailable == null || (flat.getRentAmount() > 0 && flat.getRentAmount() < bestAvailable.getRentAmount()))) {
                bestAvailable = flat;
            }
        }
        return bestAvailable != null ? bestAvailable : bestAny;
    }

    @NonNull
    public static String formatPropertyType(@NonNull Context ctx, @Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return ctx.getString(R.string.property_type_apartment);
        }
        String upper = raw.trim().toUpperCase(Locale.US);
        switch (upper) {
            case "HOUSE":
                return ctx.getString(R.string.property_type_house);
            case "PENTHOUSE":
                return ctx.getString(R.string.property_type_penthouse);
            case "STUDIO":
                return ctx.getString(R.string.property_type_studio);
            case "VILLA":
                return ctx.getString(R.string.property_type_villa);
            case "APARTMENT":
                return ctx.getString(R.string.property_type_apartment);
            default:
                return formatEnumLabel(raw);
        }
    }

    @NonNull
    public static String formatLocation(@NonNull PropertyDto item) {
        List<String> parts = new ArrayList<>();
        addUniquePart(parts, item.getAddress());
        addUniquePart(parts, item.getArea());
        addUniquePart(parts, item.getCity());
        if (parts.isEmpty()) {
            addUniquePart(parts, item.getDistrict());
            addUniquePart(parts, item.getDivision());
        }
        return TextUtils.join(", ", parts);
    }

    @DrawableRes
    private static int typeIconRes(@Nullable String raw) {
        if (raw == null) return R.drawable.ic_cat_apartment;
        switch (raw.trim().toUpperCase(Locale.US)) {
            case "HOUSE":
                return R.drawable.ic_cat_house;
            case "PENTHOUSE":
            case "VILLA":
                return R.drawable.ic_cat_villa;
            case "STUDIO":
                return R.drawable.ic_home_key;
            default:
                return R.drawable.ic_cat_apartment;
        }
    }

    private static boolean isPropertyAvailable(@NonNull PropertyDto item) {
        String status = item.getStatus();
        if (status != null && !status.trim().isEmpty()) {
            return "AVAILABLE".equalsIgnoreCase(status.trim());
        }
        return item.isAvailable();
    }

    private static int unavailableLabelRes(@Nullable String status) {
        if (status != null) {
            String upper = status.trim().toUpperCase(Locale.US);
            if ("RENTED".equals(upper) || "OCCUPIED".equals(upper)) {
                return R.string.property_status_rented;
            }
            if ("PAUSED".equals(upper) || "INACTIVE".equals(upper)) {
                return R.string.property_status_paused;
            }
        }
        return R.string.status_unavailable;
    }

    @NonNull
    private static String formatEnumLabel(@Nullable String value) {
        if (value == null || value.trim().isEmpty()) return "";
        String[] parts = value.trim().replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.US));
            }
        }
        return sb.toString();
    }

    private static void addUniquePart(@NonNull List<String> parts, @Nullable String candidate) {
        if (candidate == null) return;
        String trimmed = candidate.trim();
        if (trimmed.isEmpty()) return;
        for (String existing : parts) {
            if (existing.equalsIgnoreCase(trimmed)) return;
        }
        parts.add(trimmed);
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
