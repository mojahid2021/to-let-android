package com.mojahid.to_let.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import com.mojahid.to_let.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Direct device location helper using Android's LocationManagerCompat (no Play Services required).
 */
public final class DeviceLocationHelper {

    public static final String[] LOCATION_PERMISSIONS = new String[]{
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private static final long MAX_CACHED_AGE_MS = 90_000L;

    public interface Callback {
        void onLocation(@NonNull Location location);

        void onPermissionRequired();

        void onLocationDisabled();

        void onError(@NonNull String message);
    }

    private DeviceLocationHelper() {
    }

    public static boolean hasLocationPermission(@NonNull Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isLocationEnabled(@NonNull Context context) {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        return lm != null && LocationManagerCompat.isLocationEnabled(lm);
    }

    @SuppressLint("MissingPermission")
    public static void fetchCurrentLocation(
            @NonNull Context context,
            @Nullable CancellationSignal cancellationSignal,
            @NonNull Callback callback
    ) {
        if (!hasLocationPermission(context)) {
            callback.onPermissionRequired();
            return;
        }

        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null || !LocationManagerCompat.isLocationEnabled(lm)) {
            callback.onLocationDisabled();
            return;
        }

        Location recent = getBestLastKnownLocation(lm);
        if (recent != null) {
            long ageMs = System.currentTimeMillis() - recent.getTime();
            if (ageMs >= 0 && ageMs <= MAX_CACHED_AGE_MS) {
                callback.onLocation(recent);
                return;
            }
        }

        List<String> providers = getEnabledProviders(lm);
        if (providers.isEmpty()) {
            if (recent != null) {
                callback.onLocation(recent);
            } else {
                callback.onLocationDisabled();
            }
            return;
        }

        tryRequestFromProviders(context, lm, providers, 0, recent, cancellationSignal, callback);
    }

    @SuppressLint("MissingPermission")
    private static void tryRequestFromProviders(
            @NonNull Context context,
            @NonNull LocationManager lm,
            @NonNull List<String> providers,
            int index,
            @Nullable Location fallbackLastKnown,
            @Nullable CancellationSignal cancellationSignal,
            @NonNull Callback callback
    ) {
        if (cancellationSignal != null && cancellationSignal.isCanceled()) {
            return;
        }
        if (index >= providers.size()) {
            if (fallbackLastKnown != null) {
                callback.onLocation(fallbackLastKnown);
            } else {
                callback.onError(context.getString(R.string.location_fetch_failed));
            }
            return;
        }

        String provider = providers.get(index);
        try {
            LocationManagerCompat.getCurrentLocation(
                    lm,
                    provider,
                    cancellationSignal,
                    ContextCompat.getMainExecutor(context),
                    location -> {
                        if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                            return;
                        }
                        if (location != null) {
                            callback.onLocation(location);
                        } else {
                            tryRequestFromProviders(
                                    context,
                                    lm,
                                    providers,
                                    index + 1,
                                    fallbackLastKnown,
                                    cancellationSignal,
                                    callback
                            );
                        }
                    }
            );
        } catch (SecurityException se) {
            callback.onPermissionRequired();
        } catch (IllegalArgumentException iae) {
            tryRequestFromProviders(
                    context,
                    lm,
                    providers,
                    index + 1,
                    fallbackLastKnown,
                    cancellationSignal,
                    callback
            );
        }
    }

    @NonNull
    private static List<String> getEnabledProviders(@NonNull LocationManager lm) {
        List<String> result = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            addIfEnabled(lm, LocationManager.FUSED_PROVIDER, result);
        }
        addIfEnabled(lm, LocationManager.GPS_PROVIDER, result);
        addIfEnabled(lm, LocationManager.NETWORK_PROVIDER, result);
        return result;
    }

    private static void addIfEnabled(
            @NonNull LocationManager lm,
            @NonNull String provider,
            @NonNull List<String> out
    ) {
        try {
            if (lm.isProviderEnabled(provider) && !out.contains(provider)) {
                out.add(provider);
            }
        } catch (IllegalArgumentException | SecurityException ignored) {
        }
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private static Location getBestLastKnownLocation(@NonNull LocationManager lm) {
        Location best = null;
        List<String> allProviders = lm.getProviders(true);
        for (String provider : allProviders) {
            try {
                Location candidate = lm.getLastKnownLocation(provider);
                if (candidate == null) continue;
                if (best == null || isBetterLocation(candidate, best)) {
                    best = candidate;
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
            }
        }
        return best;
    }

    private static boolean isBetterLocation(@NonNull Location candidate, @NonNull Location currentBest) {
        long timeDelta = candidate.getTime() - currentBest.getTime();
        if (timeDelta > 120_000L) return true;
        if (timeDelta < -120_000L) return false;
        return candidate.getAccuracy() < currentBest.getAccuracy();
    }

    public static void showLocationDisabledDialog(@NonNull Context context) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.location_disabled_title)
                .setMessage(R.string.location_disabled_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.location_open_settings, (d, w) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    try {
                        context.startActivity(intent);
                    } catch (Exception ignored) {
                    }
                })
                .show();
    }

    public static void showPermissionRequiredDialog(@NonNull Context context) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.location_permission_title)
                .setMessage(R.string.location_permission_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.location_open_settings, (d, w) -> {
                    Intent intent = new Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.getPackageName(), null)
                    );
                    try {
                        context.startActivity(intent);
                    } catch (Exception ignored) {
                    }
                })
                .show();
    }
}
