package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.BillRequests;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.GenerateRentResultDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BillApiService {

    @GET("api/v1/bills/rentals")
    Call<List<BillRentalDto>> getRentals(@Nullable @Query("limit") Integer limit);

    @POST("api/v1/bills/generate-rent")
    Call<GenerateRentResultDto> generateRent(@Body BillRequests.GenerateRent request);

    @POST("api/v1/bills")
    Call<BillDto> createBill(@Body BillRequests.CreateBill request);

    @GET("api/v1/bills")
    Call<List<BillDto>> getBills(
            @Nullable @Query("propertyId") String propertyId,
            @Nullable @Query("billingMonth") String billingMonth,
            @Nullable @Query("status") String status,
            @Nullable @Query("kind") String kind,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/bills/summary")
    Call<BillsSummaryDto> getSummary(
            @Query("billingMonth") String billingMonth,
            @Nullable @Query("propertyId") String propertyId
    );

    @PATCH("api/v1/bills/{id}")
    Call<BillDto> updateBill(@Path("id") String billId, @Body BillRequests.UpdateBill request);

    @PATCH("api/v1/bills/{id}/status")
    Call<BillDto> setBillStatus(@Path("id") String billId, @Body BillRequests.SetStatus request);

    @POST("api/v1/bills/{id}/payments")
    Call<BillDto> recordPayment(@Path("id") String billId, @Body BillRequests.RecordPayment request);
}
