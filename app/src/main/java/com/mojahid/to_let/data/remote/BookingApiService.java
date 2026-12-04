package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.CreateBookingRequest;
import com.mojahid.to_let.data.remote.dto.CreateBookingResponse;
import com.mojahid.to_let.data.remote.dto.RenewBookingRequest;
import com.mojahid.to_let.data.remote.dto.UpdateStatusRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BookingApiService {

    @POST("api/v1/bookings")
    Call<CreateBookingResponse> submitApplication(@Body CreateBookingRequest request);

    @GET("api/v1/bookings/my-bookings")
    Call<List<BookingDto>> getMyBookings(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/bookings/landlord-inbox")
    Call<List<BookingDto>> getLandlordInbox(
            @Nullable @Query("status") String status,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/bookings/flat/{flatId}")
    Call<List<BookingDto>> getFlatBookings(
            @Path("flatId") String flatId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/bookings/{id}/renewals")
    Call<BookingDto> renewBooking(
            @Path("id") String bookingId,
            @Body RenewBookingRequest request
    );

    @POST("api/v1/bookings/{id}/agreement-signature")
    Call<BookingDto> signAgreement(@Path("id") String bookingId);

    @PATCH("api/v1/bookings/{id}/status")
    Call<BookingDto> updateBookingStatus(
            @Path("id") String bookingId,
            @Body UpdateStatusRequest request
    );
}
