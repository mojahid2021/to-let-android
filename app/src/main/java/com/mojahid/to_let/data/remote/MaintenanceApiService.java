package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.data.remote.dto.MaintenanceRequests;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface MaintenanceApiService {

    @POST("api/v1/maintenance")
    Call<MaintenanceDto> createRequest(@Body MaintenanceRequests.Create request);

    @GET("api/v1/maintenance/my-requests")
    Call<List<MaintenanceDto>> getMyRequests(
            @Nullable @Query("status") String status,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/maintenance/property/{propertyId}")
    Call<List<MaintenanceDto>> getPropertyRequests(
            @Path("propertyId") String propertyId,
            @Nullable @Query("status") String status,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @PATCH("api/v1/maintenance/{id}/status")
    Call<MaintenanceDto> updateStatus(@Path("id") String id, @Body MaintenanceRequests.SetStatus request);
}
