package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.BillDto;
import com.mojahid.to_let.data.remote.dto.BillRentalDto;
import com.mojahid.to_let.data.remote.dto.BillRequests;
import com.mojahid.to_let.data.remote.dto.BillsSummaryDto;
import com.mojahid.to_let.data.remote.dto.GenerateRentResultDto;
import com.mojahid.to_let.data.remote.dto.MeterReadingDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import okhttp3.ResponseBody;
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

    @GET("api/v1/bills/my-bills")
    Call<List<BillDto>> getMyBills(
            @Nullable @Query("billingMonth") String billingMonth,
            @Nullable @Query("status") String status,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/bills/payments/{paymentId}/reversal")
    Call<BillDto> reversePayment(@Path("paymentId") String paymentId, @Body BillRequests.Reversal request);

    @GET("api/v1/bills/invoice")
    Call<ResponseBody> getInvoice(@Query("bookingId") String bookingId, @Query("billingMonth") String billingMonth);

    @GET("api/v1/bills/payments/{paymentId}/receipt")
    Call<ResponseBody> getReceipt(@Path("paymentId") String paymentId);

    @GET("api/v1/bills/export")
    Call<ResponseBody> exportBills(@Query("billingMonth") String billingMonth);

    @POST("api/v1/bills/meter-readings")
    Call<MeterReadingDto> createMeterReading(@Body BillRequests.MeterReading request);

    @GET("api/v1/bills/meter-readings")
    Call<List<MeterReadingDto>> getMeterReadings(
            @Query("bookingId") String bookingId,
            @Nullable @Query("kind") String kind,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/bills/meter-bills")
    Call<BillDto> createMeterBill(@Body BillRequests.MeterBill request);
}
