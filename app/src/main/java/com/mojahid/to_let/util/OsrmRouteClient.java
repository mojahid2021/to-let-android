package com.mojahid.to_let.util;

import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojahid.to_let.R;

import org.osmdroid.util.GeoPoint;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Fetches driving routes between two coordinates using the public OSRM API,
 * falling back cleanly to a direct great-circle line when offline or unreachable.
 */
public final class OsrmRouteClient {

    public static final class RouteResult {
        @NonNull
        public final List<GeoPoint> points;
        public final double distanceMeters;
        public final double durationSeconds;
        public final boolean directFallback;

        public RouteResult(
                @NonNull List<GeoPoint> points,
                double distanceMeters,
                double durationSeconds,
                boolean directFallback
        ) {
            this.points = points;
            this.distanceMeters = distanceMeters;
            this.durationSeconds = durationSeconds;
            this.directFallback = directFallback;
        }
    }

    public interface RouteCallback {
        void onRouteReady(@NonNull RouteResult result);
    }

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private OsrmRouteClient() {
    }

    @NonNull
    public static Call fetchRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng,
            @NonNull RouteCallback callback
    ) {
        String url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                startLng, startLat, endLng, endLat
        );
        Request request = new Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build();

        Call call = CLIENT.newCall(request);
        call.enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call c, @NonNull IOException e) {
                if (c.isCanceled()) return;
                RouteResult fallback = buildDirectFallback(startLat, startLng, endLat, endLng);
                MAIN.post(() -> callback.onRouteReady(fallback));
            }

            @Override
            public void onResponse(@NonNull Call c, @NonNull Response response) {
                if (c.isCanceled()) {
                    response.close();
                    return;
                }
                RouteResult parsed = null;
                try (ResponseBody body = response.body()) {
                    if (response.isSuccessful() && body != null) {
                        parsed = parseOsrmResponse(body.string());
                    }
                } catch (Exception ignored) {
                    parsed = null;
                }
                final RouteResult finalResult = parsed != null
                        ? parsed
                        : buildDirectFallback(startLat, startLng, endLat, endLng);
                MAIN.post(() -> callback.onRouteReady(finalResult));
            }
        });
        return call;
    }

    private static RouteResult parseOsrmResponse(@NonNull String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (root == null || !root.has("routes")) return null;
        JsonArray routes = root.getAsJsonArray("routes");
        if (routes == null || routes.isEmpty()) return null;

        JsonObject first = routes.get(0).getAsJsonObject();
        double distance = first.has("distance") ? first.get("distance").getAsDouble() : 0.0;
        double duration = first.has("duration") ? first.get("duration").getAsDouble() : 0.0;
        if (!first.has("geometry")) return null;

        JsonObject geometry = first.getAsJsonObject("geometry");
        if (geometry == null || !geometry.has("coordinates")) return null;
        JsonArray coords = geometry.getAsJsonArray("coordinates");
        if (coords == null || coords.size() < 2) return null;

        List<GeoPoint> points = new ArrayList<>(coords.size());
        for (JsonElement elem : coords) {
            JsonArray pair = elem.getAsJsonArray();
            if (pair.size() >= 2) {
                double lng = pair.get(0).getAsDouble();
                double lat = pair.get(1).getAsDouble();
                points.add(new GeoPoint(lat, lng));
            }
        }
        if (points.size() < 2) return null;
        return new RouteResult(points, distance, duration, false);
    }

    @NonNull
    private static RouteResult buildDirectFallback(
            double startLat,
            double startLng,
            double endLat,
            double endLng
    ) {
        float[] distOut = new float[1];
        Location.distanceBetween(startLat, startLng, endLat, endLng, distOut);
        double meters = distOut[0];
        // Approximate urban speed fallback ~22 km/h (6.1 m/s)
        double seconds = meters / 6.1;
        List<GeoPoint> line = Arrays.asList(
                new GeoPoint(startLat, startLng),
                new GeoPoint(endLat, endLng)
        );
        return new RouteResult(line, meters, seconds, true);
    }

    @NonNull
    public static String formatDistance(@NonNull Context ctx, double meters) {
        if (meters < 1000.0) {
            return String.format(Locale.getDefault(), ctx.getString(R.string.map_route_distance_m), Math.round(meters));
        }
        return String.format(Locale.getDefault(), ctx.getString(R.string.map_route_distance_km), meters / 1000.0);
    }

    @NonNull
    public static String formatDuration(@NonNull Context ctx, double seconds) {
        int totalMinutes = Math.max(1, (int) Math.round(seconds / 60.0));
        if (totalMinutes < 60) {
            return String.format(Locale.getDefault(), ctx.getString(R.string.map_route_duration_min), totalMinutes);
        }
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        return String.format(Locale.getDefault(), ctx.getString(R.string.map_route_duration_hr_min), hours, mins);
    }
}
