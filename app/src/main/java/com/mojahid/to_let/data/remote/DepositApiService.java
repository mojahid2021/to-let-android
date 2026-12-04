package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.DepositDto;
import com.mojahid.to_let.data.remote.dto.DepositRequests;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface DepositApiService {

    @POST("api/v1/deposits")
    Call<DepositDto> createDeposit(@Body DepositRequests.Create request);

    @GET("api/v1/deposits")
    Call<List<DepositDto>> getDeposits(
            @Nullable @Query("propertyId") String propertyId,
            @Nullable @Query("bookingId") String bookingId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/deposits/my-deposits")
    Call<List<DepositDto>> getMyDeposits(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/deposits/{id}/transactions")
    Call<DepositDto> addTransaction(@Path("id") String depositId, @Body DepositRequests.Transaction request);
}
