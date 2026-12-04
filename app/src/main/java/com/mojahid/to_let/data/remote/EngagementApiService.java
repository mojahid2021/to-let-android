package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.FavoriteDto;
import com.mojahid.to_let.data.remote.dto.PropertyReviewsDto;
import com.mojahid.to_let.data.remote.dto.ReportDto;
import com.mojahid.to_let.data.remote.dto.ReviewDto;
import com.mojahid.to_let.data.remote.dto.SavedSearchDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Favorites, saved searches, reviews and reports. */
public interface EngagementApiService {

    @GET("api/v1/favorites")
    Call<List<FavoriteDto>> listFavorites(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/favorites/{propertyId}")
    Call<FavoriteDto> addFavorite(@Path("propertyId") String propertyId);

    @DELETE("api/v1/favorites/{propertyId}")
    Call<Void> removeFavorite(@Path("propertyId") String propertyId);

    @GET("api/v1/saved-searches")
    Call<List<SavedSearchDto>> listSavedSearches(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/saved-searches")
    Call<SavedSearchDto> createSavedSearch(@Body SavedSearchDto.CreateRequest body);

    @DELETE("api/v1/saved-searches/{id}")
    Call<Void> deleteSavedSearch(@Path("id") String id);

    @POST("api/v1/reviews")
    Call<ReviewDto> createReview(@Body ReviewDto.CreateRequest body);

    @GET("api/v1/reviews/received")
    Call<List<ReviewDto>> receivedReviews(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/reviews/property/{propertyId}")
    Call<PropertyReviewsDto> propertyReviews(@Path("propertyId") String propertyId);

    @POST("api/v1/reports")
    Call<ReportDto> createReport(@Body ReportDto.CreateRequest body);
}
