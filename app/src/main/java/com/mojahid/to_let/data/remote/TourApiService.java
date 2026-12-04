package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.CreateSlotRequest;
import com.mojahid.to_let.data.remote.dto.CreateTourRequest;
import com.mojahid.to_let.data.remote.dto.RescheduleTourRequest;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;
import com.mojahid.to_let.data.remote.dto.VisitSlotDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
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

    @GET("api/v1/tours/landlord-inbox")
    Call<List<TourDto>> getLandlordInbox(
            @Nullable @Query("status") String status,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/tours/flat/{flatId}")
    Call<List<TourDto>> getFlatTours(
            @Path("flatId") String flatId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @PATCH("api/v1/tours/{id}/schedule")
    Call<TourDto> rescheduleTour(
            @Path("id") String tourId,
            @Body RescheduleTourRequest request
    );

    @POST("api/v1/tours/slots")
    Call<VisitSlotDto> createSlot(@Body CreateSlotRequest request);

    @GET("api/v1/tours/slots")
    Call<List<VisitSlotDto>> getSlots(
            @Query("flatId") String flatId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @DELETE("api/v1/tours/slots/{id}")
    Call<Void> deleteSlot(@Path("id") String slotId);

    @PATCH("api/v1/tours/{id}/status")
    Call<TourDto> updateTourStatus(
            @Path("id") String tourId,
            @Body UpdateStatusRequest request
    );
}
