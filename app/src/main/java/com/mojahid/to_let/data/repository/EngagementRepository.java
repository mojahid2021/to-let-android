package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.EngagementApiService;
import com.mojahid.to_let.data.remote.dto.ApiError;
import com.mojahid.to_let.data.remote.dto.FavoriteDto;
import com.mojahid.to_let.data.remote.dto.PropertyReviewsDto;
import com.mojahid.to_let.data.remote.dto.ReportDto;
import com.mojahid.to_let.data.remote.dto.ReviewDto;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Favorites, saved searches, reviews and reports. */
public class EngagementRepository extends BaseRepository {

    private static final int FAVORITES_LIMIT = 100;

    private final EngagementApiService api;

    public EngagementRepository(
            @NonNull EngagementApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void listFavorites(@NonNull ResultCallback<List<FavoriteDto>> callback) {
        enqueue(api.listFavorites(1, FAVORITES_LIMIT), true, callback);
    }

    /** Mirrors a local heart toggle to the server. Skipped for guests and accounts without the permission. */
    public void syncFavorite(@NonNull String propertyId, boolean saved) {
        if (!sessionManager.hasToken()) return;
        if (saved && sessionManager.hasPermission(PermissionConstants.FAVORITE_FAVORITE_CREATE)) {
            enqueue(api.addFavorite(propertyId), true, r -> { });
        } else if (!saved && sessionManager.hasPermission(PermissionConstants.FAVORITE_FAVORITE_DELETE)) {
            enqueueNoContent(api.removeFavorite(propertyId), r -> { });
        }
    }

    public void listSavedSearches(@NonNull ResultCallback<List<SavedSearchDto>> callback) {
        enqueue(api.listSavedSearches(1, FAVORITES_LIMIT), true, callback);
    }

    public void createSavedSearch(
            @NonNull String name,
            @NonNull SavedSearchDto.Criteria criteria,
            @NonNull ResultCallback<SavedSearchDto> callback
    ) {
        enqueue(api.createSavedSearch(new SavedSearchDto.CreateRequest(name, criteria)), true, callback);
    }

    public void deleteSavedSearch(@NonNull String id, @NonNull ResultCallback<Boolean> callback) {
        enqueueNoContent(api.deleteSavedSearch(id), callback);
    }

    public void createReview(
            @NonNull String bookingId,
            int rating,
            String comment,
            @NonNull ResultCallback<ReviewDto> callback
    ) {
        enqueue(api.createReview(new ReviewDto.CreateRequest(bookingId, rating, comment)), true, callback);
    }

    public void receivedReviews(@NonNull ResultCallback<List<ReviewDto>> callback) {
        enqueue(api.receivedReviews(1, 50), true, callback);
    }

    public void propertyReviews(@NonNull String propertyId, @NonNull ResultCallback<PropertyReviewsDto> callback) {
        enqueue(api.propertyReviews(propertyId), false, callback);
    }

    public void createReport(
            @NonNull String targetType,
            @NonNull String targetId,
            @NonNull String reason,
            String details,
            @NonNull ResultCallback<ReportDto> callback
    ) {
        enqueue(api.createReport(new ReportDto.CreateRequest(targetType, targetId, reason, details)), true, callback);
    }

    /** enqueue() treats an empty 204 body as a failure, so DELETE calls need their own path. */
    private void enqueueNoContent(@NonNull Call<Void> call, @NonNull ResultCallback<Boolean> callback) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onComplete(ApiResult.success(Boolean.TRUE));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 401) {
                    if (sessionManager.hasToken()) {
                        sessionManager.clearSession();
                        sessionEventBus.emitSessionExpired("Your session has expired. Please sign in again.");
                    }
                    callback.onComplete(ApiResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(ApiResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }
}
