package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.CreateTourRequest;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface TourApiService {

    @POST("api/v1/tours")
    Call<TourDto> requestTour(@Body CreateTourRequest request);

    @GET("api/v1/tours/my-tours")
    Call<List<TourDto>> getMyTours(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/tours/property/{propertyId}")
    Call<List<TourDto>> getPropertyTours(
            @Path("propertyId") String propertyId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @PATCH("api/v1/tours/{id}/status")
    Call<TourDto> updateTourStatus(
            @Path("id") String tourId,
            @Body UpdateStatusRequest request
    );
}
